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

public class VibrosandActivity extends AppCompatActivity {

    private Spinner vibroSandSpinner;
    private TextView statusTextVS, vibroSandPrice;
    private EditText quantityVibroSand;
    private int unitPrice = 0;
    private int quantityvs = 1;
    private int currentStock = 0;

    private String selectedSize = "";
    private String productId = "";

    private DatabaseReference inventoryRef;
    private DatabaseReference cartRef;
    private FirebaseUser currentUser;

    private static final String IMAGE_URL = "https://steelinnovationphilippines.com/wp-content/uploads/2022/04/Vibro-Sand-2mm.jpg";

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.vibrosand);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        );
        inventoryRef = database.getReference("inventory");

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            cartRef = database.getReference("cart").child(currentUser.getUid());
        }

        ImageView backButton = findViewById(R.id.backvs);
        vibroSandSpinner = findViewById(R.id.VibroSandSpinner);
        statusTextVS = findViewById(R.id.statusTextVS);
        vibroSandPrice = findViewById(R.id.VibroSandPrice);
        quantityVibroSand = findViewById(R.id.quantityVibroSand);
        Button increase = findViewById(R.id.increaseVibroSand);
        Button decrease = findViewById(R.id.decreaseVibroSand);
        Button addToCartBtn = findViewById(R.id.addToCartVibroSand);
        Button buyNowBtn = findViewById(R.id.buyNowVibroSand);

        quantityVibroSand.setText(String.valueOf(quantityvs));
        vibroSandPrice.setText("₱54.00 - ₱1,800.00");

        // Spinner setup
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.vibrosand,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        vibroSandSpinner.setAdapter(adapter);

        vibroSandSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                selectedSize = parent.getItemAtPosition(position).toString();
                productId = getProductId(selectedSize);

                if (selectedSize.equals("Choose an Option")) {
                    vibroSandPrice.setText("₱54.00 - ₱1,800.00");
                    statusTextVS.setText("Please select a size");
                    unitPrice = 0;
                } else {
                    loadStockAndPrice(productId);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                vibroSandPrice.setText("₱54.00 - ₱1,800.00");
                statusTextVS.setText("Please select a size");
                unitPrice = 0;
            }
        });

        // Quantity buttons
        increase.setOnClickListener(v -> {
            quantityvs++;
            quantityVibroSand.setText(String.valueOf(quantityvs));
            updatePriceDisplay();
        });

        decrease.setOnClickListener(v -> {
            if (quantityvs > 1) {
                quantityvs--;
                quantityVibroSand.setText(String.valueOf(quantityvs));
                updatePriceDisplay();
            }
        });

        // Buy Now
        buyNowBtn.setOnClickListener(v -> {
            try {
                quantityvs = Integer.parseInt(quantityVibroSand.getText().toString());
            } catch (Exception e) {
                quantityvs = 1;
            }
            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityvs > currentStock) {
                new AlertDialog.Builder(VibrosandActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantityvs + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            CartItem newItem = new CartItem(productId, "Vibro Sand", selectedSize, unitPrice, quantityvs, IMAGE_URL);
            List<CartItem> singleItemList = new ArrayList<>();
            singleItemList.add(newItem);
            CheckoutData.setSelectedItems(singleItemList);

            Toast.makeText(this, "Added to checkout", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, CheckoutActivity.class));
        });

        // Add to Cart
        addToCartBtn.setOnClickListener(v -> {
            try {
                quantityvs = Integer.parseInt(quantityVibroSand.getText().toString());
            } catch (Exception e) {
                quantityvs = 1;
            }
            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityvs > currentStock) {
                new AlertDialog.Builder(VibrosandActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot add quantity of " + quantityvs + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            if (currentUser == null || cartRef == null) {
                Toast.makeText(this, "You must be logged in to add to cart", Toast.LENGTH_SHORT).show();
                return;
            }

            CartItem newItem = new CartItem(productId, "Vibro Sand", selectedSize, unitPrice, quantityvs, IMAGE_URL);

            // Merge duplicate items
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
                        Toast.makeText(VibrosandActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(VibrosandActivity.this, AddToCart.class));
                    })
                    .addOnFailureListener(e -> Toast.makeText(this,
                            "Failed to add to cart: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        // Back button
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
            case "Sack": return "-OX7IAFcwJXNqyYTqKKd";
            case "Cubic": return "-OX7IHEq4KPpkhD_m0_-";
            default: return "VS_UNKNOWN";
        }
    }

    private void loadStockAndPrice(String productId) {
        statusTextVS.setText("Loading stock...");
        vibroSandPrice.setText("Loading price...");

        inventoryRef.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Integer quantityVal = snapshot.child("quantity").getValue(Integer.class);
                    Integer priceVal = snapshot.child("price").getValue(Integer.class);

                    statusTextVS.setText("Stock: " + (quantityVal != null ? quantityVal : "N/A"));

                    if (quantityVal != null) {
                        currentStock = quantityVal;   // <-- store stock here
                        statusTextVS.setText("Stock: " + quantityVal);
                    } else {
                        currentStock = 0;
                        statusTextVS.setText("Stock: N/A");
                    }


                    if (priceVal != null) {
                        unitPrice = priceVal;
                        updatePriceDisplay();
                    } else {
                        vibroSandPrice.setText("Price: N/A");
                    }
                } else {
                    statusTextVS.setText("Stock: 0");
                    vibroSandPrice.setText("Price: N/A");
                    unitPrice = 0;
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                statusTextVS.setText("Failed to load stock");
                vibroSandPrice.setText("Failed to load price");
                Log.e("Firebase", "Error: " + error.getMessage());
            }
        });
    }

    private void updatePriceDisplay() {
        vibroSandPrice.setText("₱" + unitPrice + ".00");
    }
}
