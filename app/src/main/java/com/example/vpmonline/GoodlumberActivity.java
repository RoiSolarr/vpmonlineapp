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

public class GoodlumberActivity extends AppCompatActivity {

    private Spinner sizeSpinner;
    private TextView statusTextGL, goodlumberPrice;
    private EditText quantitygl;
    private int unitPrice = 200;
    private int quantityGL = 1;
    private int currentStock = 0;

    private String selectedSize = "";
    private String productId = "";

    private DatabaseReference inventoryRef;
    private DatabaseReference cartRef;
    private FirebaseUser currentUser;

    private static final String IMAGE_URL = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSDBhtPy2Tku1Sp2w3sPunJxo-Zwc-1XmKaYA&s";

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.goodlumber);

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
        ImageView backButton = findViewById(R.id.backgl);
        sizeSpinner = findViewById(R.id.sizeSpinner);
        goodlumberPrice = findViewById(R.id.GoodLumberPrice);
        statusTextGL = findViewById(R.id.statusTextGL);
        quantitygl = findViewById(R.id.quantityGoodLumber);
        Button increaseBtn = findViewById(R.id.increaseGoodLumber);
        Button decreaseBtn = findViewById(R.id.decreaseGoodLumber);
        Button addToCartBtn = findViewById(R.id.addToCartGoodLumber);
        Button buyNowgl = findViewById(R.id.buyNowGoodLumber);

        // Initial display
        quantitygl.setText(String.valueOf(quantityGL));
        goodlumberPrice.setText("₱200.00 - ₱480.00");
        statusTextGL.setText("Please select a size");

        // Spinner setup
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.goodlumber,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sizeSpinner.setAdapter(adapter);

        // Spinner listener
        sizeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                selectedSize = parent.getItemAtPosition(position).toString();
                productId = getProductId(selectedSize);

                if (selectedSize.equals("Choose an Option")) {
                    goodlumberPrice.setText("₱200.00 - ₱480.00");
                    statusTextGL.setText("Please select a size");
                    unitPrice = 0;
                    return;
                }

                loadStockAndPrice(productId);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                goodlumberPrice.setText("₱200.00 - ₱480.00");
                statusTextGL.setText("Please select a size");
            }
        });

        // Quantity buttons
        increaseBtn.setOnClickListener(v -> {
            quantityGL++;
            quantitygl.setText(String.valueOf(quantityGL));
            updatePriceDisplay();
        });

        decreaseBtn.setOnClickListener(v -> {
            if (quantityGL > 1) {
                quantityGL--;
                quantitygl.setText(String.valueOf(quantityGL));
                updatePriceDisplay();
            }
        });

        // Buy Now
        buyNowgl.setOnClickListener(v -> {
            try {
                quantityGL = Integer.parseInt(quantitygl.getText().toString());
            } catch (Exception e) {
                quantityGL = 1;
            }
            if (unitPrice == 0 || selectedSize.equals("Choose an Option")) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityGL > currentStock) {
                new AlertDialog.Builder(GoodlumberActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantityGL + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            CartItem newItem = new CartItem(productId, "Good Lumber", selectedSize, unitPrice, quantityGL, IMAGE_URL);
            List<CartItem> singleItemList = new ArrayList<>();
            singleItemList.add(newItem);
            CheckoutData.setSelectedItems(singleItemList);

            Toast.makeText(this, "Added to checkout", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, CheckoutActivity.class));
        });

        // Add to Cart
        addToCartBtn.setOnClickListener(v -> {
            try {
                quantityGL = Integer.parseInt(quantitygl.getText().toString());
            } catch (Exception e) {
                quantityGL = 1;
            }
            if (unitPrice == 0 || selectedSize.equals("Choose an Option")) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityGL > currentStock) {
                new AlertDialog.Builder(GoodlumberActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot add quantity of " + quantityGL + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            if (currentUser == null || cartRef == null) {
                Toast.makeText(this, "You must be logged in to add to cart", Toast.LENGTH_SHORT).show();
                return;
            }

            CartItem newItem = new CartItem(productId, "Good Lumber", selectedSize, unitPrice, quantityGL, IMAGE_URL);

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

            // Generate a safe Firebase key
            String safeKey = getSafeKey(newItem.getProductId(), newItem.getSize());

            // Save to Firebase
            cartRef.child(safeKey).setValue(newItem)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(GoodlumberActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(GoodlumberActivity.this, AddToCart.class));
                    })
                    .addOnFailureListener(e -> Toast.makeText(GoodlumberActivity.this,
                            "Failed to add to cart: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        // Back button
        backButton.setOnClickListener(v -> onBackPressed());
    }

    /** 🔒 Sanitizes Firebase key to prevent invalid path errors **/
    private String getSafeKey(String productId, String size) {
        return (productId + "_" + size)
                .replace(".", "_")
                .replace("#", "_")
                .replace("$", "_")
                .replace("[", "_")
                .replace("]", "_")
                .replace("/", "_")
                .replace(" ", "_");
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

    private String getProductId(String size) {
        switch (size) {
            case "2 X 2 X 10": return "-OX7YH9O8iQwj9rI28Qe";
            case "2 X 2 X 12": return "-OX7YORsn6q7yi5mg47A";
            case "2 X 3 X 12": return "-OX7YW5avIVXFxT3hEIy";
            case "2 X 4 X 12": return "-OX7YbXIfOiM5HMwzBzw";
            default: return "GL_UNKNOWN";
        }
    }

    private void loadStockAndPrice(String productId) {
        statusTextGL.setText("Loading stock...");
        goodlumberPrice.setText("Loading price...");

        inventoryRef.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Integer stockVal = snapshot.child("quantity").getValue(Integer.class);
                    Integer priceVal = snapshot.child("price").getValue(Integer.class);

                    statusTextGL.setText(stockVal != null ? "Stock: " + stockVal : "Stock: N/A");

                    if (stockVal != null) {
                        currentStock = stockVal;   // <-- store stock here
                        statusTextGL.setText("Stock: " + stockVal);
                    } else {
                        currentStock = 0;
                        statusTextGL.setText("Stock: N/A");
                    }


                    if (priceVal != null) {
                        unitPrice = priceVal;
                        updatePriceDisplay();
                    } else {
                        goodlumberPrice.setText("Price: N/A");
                    }
                } else {
                    statusTextGL.setText("Stock: 0");
                    goodlumberPrice.setText("Price: N/A");
                    unitPrice = 0;
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                statusTextGL.setText("Failed to load stock");
                goodlumberPrice.setText("Failed to load price");
                Log.e("Firebase", "Error: " + error.getMessage());
            }
        });
    }

    private void updatePriceDisplay() {
        goodlumberPrice.setText("₱" + unitPrice + ".00");
    }
}
