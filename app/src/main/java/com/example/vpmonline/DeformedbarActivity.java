package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.List;

public class DeformedbarActivity extends AppCompatActivity {

    private Spinner sizeSpinner;
    private TextView statusText, priceText;
    private EditText quantityText;
    private int unitPrice = 100;
    private int quantityDB = 1;
    private int currentStock = 0;

    private String selectedSize = "";
    private String productId = "";

    private DatabaseReference inventoryRef;
    private DatabaseReference cartRef;
    private FirebaseUser currentUser;

    private static final String IMAGE_URL = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQW0f1LyiiMno6eXzTr28zPtYz1Ou0xiebeEg&s";

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.deformedbar);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        );
        inventoryRef = database.getReference("inventory");
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            cartRef = database.getReference("cart").child(currentUser.getUid());
        }

        // UI references
        ImageView backButton = findViewById(R.id.backdeform);
        sizeSpinner = findViewById(R.id.DeformedBarSpinner);
        priceText = findViewById(R.id.DeformedPrice);
        statusText = findViewById(R.id.statusTextDB);
        quantityText = findViewById(R.id.quantityDeformedBar);
        Button increaseBtn = findViewById(R.id.increaseDeformedBar);
        Button decreaseBtn = findViewById(R.id.decreaseDeformedBar);
        Button addToCartBtn = findViewById(R.id.addToCartDeformedBar);
        Button buyNowBtn = findViewById(R.id.buyNowDeformedBar);

        // Initial UI
        quantityText.setText(String.valueOf(quantityDB));
        priceText.setText("₱100.00 - ₱360.00");
        statusText.setText("Please select a size");

        // Spinner setup
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.deformedbar,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sizeSpinner.setAdapter(adapter);

        // Spinner selection
        sizeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSize = parent.getItemAtPosition(position).toString();
                productId = getProductId(selectedSize);

                if (selectedSize.equals("Choose an Option")) {
                    priceText.setText("₱100.00 - ₱360.00");
                    statusText.setText("Please select a size");
                    unitPrice = 0;
                    return;
                }

                loadStockAndPrice(productId);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                priceText.setText("₱100.00 - ₱360.00");
                statusText.setText("Please select a size");
            }
        });

        // Quantity buttons
        increaseBtn.setOnClickListener(v -> {
            quantityDB++;
            quantityText.setText(String.valueOf(quantityDB));
            updatePriceDisplay();
        });

        decreaseBtn.setOnClickListener(v -> {
            if (quantityDB > 1) {
                quantityDB--;
                quantityText.setText(String.valueOf(quantityDB));
                updatePriceDisplay();
            }
        });

        // Buy Now
        buyNowBtn.setOnClickListener(v -> {
            try {
                quantityDB = Integer.parseInt(quantityText.getText().toString());
            } catch (Exception e) {
                quantityDB = 1;
            }
            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityDB > currentStock) {
                new AlertDialog.Builder(DeformedbarActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantityDB + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            CartItem newItem = new CartItem(productId, "Deformed Bar G33", selectedSize, unitPrice, quantityDB, IMAGE_URL);
            List<CartItem> singleItemList = new ArrayList<>();
            singleItemList.add(newItem);
            CheckoutData.setSelectedItems(singleItemList);

            Toast.makeText(this, "Added to checkout", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(DeformedbarActivity.this, CheckoutActivity.class));
        });

        // Add to Cart
        addToCartBtn.setOnClickListener(v -> {
            try {
                quantityDB = Integer.parseInt(quantityText.getText().toString());
            } catch (Exception e) {
                quantityDB = 1;
            }
            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityDB > currentStock) {
                new AlertDialog.Builder(DeformedbarActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot add quantity of " + quantityDB + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            if (currentUser == null || cartRef == null) {
                Toast.makeText(this, "You must be logged in to add to cart", Toast.LENGTH_SHORT).show();
                return;
            }

            CartItem newItem = new CartItem(productId, "Deformed Bar G33", selectedSize, unitPrice, quantityDB, IMAGE_URL);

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

            // Update Firebase cart
            String key = newItem.getProductId() + "_" + newItem.getSize();
            cartRef.child(key).setValue(newItem)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(DeformedbarActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(DeformedbarActivity.this, AddToCart.class));
                    })
                    .addOnFailureListener(e -> Toast.makeText(DeformedbarActivity.this,
                            "Failed to add to cart: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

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

    // Map Deformed Bar size to unique product IDs
    private String getProductId(String size) {
        switch (size) {
            case "8mm": return "-OX7hCzT0sNY4zvu4ilI";
            case "9mm": return "-OX7hKRq4bIDptOAS8V-";
            case "10mm": return "-OX7hOz7AzzYUU7F4x9s";
            case "12mm": return "-OX7hUtKd4ytWXNLdQ10";
            case "16mm": return "-OX7hZA6V_s6yXIVs5_M";
            default: return "DB_UNKNOWN";
        }
    }

    // Load stock & price dynamically from Firebase
    private void loadStockAndPrice(String productId) {
        statusText.setText("Loading stock...");
        priceText.setText("Loading price...");

        inventoryRef.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Integer quantityVal = snapshot.child("quantity").getValue(Integer.class);
                    Integer priceVal = snapshot.child("price").getValue(Integer.class);

                    statusText.setText(quantityVal != null ? "Stock: " + quantityVal : "Stock: N/A");

                    if (quantityVal != null) {
                        currentStock = quantityVal;   // <-- store stock here
                        statusText.setText("Stock: " + quantityVal);
                    } else {
                        currentStock = 0;
                        statusText.setText("Stock: N/A");
                    }

                    if (priceVal != null) {
                        unitPrice = priceVal;
                        updatePriceDisplay();
                    } else {
                        priceText.setText("Price: N/A");
                    }
                } else {
                    statusText.setText("Stock: 0");
                    priceText.setText("Price: N/A");
                    unitPrice = 0;
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                statusText.setText("Failed to load stock");
                priceText.setText("Failed to load price");
                Log.e("Firebase", "Error: " + error.getMessage());
            }
        });
    }

    // Update price display
    private void updatePriceDisplay() {
        priceText.setText("₱" + unitPrice + ".00");
    }
}
