package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Bundle;
import android.util.Log;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.List;

public class WhitesandActivity extends AppCompatActivity {

    private Spinner whiteSandSpinner;
    private TextView statusTextWS, whiteSandPrice;
    private EditText quantityWhiteSand;
    private int unitPrice = 0;
    private int quantityws = 1;
    private int currentStock = 0;

    private String selectedSize = "";
    private String productId = "";

    private DatabaseReference inventoryRef, cartRef;
    private FirebaseUser currentUser;

    private static final String IMAGE_URL = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ_brngd5FlQ4bJ_L-k24S6ZHHxpNwsJK7Lqg&s";

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.whitesand);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        );
        inventoryRef = database.getReference("inventory");

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            cartRef = database.getReference("cart").child(currentUser.getUid());
        }

        ImageView backButton = findViewById(R.id.backws);
        whiteSandSpinner = findViewById(R.id.WhiteSandSpinner);
        statusTextWS = findViewById(R.id.statusTextWS);
        whiteSandPrice = findViewById(R.id.WhiteSandPrice);
        quantityWhiteSand = findViewById(R.id.quantityWhiteSand);
        Button increase = findViewById(R.id.increaseWhiteSand);
        Button decrease = findViewById(R.id.decreaseWhiteSand);
        Button addToCartBtn = findViewById(R.id.addToCartWhiteSand);
        Button buyNowBtn = findViewById(R.id.buyNowWhiteSand);

        quantityWhiteSand.setText(String.valueOf(quantityws));
        whiteSandPrice.setText("₱48.00 - ₱1,600.00");

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.whitesand,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        whiteSandSpinner.setAdapter(adapter);

        whiteSandSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                selectedSize = parent.getItemAtPosition(position).toString();
                productId = getProductId(selectedSize);

                if (selectedSize.equals("Choose an Option")) {
                    whiteSandPrice.setText("₱48.00 - ₱1,600.00");
                    statusTextWS.setText("Please select a size");
                    unitPrice = 0;
                } else {
                    loadStockAndPrice();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                whiteSandPrice.setText("₱48.00 - ₱1,600.00");
                statusTextWS.setText("Please select a size");
                unitPrice = 0;
            }
        });

        increase.setOnClickListener(v -> {
            quantityws++;
            quantityWhiteSand.setText(String.valueOf(quantityws));
            updatePriceDisplay();
        });

        decrease.setOnClickListener(v -> {
            if (quantityws > 1) {
                quantityws--;
                quantityWhiteSand.setText(String.valueOf(quantityws));
                updatePriceDisplay();
            }
        });

        // Buy Now
        buyNowBtn.setOnClickListener(v -> {
            try {
                quantityws = Integer.parseInt(quantityWhiteSand.getText().toString());
            } catch (Exception e) {
                quantityws = 1;
            }
            if (whiteSandSpinner.getSelectedItemPosition() == 0 || unitPrice == 0) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityws > currentStock) {
                new AlertDialog.Builder(WhitesandActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantityws + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            CartItem newItem = new CartItem(productId, "White Sand", selectedSize, unitPrice, quantityws, IMAGE_URL);
            List<CartItem> singleItemList = new ArrayList<>();
            singleItemList.add(newItem);
            CheckoutData.setSelectedItems(singleItemList);

            Toast.makeText(this, "Added to checkout", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, CheckoutActivity.class));
        });

        // Add to Cart
        addToCartBtn.setOnClickListener(v -> {
            try {
                quantityws = Integer.parseInt(quantityWhiteSand.getText().toString());
            } catch (Exception e) {
                quantityws = 1;
            }
            if (whiteSandSpinner.getSelectedItemPosition() == 0 || unitPrice == 0) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityws > currentStock) {
                new AlertDialog.Builder(WhitesandActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot add quantity of " + quantityws + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            if (currentUser == null || cartRef == null) {
                Toast.makeText(this, "You must be logged in to add to cart", Toast.LENGTH_SHORT).show();
                return;
            }

            CartItem newItem = new CartItem(productId, "White Sand", selectedSize, unitPrice, quantityws, IMAGE_URL);

            // Merge duplicates
            boolean exists = false;
            for (CartItem item : CartData.cartItemList) {
                if (item.getProductId().equals(newItem.getProductId()) &&
                        item.getSize().equals(newItem.getSize())) {
                    item.setQuantity(item.getQuantity() + newItem.getQuantity());
                    exists = true;
                    break;
                }
            }
            if (!exists) CartData.cartItemList.add(newItem);

            // Save to Firebase
            String key = newItem.getProductId() + "_" + newItem.getSize();
            cartRef.child(key).setValue(newItem)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(WhitesandActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(WhitesandActivity.this, AddToCart.class));
                    })
                    .addOnFailureListener(e -> Toast.makeText(this,
                            "Failed to add to cart: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        backButton.setOnClickListener(v -> finish());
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


    private String getProductId(String size) {
        switch (size) {
            case "Sack": return "-OX7HEOgGpPvudK4Tit9";
            case "Cubic": return "-OX7G-NEpPt2QpS272DG";
            default: return "WS_UNKNOWN";
        }
    }

    private void loadStockAndPrice() {
        statusTextWS.setText("Loading stock...");
        whiteSandPrice.setText("Loading price...");

        inventoryRef.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Integer quantityVal = snapshot.child("quantity").getValue(Integer.class);
                    Integer priceVal = snapshot.child("price").getValue(Integer.class);

                    statusTextWS.setText("Stock: " + (quantityVal != null ? quantityVal : "N/A"));

                    if (quantityVal != null) {
                        currentStock = quantityVal;   // <-- store stock here
                        statusTextWS.setText("Stock: " + quantityVal);
                    } else {
                        currentStock = 0;
                        statusTextWS.setText("Stock: N/A");
                    }


                    if (priceVal != null) {
                        unitPrice = priceVal;
                        updatePriceDisplay();
                    } else {
                        whiteSandPrice.setText("Price: N/A");
                    }
                } else {
                    statusTextWS.setText("Stock: 0");
                    whiteSandPrice.setText("Price: N/A");
                    unitPrice = 0;
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                statusTextWS.setText("Failed to load stock");
                whiteSandPrice.setText("Failed to load price");
                Log.e("Firebase", "Error: " + error.getMessage());
            }
        });
    }

    private void updatePriceDisplay() {
        whiteSandPrice.setText("₱" + unitPrice + ".00");
    }
}
