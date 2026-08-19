package com.example.vpmonline;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OrderHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerViewOrders;
    private OrderHistoryAdapter orderHistoryAdapter;
    private List<Order> orderHistoryList;
    private ImageView backBtn;

    private FirebaseUser currentUser;

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.order_history);

        setupNetworkMonitor();

        recyclerViewOrders = findViewById(R.id.recyclerViewOrders);
        backBtn = findViewById(R.id.backBtn);

        recyclerViewOrders.setLayoutManager(new LinearLayoutManager(this));
        orderHistoryList = new ArrayList<>();
        orderHistoryAdapter = new OrderHistoryAdapter(this, orderHistoryList);
        recyclerViewOrders.setAdapter(orderHistoryAdapter);

        backBtn.setOnClickListener(v -> finish());

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            loadOrdersFromFirebase(currentUser.getUid());
        }
    }

    private void loadOrdersFromFirebase(String userId) {
        DatabaseReference ordersRef = FirebaseDatabase
                .getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("orderHistory");

        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                orderHistoryList.clear();
                for (DataSnapshot orderSnapshot : snapshot.getChildren()) {
                    Order order = orderSnapshot.getValue(Order.class);

                    if (order != null && orderSnapshot.hasChild("userId")) {
                        String orderUserId = orderSnapshot.child("userId").getValue(String.class);
                        if (orderUserId != null && orderUserId.equals(userId)) {

                            // ✅ Fetch nested products for each order
                            List<CartItem> cartItems = new ArrayList<>();
                            if (orderSnapshot.hasChild("products")) {
                                for (DataSnapshot productSnap : orderSnapshot.child("products").getChildren()) {
                                    CartItem item = productSnap.getValue(CartItem.class);
                                    if (item != null) {
                                        cartItems.add(item);
                                    }
                                }
                                order.setProducts(cartItems);
                            }

                            orderHistoryList.add(order);
                        }
                    }
                }

                Collections.reverse(orderHistoryList);
                orderHistoryAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void setupNetworkMonitor() {
        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onLost(@NonNull Network network) {
                runOnUiThread(() -> showNoInternetDialog());
            }

            @Override
            public void onAvailable(@NonNull Network network) {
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

