package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.messaging.FirebaseMessaging;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainpageActivity extends AppCompatActivity {

    private ProductAdapter adapter;
    private List<Product> productList;

    private RecyclerView recyclerView;
    private NewProductAdapter newProductAdapter;
    private List<Product> newProductList; // separate list for new products

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    private TextView messageBadge;
    private TextView mssgBadge;
    private DatabaseReference ordersRef;
    private DatabaseReference chatRef;
    private String userId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!isInternetAvailable()) {
            new AlertDialog.Builder(this)
                    .setTitle("No Internet")
                    .setMessage("This app requires an internet connection.")
                    .setCancelable(false)
                    .setPositiveButton("Exit", (dialog, which) -> finish())
                    .show();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.mainpage);

        setupMessageNotification();

        setupNetworkMonitor();
        setupApprovedOrdersBadge();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setupUserIcon();
        setupCategoryClicks();
        setupRecyclerView();

        // 🔹 Setup New Products RecyclerView
        RecyclerView newProductsRecyclerView = findViewById(R.id.newProductsRecyclerView);
        newProductsRecyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        newProductList = new ArrayList<>();
        newProductAdapter = new NewProductAdapter(this, newProductList);
        newProductsRecyclerView.setAdapter(newProductAdapter);

        // 🔹 Load only products that have createdAt
        loadNewProducts();

        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w("FCM", "Fetching FCM token failed", task.getException());
                        return;
                    }

                    String token = task.getResult();
                    if (token == null) {
                        Log.w("FCM", "FCM token is null");
                        return;
                    }

                    if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                        Log.w("FCM", "User not logged in yet");
                        return;
                    }

                    String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
                    FirebaseDatabase.getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app")
                            .getReference("users")
                            .child(uid)
                            .child("fcmToken")
                            .setValue(token)
                            .addOnSuccessListener(aVoid -> Log.d("FCM", "Token saved successfully"))
                            .addOnFailureListener(e -> Log.e("FCM", "Failed to save token", e));
                });

    }

    // ✅ Loads only products that have createdAt
    private void loadNewProducts() {
        DatabaseReference dbRef = FirebaseDatabase
                .getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("products");

        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                newProductList.clear();

                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    if (dataSnapshot.hasChild("createdAt")) {
                        Long createdAtValue = dataSnapshot.child("createdAt").getValue(Long.class);
                        if (createdAtValue != null && createdAtValue > 0) {
                            Product product = dataSnapshot.getValue(Product.class);
                            if (product != null) {
                                // 🔧 FIX: Set the Firebase key as productId
                                product.setProductId(dataSnapshot.getKey());
                                newProductList.add(product);
                            }
                        }
                    }
                }

                Collections.sort(newProductList, (p1, p2) -> Long.compare(p2.getCreatedAt(), p1.getCreatedAt()));
                newProductAdapter.notifyDataSetChanged();

                Toast.makeText(MainpageActivity.this, "Loaded " + newProductList.size() + " new products", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainpageActivity.this, "Error loading new products: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }


    private void setupNetworkMonitor() {
        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onLost(android.net.Network network) {
                runOnUiThread(() -> showNoInternetDialog());
            }

            @Override
            public void onAvailable(android.net.Network network) {
                runOnUiThread(() -> dismissNoInternetDialog());
            }
        };

        connectivityManager.registerDefaultNetworkCallback(networkCallback);
    }

    private void showNoInternetDialog() {
        if (noInternetDialog != null && noInternetDialog.isShowing()) return;

        noInternetDialog = new AlertDialog.Builder(this)
                .setTitle("No Internet Connection")
                .setMessage("Your internet connection has been lost. Please reconnect and restart the app.")
                .setCancelable(false)
                .setPositiveButton("Exit", (dialog, which) -> {
                    dialog.dismiss();
                    finishAffinity(); // closes all activities
                })
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void dismissNoInternetDialog() {
        if (noInternetDialog != null && noInternetDialog.isShowing()) {
            noInternetDialog.dismiss();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (connectivityManager != null && networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        }
    }

    private void setupUserIcon() {
        ImageView userIcon = findViewById(R.id.userIcon);
        userIcon.setOnClickListener(v -> {
            Intent intent = new Intent(MainpageActivity.this, UserprofileActivity.class);
            intent.putExtra("firstName", safeGetExtra("firstName"));
            intent.putExtra("lastName", safeGetExtra("lastName"));
            intent.putExtra("email", safeGetExtra("email"));
            intent.putExtra("phone", safeGetExtra("phone"));
            intent.putExtra("gender", safeGetExtra("gender"));
            intent.putExtra("age", safeGetExtra("age"));
            startActivity(intent);
        });
    }

    private String safeGetExtra(String key) {
        String value = getIntent().getStringExtra(key);
        return value != null ? value : "";
    }

    private void setupCategoryClicks() {
        int[] frameIds = {
                R.id.constructionCategory, R.id.lumberCategory, R.id.metalCategory,
                R.id.nailCategory, R.id.pipesCategory, R.id.BulbCategs,
                R.id.Pliers, R.id.Paint
        };
        Class<?>[] activities = {
                ConstructionsMaterialsActivity.class, LumberWoodActivity.class, MetalSteelActivity.class,
                NailFastenersActivity.class, PipesPlumbingActivity.class, BulbActivity.class,
                PliersActivity.class, PaintActivity.class
        };

        for (int i = 0; i < frameIds.length; i++) {
            FrameLayout frame = findViewById(frameIds[i]);
            Class<?> activity = activities[i];
            frame.setOnClickListener(v -> startActivity(new Intent(MainpageActivity.this, activity)));
        }
    }

    private void setupRecyclerView() {
        this.recyclerView = findViewById(R.id.recyclerView);
        this.recyclerView.setLayoutManager(new LinearLayoutManager(this));

        ScrollView scrollView = findViewById(R.id.mainScrollView);

        productList = new ArrayList<>();
        adapter = new ProductAdapter(this, productList, product -> {
            Class<?> activityClass = getActivityByName(product.getName());
            if (activityClass != null) {
                // OLD product -> open specific activity
                Intent intent = new Intent(MainpageActivity.this, activityClass);
                intent.putExtra("productKey", product.getProductId());
                startActivity(intent);
            } else {
                // NEW product -> open NewProductDetailActivity
                Intent intent = new Intent(MainpageActivity.this, NewProductDetailActivity.class);
                intent.putExtra("productKey", product.getProductId());
                intent.putExtra("productName", product.getName());
                intent.putExtra("productImage", product.getImageUrl());
                intent.putExtra("productCategory", product.getCategory());
                intent.putExtra("productSize", product.getSize());
                startActivity(intent);
            }
        });
        this.recyclerView.setAdapter(adapter);

        setupSearchView(this.recyclerView, scrollView);
        setupIcons();

        loadProductsAndImages();
    }

    private void setupSearchView(RecyclerView recyclerView, ScrollView scrollView) {
        SearchView searchView = findViewById(R.id.searchBar);
        searchView.setIconified(false);
        searchView.clearFocus();

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                adapter.filter(query);
                toggleViews(query.isEmpty());
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                adapter.filter(newText);
                toggleViews(newText.isEmpty());
                return true;
            }

            private void toggleViews(boolean empty) {
                recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
                scrollView.setVisibility(empty ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void setupIcons() {
        findViewById(R.id.messageIcon).setOnClickListener(v ->
                startActivity(new Intent(this, ChatnowActivity.class)));
        findViewById(R.id.cartIcon).setOnClickListener(v ->
                startActivity(new Intent(this, AddToCart.class)));
    }

    private void loadProductsAndImages() {
        DatabaseReference inventoryRef = FirebaseDatabase.getInstance(
                        "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("inventory");

        DatabaseReference productsRef = FirebaseDatabase.getInstance(
                        "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("products");

        inventoryRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot inventorySnapshot) {
                List<Product> tempList = new ArrayList<>();
                for (DataSnapshot snapshot : inventorySnapshot.getChildren()) {
                    Product p = snapshot.getValue(Product.class);
                    if (p != null) {
                        if (p.getName() == null) p.setName("Unknown");
                        if (p.getSize() == null) p.setSize("-");
                        if (p.getImageUrl() == null) p.setImageUrl("");
                        tempList.add(p);
                    }
                }

                productsRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot productsSnapshot) {
                        for (DataSnapshot productSnapshot : productsSnapshot.getChildren()) {
                            Product prod = productSnapshot.getValue(Product.class);
                            if (prod != null && prod.getImageUrl() != null) {
                                for (Product p : tempList) {
                                    if (p.getName().equals(prod.getName()) &&
                                            p.getSize().equals(prod.getSize())) {
                                        p.setImageUrl(prod.getImageUrl());
                                        break;
                                    }
                                }
                            }
                        }
                        adapter.updateData(tempList);
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        Toast.makeText(MainpageActivity.this, "Failed to load product images.", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(MainpageActivity.this, "Failed to load inventory.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean isInternetAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo netInfo = cm.getActiveNetworkInfo();
            return netInfo != null && netInfo.isConnected();
        }
        return false;
    }

    private Class<?> getActivityByName(String name) {
        switch (name) {
            case "Concrete Hollow Block": return HollowblockActivity.class;
            case "White Sand": return WhitesandActivity.class;
            case "Vibro Sand": return VibrosandActivity.class;
            case "S-1 Sand": return S1sandActivity.class;
            case "Gravel 3/4": return GravelActivity.class;
            case "Eagle Cement": return EaglecementActivity.class;
            case "Fortune Cement": return FortunecementActivity.class;
            case "Good Lumber": return GoodlumberActivity.class;
            case "Coco Lumber": return CocolumberActivity.class;
            case "Tubular": return TubularActivity.class;
            case "C. Purlins": return CpurlinsActivity.class;
            case "Flat Bar": return FlatbarActivity.class;
            case "Angle Bar": return AnglebarActivity.class;
            case "Deformed Bar G33": return DeformedbarActivity.class;
            case "Common Nail": return CommonnailActivity.class;
            case "Finishing Nail": return FinishingnailActivity.class;
            case "Umbrella Nail": return UmbrellanailActivity.class;
            case "GI Wire #18": return Giwire18Activity.class;
            case "GI Wire #16": return Giwire16Activity.class;
            case "PVC Orange Pipe": return PvcorangeActivity.class;
            case "PVC Blue Pipe": return PvcblueActivity.class;
            case "PPR Pipe": return PprpipeActivity.class;
            case "G.I Pipe": return GipipeActivity.class;
            case "Philips Daylight LED Bulb": return BulbActivity.class;
            case "Combination Wrench": return PliersActivity.class;
            case "Boysen Acrytex Primer White": return PaintActivity.class;
            default: return null;
        }
    }

    private void setupApprovedOrdersBadge() {
        mssgBadge = findViewById(R.id.mssgBadge); // your account badge
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Log.w("OrdersBadge", "User not logged in yet");
            return;
        }

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference ordersRef = FirebaseDatabase.getInstance(
                        "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("orders");

        Query userOrdersQuery = ordersRef.orderByChild("userId").equalTo(userId);

        userOrdersQuery.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int approvedCount = 0;
                Log.d("OrdersBadge", "Orders snapshot count: " + snapshot.getChildrenCount());

                for (DataSnapshot orderSnap : snapshot.getChildren()) {
                    String status = orderSnap.child("status").getValue(String.class);
                    Log.d("OrdersBadge", "OrderId: " + orderSnap.getKey() + ", Status: " + status);

                    if (status != null && status.trim().equalsIgnoreCase("Approved")) {
                        approvedCount++;
                    }
                }

                if (approvedCount > 0) {
                    mssgBadge.setVisibility(View.VISIBLE);
                    mssgBadge.setText(String.valueOf(approvedCount));
                } else {
                    mssgBadge.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("OrdersBadge", "Failed to read orders", error.toException());
            }
        });
    }



    private void setupMessageNotification() {
        messageBadge = findViewById(R.id.messageBadge);
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        chatRef = FirebaseDatabase.getInstance(
                        "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("chats").child(userId).child("messages");

        chatRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int unreadCount = 0;
                for (DataSnapshot messageSnap : snapshot.getChildren()) {
                    String sender = messageSnap.child("sender").getValue(String.class);
                    String status = messageSnap.child("status").getValue(String.class);

                    // ✅ Count only messages from admin that are NOT seen
                    if ("admin".equals(sender) && (status == null || !"seen".equals(status))) {
                        unreadCount++;
                    }
                }

                if (unreadCount > 0) {
                    messageBadge.setVisibility(View.VISIBLE);
                    messageBadge.setText(String.valueOf(unreadCount));
                } else {
                    messageBadge.setVisibility(View.GONE);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

}
