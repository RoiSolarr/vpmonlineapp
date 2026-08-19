package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class BulbActivity extends AppCompatActivity {

    private Spinner bulbSpinner;
    private TextView statusText, priceText;
    private EditText quantityEditText;
    private int unitPrice = 84;
    private int quantity = 1;
    private int currentStock = 0;

    private String selectedSize = "";
    private String productId = "";

    private DatabaseReference inventoryRef;
    private DatabaseReference cartRef;
    private FirebaseUser currentUser;
    private static final String IMAGE_URL = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRO8fySP9eCbjXyMM_qwepRqXy-ZVsSQv6Ing&s";

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.bulb);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/");
        inventoryRef = database.getReference("inventory");

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            cartRef = database.getReference("cart").child(currentUser.getUid());
        }

        // UI Bindings
        ImageView backBtn = findViewById(R.id.backcommon);
        bulbSpinner = findViewById(R.id.BulbSpinner);
        priceText = findViewById(R.id.BulbPrice);
        statusText = findViewById(R.id.statusTextDB);
        quantityEditText = findViewById(R.id.quantityBulb);
        Button increaseBtn = findViewById(R.id.increaseBulb);
        Button decreaseBtn = findViewById(R.id.decreaseBulb);
        Button addToCartBtn = findViewById(R.id.addToCartBulb);
        Button buyNowBtn = findViewById(R.id.buyNowBulb);


        quantityEditText.setText(String.valueOf(quantity));
        priceText.setText("₱84.00");
        statusText.setText("Please select a size");

        // Spinner adapter
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.bulb, // Make sure this array contains 3w, 5w, 6w, 7w, 9w, 13w
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        bulbSpinner.setAdapter(adapter);

        bulbSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSize = parent.getItemAtPosition(position).toString();
                productId = getProductId(selectedSize);

                if (selectedSize.equals("Choose an Option")) {
                    priceText.setText("₱84.00");
                    statusText.setText("Please select a size");
                    unitPrice = 0;
                } else {
                    loadStockAndPrice(selectedSize);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                priceText.setText("₱84.00");
                statusText.setText("Please select a size");
            }
        });

        increaseBtn.setOnClickListener(v -> {
            quantity++;
            quantityEditText.setText(String.valueOf(quantity));
            updatePriceDisplay();
        });

        decreaseBtn.setOnClickListener(v -> {
            if (quantity > 1) {
                quantity--;
                quantityEditText.setText(String.valueOf(quantity));
                updatePriceDisplay();
            }
        });

        buyNowBtn.setOnClickListener(v -> {
            try {
                quantity = Integer.parseInt(quantityEditText.getText().toString());
            } catch (Exception e) {
                quantity = 1;
            }

            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a size", Toast.LENGTH_SHORT).show();
                return;
            }

            if (quantity > currentStock) {
                new AlertDialog.Builder(BulbActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantity + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            String productName = "Philips Daylight LED Bulb";

            CartItem newItem = new CartItem(productId, productName, selectedSize, unitPrice, quantity, IMAGE_URL);
            List<CartItem> singleItemList = new ArrayList<>();
            singleItemList.add(newItem);
            CheckoutData.setSelectedItems(singleItemList);

            Toast.makeText(this, "Added to checkout", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(BulbActivity.this, CheckoutActivity.class));
        });

        addToCartBtn.setOnClickListener(v -> {
            try {
                quantity = Integer.parseInt(quantityEditText.getText().toString());
            } catch (Exception e) {
                quantity = 1;
            }

            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a size", Toast.LENGTH_SHORT).show();
                return;
            }

            if (quantity > currentStock) {
                new AlertDialog.Builder(BulbActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot add " + quantity + " to cart because only " + currentStock + " are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }


            if (currentUser == null || cartRef == null) {
                Toast.makeText(this, "You must be logged in to add to cart", Toast.LENGTH_SHORT).show();
                return;
            }
            String productName = "Philips Daylight LED Bulb";

            CartItem newItem = new CartItem(productId, productName, selectedSize, unitPrice, quantity, IMAGE_URL);

            // Add to local list
            boolean exists = false;
            for (CartItem item : CartData.cartItemList) {
                if (item.getProductId().equals(newItem.getProductId()) &&
                        item.getSize().equals(newItem.getSize())) {
                    item.setQuantity(item.getQuantity() + newItem.getQuantity());
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                CartData.cartItemList.add(newItem);
            }

            // Save to Firebase
            String key = newItem.getProductId() + "_" + newItem.getSize();
            cartRef.child(key).setValue(newItem)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(BulbActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(BulbActivity.this, AddToCart.class));
                    })
                    .addOnFailureListener(e -> Toast.makeText(BulbActivity.this,
                            "Failed to add to cart: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        backBtn.setOnClickListener(v -> finish());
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


    // Unique product IDs for each bulb size
    private String getProductId(String size) {
        switch (size) {
            case "3w": return "-OXMhfDVhaNc_FWPmeDH";
            case "5w": return "-OXMhlcMRY7mip5fVMP7";
            case "6w": return "-OXMhsKlqZhw3_fEpQIb";
            case "7w": return "-OXMhzKH9RoMtglZqQfU";
            case "9w": return "-OXMi5iKEltYGPF1zZMY";
            case "13w": return "-OXMiD4z8Tqs2jD-M5Hb";
            default: return "BULB_UNKNOWN";
        }
    }

    private void loadStockAndPrice(String selectedSize) {
        statusText.setText("Loading stock...");
        priceText.setText("Loading price...");

        inventoryRef.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Integer quantityVal = snapshot.child("quantity").getValue(Integer.class);
                    Integer priceVal = snapshot.child("price").getValue(Integer.class);

                    if (quantityVal != null) {
                        currentStock = quantityVal;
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
            public void onCancelled(DatabaseError error) {
                statusText.setText("Failed to load stock");
                priceText.setText("Failed to load price");
                Log.e("Firebase", "Error: " + error.getMessage());
            }
        });
    }

    private void updatePriceDisplay() {
        priceText.setText("₱" + unitPrice + ".00");
    }
}
