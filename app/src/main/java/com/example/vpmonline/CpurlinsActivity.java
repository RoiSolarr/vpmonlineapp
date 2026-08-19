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

public class CpurlinsActivity extends AppCompatActivity {

    private Spinner sizeSpinner;
    private TextView statusText, priceText;
    private EditText quantityText;
    private int unitPrice = 575;
    private int quantityCP = 1;
    private int currentStock = 0;

    private String selectedSize = "";
    private String productId = "";

    private DatabaseReference inventoryRef;
    private DatabaseReference cartRef;
    private FirebaseUser currentUser;

    private static final String IMAGE_URL = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTiDgNeI9cfL7qky12hoeQpXKAXcoARur4sCg&s";

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.cpurlins);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/");
        inventoryRef = database.getReference("inventory");

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            cartRef = database.getReference("cart").child(currentUser.getUid());
        }

        // UI bindings
        ImageView backButton = findViewById(R.id.backcpur);
        sizeSpinner = findViewById(R.id.CPurlinsSpinner);
        priceText = findViewById(R.id.CPurlinsPrice);
        statusText = findViewById(R.id.statusTextCP);
        quantityText = findViewById(R.id.quantityCPurlins);
        Button increaseBtn = findViewById(R.id.increaseCPurlins);
        Button decreaseBtn = findViewById(R.id.decreaseCPurlins);
        Button addToCartBtn = findViewById(R.id.addToCartCPurlins);
        Button buyNowBtn = findViewById(R.id.buyNowCPurlins);

        // Initial setup
        quantityText.setText(String.valueOf(quantityCP));
        priceText.setText("₱575.00 - ₱795.00");
        statusText.setText("Please select a size");

        // Spinner setup
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.cpurlins,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sizeSpinner.setAdapter(adapter);

        sizeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSize = parent.getItemAtPosition(position).toString();
                productId = getProductId(selectedSize);

                if (selectedSize.equals("Choose an Option")) {
                    priceText.setText("₱575.00 - ₱795.00");
                    statusText.setText("Please select a size");
                    unitPrice = 0;
                    return;
                }

                loadStockAndPrice(selectedSize);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                priceText.setText("₱575.00 - ₱795.00");
                statusText.setText("Please select a size");
            }
        });

        increaseBtn.setOnClickListener(v -> {
            quantityCP++;
            quantityText.setText(String.valueOf(quantityCP));
            updatePriceDisplay();
        });

        decreaseBtn.setOnClickListener(v -> {
            if (quantityCP > 1) {
                quantityCP--;
                quantityText.setText(String.valueOf(quantityCP));
                updatePriceDisplay();
            }
        });

        // BUY NOW
        buyNowBtn.setOnClickListener(v -> {
            try {
                quantityCP = Integer.parseInt(quantityText.getText().toString());
            } catch (Exception e) {
                quantityCP = 1;
            }
            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityCP > currentStock) {
                new AlertDialog.Builder(CpurlinsActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantityCP + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            String productName = "C. Purlins";
            CartItem newItem = new CartItem(productId, productName, selectedSize, unitPrice, quantityCP, IMAGE_URL);

            List<CartItem> singleItemList = new ArrayList<>();
            singleItemList.add(newItem);
            CheckoutData.setSelectedItems(singleItemList);

            Toast.makeText(this, "Added to checkout", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(CpurlinsActivity.this, CheckoutActivity.class));
        });

        // ADD TO CART
        addToCartBtn.setOnClickListener(v -> {
            try {
                quantityCP = Integer.parseInt(quantityText.getText().toString());
            } catch (Exception e) {
                quantityCP = 1;
            }
            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityCP > currentStock) {
                new AlertDialog.Builder(CpurlinsActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot add quantity of " + quantityCP + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            String productName = "C. Purlins";
            CartItem newItem = new CartItem(productId, productName, selectedSize, unitPrice, quantityCP, IMAGE_URL);

            // Build a safe Firebase key
            String rawKey = newItem.getProductId() + "_" + newItem.getSize();
            String safeKey = sanitizeFirebaseKey(rawKey);

            // Remove duplicate (if exists)
            cartRef.child(safeKey).removeValue().addOnCompleteListener(task -> {
                // Add the new updated item
                cartRef.child(safeKey).setValue(newItem)
                        .addOnSuccessListener(aVoid -> {
                            // Remove any existing same item locally
                            for (int i = 0; i < CartData.cartItemList.size(); i++) {
                                CartItem item = CartData.cartItemList.get(i);
                                if (item.getProductId().equals(newItem.getProductId()) &&
                                        item.getSize().equals(newItem.getSize())) {
                                    CartData.cartItemList.remove(i);
                                    break;
                                }
                            }

                            CartData.cartItemList.add(newItem);

                            Toast.makeText(CpurlinsActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(CpurlinsActivity.this, AddToCart.class));
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(CpurlinsActivity.this, "Failed to add to cart: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            });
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

    // Map size to product ID
    private String getProductId(String size) {
        switch (size) {
            case "2 X 3 X 3/2": return "-OX7dSDu-kLIShIHB0Vu";
            case "2 X 4 X 3/2": return "-OX7dZhyCvtBuyjfduke";
            case "2 X 6 X 3/2": return "-OX7deZ3fvA8cz1FGW8N";
            default: return "CP_UNKNOWN";
        }
    }

    // Sanitize key for Firebase
    private String sanitizeFirebaseKey(String key) {
        return key.replace(".", "_")
                .replace("#", "_")
                .replace("$", "_")
                .replace("[", "_")
                .replace("]", "_")
                .replace("/", "_")
                .replace(" ", "_");
    }

    // Load stock & price
    private void loadStockAndPrice(String selectedSize) {
        statusText.setText("Loading stock...");
        priceText.setText("Loading price...");

        inventoryRef.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Integer quantityVal = snapshot.child("quantity").getValue(Integer.class);
                    Integer priceVal = snapshot.child("price").getValue(Integer.class);

                    if (quantityVal != null) statusText.setText("Stock: " + quantityVal);
                    else statusText.setText("Stock: N/A");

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
                    } else priceText.setText("Price: N/A");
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

    private void updatePriceDisplay() {
        priceText.setText("₱" + unitPrice + ".00");
    }
}
