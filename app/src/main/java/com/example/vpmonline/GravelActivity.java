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

public class GravelActivity extends AppCompatActivity {

    private Spinner gravelSpinner;
    private TextView statusTextGV, gravelPrice;
    private EditText quantitygr;
    private int unitPrice = 39;
    private int currentStock = 0;

    private int quantityGravel = 1;
    private String selectedSize = "";
    private String productId = "";

    private DatabaseReference inventoryRef;
    private DatabaseReference cartRef;
    private FirebaseUser currentUser;

    private static final String IMAGE_URL = "https://5.imimg.com/data5/SELLER/Default/2022/6/IP/UF/KK/153617491/gravel-stone-500x500.jpg";

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.gravel);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        );
        inventoryRef = database.getReference("inventory");
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            cartRef = database.getReference("cart").child(currentUser.getUid());
        }

        // UI bindings
        ImageView backButton = findViewById(R.id.backgra);
        gravelSpinner = findViewById(R.id.GravelSpinner);
        statusTextGV = findViewById(R.id.statusTextg);
        gravelPrice = findViewById(R.id.GravelPrice);
        quantitygr = findViewById(R.id.quantityGravel);
        Button increaseButton = findViewById(R.id.increaseGravel);
        Button decreaseButton = findViewById(R.id.decreaseGravel);
        Button addToCartBtn = findViewById(R.id.addToCartGravel);
        Button buyNowBtn = findViewById(R.id.buyNowGravel);

        quantitygr.setText(String.valueOf(quantityGravel));
        gravelPrice.setText("₱39.00 - ₱1,300.00");
        statusTextGV.setText("Please select a size");

        // Spinner setup
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.gravel,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        gravelSpinner.setAdapter(adapter);

        gravelSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                selectedSize = parent.getItemAtPosition(position).toString();
                productId = getProductId(selectedSize);

                if (selectedSize.equals("Choose an Option")) {
                    gravelPrice.setText("₱39.00 - ₱1,300.00");
                    statusTextGV.setText("Please select a size");
                    unitPrice = 0;
                } else {
                    loadStockAndPrice(productId);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Quantity buttons
        increaseButton.setOnClickListener(v -> {
            quantityGravel++;
            quantitygr.setText(String.valueOf(quantityGravel));
            updatePriceDisplay();
        });

        decreaseButton.setOnClickListener(v -> {
            if (quantityGravel > 1) {
                quantityGravel--;
                quantitygr.setText(String.valueOf(quantityGravel));
                updatePriceDisplay();
            }
        });

        // Buy Now
        buyNowBtn.setOnClickListener(v -> {
            try {
                quantityGravel = Integer.parseInt(quantitygr.getText().toString());
            } catch (Exception e) {
                quantityGravel = 1;
            }
            if (unitPrice == 0 || selectedSize.equals("Choose an Option")) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityGravel > currentStock) {
                new AlertDialog.Builder(GravelActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantityGravel + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            CartItem newItem = new CartItem(productId, "Gravel 3/4", selectedSize, unitPrice, quantityGravel, IMAGE_URL);
            List<CartItem> singleItemList = new ArrayList<>();
            singleItemList.add(newItem);
            CheckoutData.setSelectedItems(singleItemList);

            Toast.makeText(this, "Added to checkout", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, CheckoutActivity.class));
        });

        // Add to Cart
        addToCartBtn.setOnClickListener(v -> {
            try {
                quantityGravel = Integer.parseInt(quantitygr.getText().toString());
            } catch (Exception e) {
                quantityGravel = 1;
            }
            if (unitPrice == 0 || selectedSize.equals("Choose an Option")) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityGravel > currentStock) {
                new AlertDialog.Builder(GravelActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot add quantity of " + quantityGravel + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            if (currentUser == null || cartRef == null) {
                Toast.makeText(this, "You must be logged in to add to cart", Toast.LENGTH_SHORT).show();
                return;
            }

            CartItem newItem = new CartItem(productId, "Gravel 3/4", selectedSize, unitPrice, quantityGravel, IMAGE_URL);

            // Update local cart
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
                        Toast.makeText(GravelActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(GravelActivity.this, AddToCart.class));
                    })
                    .addOnFailureListener(e -> Toast.makeText(GravelActivity.this,
                            "Failed to add to cart: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        // Back button
        backButton.setOnClickListener(v -> onBackPressed());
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
            case "Sack": return "-OX7MxT8wWWk2PWZUj6r";
            case "Cubic": return "-OX7N1E-OZBBgGDJVuJM";
            default: return "GRAVEL_UNKNOWN";
        }
    }

    private void loadStockAndPrice(String productId) {
        statusTextGV.setText("Loading stock...");
        gravelPrice.setText("Loading price...");

        inventoryRef.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Integer stockVal = snapshot.child("quantity").getValue(Integer.class);
                    Integer priceVal = snapshot.child("price").getValue(Integer.class);

                    statusTextGV.setText(stockVal != null ? "Stock: " + stockVal : "Stock: N/A");

                    if (stockVal != null) {
                        currentStock = stockVal;   // <-- store stock here
                        statusTextGV.setText("Stock: " + stockVal);
                    } else {
                        currentStock = 0;
                        statusTextGV.setText("Stock: N/A");
                    }


                    if (priceVal != null) {
                        unitPrice = priceVal;
                        updatePriceDisplay();
                    } else {
                        gravelPrice.setText("Price: N/A");
                    }
                } else {
                    statusTextGV.setText("Stock: 0");
                    gravelPrice.setText("Price: N/A");
                    unitPrice = 0;
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                statusTextGV.setText("Failed to load stock");
                gravelPrice.setText("Failed to load price");
                Log.e("Firebase", "Error: " + error.getMessage());
            }
        });
    }

    private void updatePriceDisplay() {
        gravelPrice.setText("₱" + unitPrice  + ".00");
    }
}
