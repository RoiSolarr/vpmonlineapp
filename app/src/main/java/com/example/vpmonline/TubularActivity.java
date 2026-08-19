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

public class TubularActivity extends AppCompatActivity {

    private Spinner sizeSpinner;
    private TextView statusText, priceText;
    private EditText quantityText;
    private int unitPrice = 320;
    private int quantityTubular = 1;
    private int currentStock = 0;

    private String selectedSize = "";
    private String productId = "";

    private DatabaseReference inventoryRef;
    private DatabaseReference cartRef;
    private FirebaseUser currentUser;

    private static final String IMAGE_URL = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSnnsEs7aGB3_U2y33Wp--RxkVc0s7Cey7Vjw&s";

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tubular);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        );
        inventoryRef = database.getReference("inventory");
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            cartRef = database.getReference("cart").child(currentUser.getUid());
        }

        // UI setup
        ImageView backButton = findViewById(R.id.backtub);
        sizeSpinner = findViewById(R.id.TubularSpinner);
        priceText = findViewById(R.id.TubularPrice);
        statusText = findViewById(R.id.statusTextT);
        quantityText = findViewById(R.id.quantityTubular);
        Button increaseBtn = findViewById(R.id.increaseTubular);
        Button decreaseBtn = findViewById(R.id.decreaseTubular);
        Button addToCartBtn = findViewById(R.id.addToCartTubular);
        Button buyNowBtn = findViewById(R.id.buyNowTubular);

        quantityText.setText(String.valueOf(quantityTubular));
        priceText.setText("₱320.00 - ₱1,215.00");
        statusText.setText("Please select a size");

        // Spinner setup
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.tubular,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sizeSpinner.setAdapter(adapter);

        sizeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                selectedSize = parent.getItemAtPosition(position).toString();
                productId = getProductId(selectedSize);

                if (selectedSize.equals("Choose an Option")) {
                    priceText.setText("₱320.00 - ₱1,215.00");
                    statusText.setText("Please select a size");
                    unitPrice = 0;
                    return;
                }

                loadStockAndPrice(productId);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                priceText.setText("₱320.00 - ₱1,215.00");
                statusText.setText("Please select a size");
            }
        });

        // Quantity control
        increaseBtn.setOnClickListener(v -> {
            quantityTubular++;
            quantityText.setText(String.valueOf(quantityTubular));
            updatePriceDisplay();
        });

        decreaseBtn.setOnClickListener(v -> {
            if (quantityTubular > 1) {
                quantityTubular--;
                quantityText.setText(String.valueOf(quantityTubular));
                updatePriceDisplay();
            }
        });

        // Buy Now button
        buyNowBtn.setOnClickListener(v -> {
            try {
                quantityTubular = Integer.parseInt(quantityText.getText().toString());
            } catch (Exception e) {
                quantityTubular = 1;
            }
            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityTubular > currentStock) {
                new AlertDialog.Builder(TubularActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantityTubular + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            CartItem newItem = new CartItem(productId, "Tubular", selectedSize, unitPrice, quantityTubular, IMAGE_URL);
            List<CartItem> singleItemList = new ArrayList<>();
            singleItemList.add(newItem);
            CheckoutData.setSelectedItems(singleItemList);

            Toast.makeText(this, "Added to checkout", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, CheckoutActivity.class));
        });

        // Add to Cart button
        addToCartBtn.setOnClickListener(v -> {
            try {
                quantityTubular = Integer.parseInt(quantityText.getText().toString());
            } catch (Exception e) {
                quantityTubular = 1;
            }
            if (selectedSize.equals("Choose an Option") || unitPrice == 0) {
                Toast.makeText(this, "Please select a valid size", Toast.LENGTH_SHORT).show();
                return;
            }
            if (quantityTubular > currentStock) {
                new AlertDialog.Builder(TubularActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot add quantity of " + quantityTubular + " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return; // Stop buy now
            }

            if (currentUser == null || cartRef == null) {
                Toast.makeText(this, "You must be logged in to add to cart", Toast.LENGTH_SHORT).show();
                return;
            }

            CartItem newItem = new CartItem(productId, "Tubular", selectedSize, unitPrice, quantityTubular, IMAGE_URL);

            // Check for duplicates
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

            // ✅ Safe Firebase key (sanitized)
            String safeKey = getSafeKey(newItem.getProductId(), newItem.getSize());
            cartRef.child(safeKey).setValue(newItem)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(TubularActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(TubularActivity.this, AddToCart.class));
                    })
                    .addOnFailureListener(e -> Toast.makeText(this,
                            "Failed to add to cart: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        // Back button
        backButton.setOnClickListener(v -> finish());
    }

    /** ✅ Sanitize Firebase key to prevent invalid characters **/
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
            case "1 X 1 X 3/2": return "-OX7c7PDYrFkRkcg1Ssj";
            case "1 X 2 X 3/2": return "-OX7cE1zj_1OctTnv84R";
            case "2 X 2 X 3/2": return "-OX7cMQEemHib_RYZk8p";
            case "2 X 3 X 3/2": return "-OX7cTxfvHMcZZvPLQ12";
            case "2 X 4 X 3/2": return "-OX7caJKE93MFZ2veQJW";
            case "1 1/2 X 1 1/2 X 3/2": return "-OX7chThJaM5_9T1h7IJ";
            case "3/4 X 3/4 X 3/2": return "-OX7coTSboMLNkIEMKWB";
            case "2 X 6 X 3/2": return "-OX7cw18mmCUwU8G4B20";
            default: return "TUB_UNKNOWN";
        }
    }

    private void loadStockAndPrice(String productId) {
        statusText.setText("Loading stock...");
        priceText.setText("Loading price...");

        inventoryRef.child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Integer quantityVal = snapshot.child("quantity").getValue(Integer.class);
                    Integer priceVal = snapshot.child("price").getValue(Integer.class);

                    statusText.setText("Stock: " + (quantityVal != null ? quantityVal : "N/A"));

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
                        unitPrice = 0;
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

    private void updatePriceDisplay() {
        priceText.setText("₱" + unitPrice + ".00");
    }
}
