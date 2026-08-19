package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Bundle;
import android.util.Log;
import android.widget.*;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.List;

public class AddToCart extends AppCompatActivity {

    private RecyclerView cartRecyclerView;
    private CartAdapter cartAdapter;
    private TextView totalTextView;
    private Button deleteButton, checkoutButton;
    private CheckBox selectAllCheckbox;

    private FirebaseUser currentUser;
    private String userId;
    private DatabaseReference cartRef;

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_to_cart);

        setupNetworkMonitor();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        cartRecyclerView = findViewById(R.id.cartRecyclerView);
        totalTextView = findViewById(R.id.totalTextView);
        deleteButton = findViewById(R.id.deleteButton);
        checkoutButton = findViewById(R.id.checkoutButton);
        selectAllCheckbox = findViewById(R.id.selectAllCheckbox);
        ImageView backBtn = findViewById(R.id.backToMain);

        backBtn.setOnClickListener(v -> finish());

        cartAdapter = new CartAdapter(this, CartData.cartItemList);
        cartRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        cartRecyclerView.setAdapter(cartAdapter);
        cartAdapter.setOnItemCheckListener(this::updateTotalPrice);

        // Firebase setup
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            userId = currentUser.getUid();
            cartRef = FirebaseDatabase.getInstance(
                            "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("cart").child(userId);
        } else {
            Toast.makeText(this, "You must be logged in to use the cart.", Toast.LENGTH_SHORT).show();
        }

        // Add from intent (if product was just added)
        String productId = getIntent().getStringExtra("productId");
        String productName = getIntent().getStringExtra("productName");
        String size = getIntent().getStringExtra("selectedSize");
        int unitPrice = getIntent().getIntExtra("unitPrice", 0);
        int quantity = getIntent().getIntExtra("quantity", 1);
        String imageUrl = getIntent().getStringExtra("imageUrl");

        if (productId != null && !productId.isEmpty() && productName != null && size != null) {
            addToCart(productId, productName, size, unitPrice, quantity, imageUrl);
        }

        if (currentUser != null && cartRef != null) {
            loadCartFromFirebase();
        }

        updateTotalPrice();

        // DELETE SELECTED ITEMS
        deleteButton.setOnClickListener(v -> {
            List<CartItem> selectedItems = cartAdapter.getSelectedItems();
            if (selectedItems.isEmpty()) {
                Toast.makeText(this, "No items selected", Toast.LENGTH_SHORT).show();
                return;
            }

            for (CartItem item : selectedItems) {
                String key = sanitizeFirebaseKey(item.getProductId() + "_" + item.getSize());
                if (cartRef != null) {
                    cartRef.child(key).removeValue()
                            .addOnSuccessListener(aVoid -> Log.d("CART_DEBUG", "Deleted: " + key))
                            .addOnFailureListener(e -> Log.e("CART_DEBUG", "Failed to delete: " + key, e));
                }
            }

            CartData.cartItemList.removeAll(selectedItems);
            cartAdapter.notifyDataSetChanged();
            updateTotalPrice();
            selectAllCheckbox.setChecked(false);

            Toast.makeText(this, "Selected items deleted", Toast.LENGTH_SHORT).show();
        });

        // SELECT ALL CHECKBOX
        selectAllCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            for (CartItem item : CartData.cartItemList) {
                item.setSelected(isChecked);
            }
            cartAdapter.notifyDataSetChanged();
            updateTotalPrice();
        });

        // CHECKOUT BUTTON
        // CHECKOUT BUTTON
        checkoutButton.setOnClickListener(v -> {
            List<CartItem> selectedItems = cartAdapter.getSelectedItems();
            if (selectedItems.isEmpty()) {
                Toast.makeText(this, "Please select items to checkout", Toast.LENGTH_SHORT).show();
                return;
            }

            // Send items to checkout activity
            CheckoutData.setSelectedItems(selectedItems);

            // Open checkout page
            startActivity(new Intent(AddToCart.this, CheckoutActivity.class));
        });

    }

        private void addToCart(String productId, String name, String size, int unitPrice, int quantity, String imageUrl) {
        boolean exists = false;
        for (CartItem item : CartData.cartItemList) {
            if (item.getProductId().equals(productId) && item.getSize().equals(size)) {
                int newQty = item.getQuantity() + quantity;
                item.setQuantity(newQty);
                exists = true;
                break;
            }
        }

        if (!exists) {
            CartItem newItem = new CartItem(productId, name, size, unitPrice, quantity, imageUrl);
            CartData.cartItemList.add(newItem);
        }

        cartAdapter.notifyDataSetChanged();
        updateTotalPrice();
        saveCartToFirebase();
    }

    private void updateTotalPrice() {
        int total = 0;
        for (CartItem item : CartData.cartItemList) {
            if (item.isSelected()) total += item.getTotalPrice();
        }
        totalTextView.setText("Total: ₱" + total);
    }

    private void saveCartToFirebase() {
        if (currentUser == null || cartRef == null) return;

        for (CartItem item : CartData.cartItemList) {
            if (item.getProductId() != null && !item.getProductId().isEmpty()) {
                String key = sanitizeFirebaseKey(item.getProductId() + "_" + item.getSize());
                cartRef.child(key).setValue(item)
                        .addOnSuccessListener(aVoid -> Log.d("CART_DEBUG", "Saved: " + key))
                        .addOnFailureListener(e -> Log.e("CART_DEBUG", "Failed to save: " + key, e));
            }
        }
    }

    private void loadCartFromFirebase() {
        if (currentUser == null || cartRef == null) return;

        cartRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                CartData.cartItemList.clear();
                for (DataSnapshot itemSnapshot : snapshot.getChildren()) {
                    CartItem item = itemSnapshot.getValue(CartItem.class);
                    if (item != null) CartData.cartItemList.add(item);
                }
                cartAdapter.notifyDataSetChanged();
                updateTotalPrice();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("CART_DEBUG", "Failed to load cart", error.toException());
            }
        });
    }

    private String sanitizeFirebaseKey(String key) {
        return key.replace(".", "_")
                .replace("#", "_")
                .replace("$", "_")
                .replace("[", "_")
                .replace("]", "_")
                .replace("/", "_")
                .replace(" ", "_");
    }

    // INTERNET CHECK
    private void setupNetworkMonitor() {
        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onLost(@NonNull Network network) {
                runOnUiThread(AddToCart.this::showNoInternetDialog);
            }

            @Override
            public void onAvailable(@NonNull Network network) {
                runOnUiThread(AddToCart.this::dismissNoInternetDialog);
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
                    finishAffinity();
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
}
