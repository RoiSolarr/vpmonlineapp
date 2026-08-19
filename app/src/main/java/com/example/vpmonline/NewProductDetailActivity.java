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

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.List;

public class NewProductDetailActivity extends AppCompatActivity {

    private TextView productNameText, priceText, stockText, sizeText;
    private EditText quantityText;
    private ImageView productImage, backButton;
    private Button addToCartBtn, checkoutBtn;
    private int quantity = 1;
    private int productPrice = 0;
    private int productStock = 0;
    private int currentStock = 0;


    private DatabaseReference inventoryRef, cartRef;
    private FirebaseUser currentUser;
    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    private String productKey, productName, productImageUrl, productCategory, productSize;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_product_detail);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        );
        inventoryRef = database.getReference("inventory");
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            cartRef = database.getReference("cart").child(currentUser.getUid());
        }

        // Initialize UI
        productImage = findViewById(R.id.productImage);
        productNameText = findViewById(R.id.productName);
        priceText = findViewById(R.id.productPrice);
        stockText = findViewById(R.id.stockText);
        quantityText = findViewById(R.id.quantityText);
        addToCartBtn = findViewById(R.id.btnAddToCart);
        checkoutBtn = findViewById(R.id.btnCheckout);
        backButton = findViewById(R.id.backButton);
        sizeText = findViewById(R.id.productSize);

        quantityText.setText(String.valueOf(quantity));


        // Get product details from intent
        Intent intent = getIntent();
        productKey = intent.getStringExtra("productKey"); // Firebase node key
        productName = intent.getStringExtra("productName");
        productImageUrl = intent.getStringExtra("productImage");
        productCategory = intent.getStringExtra("productCategory");
        productSize = intent.getStringExtra("productSize");

        productNameText.setText(productName);
        priceText.setText("₱ Loading...");
        stockText.setText("Loading stock...");

        if (productSize != null && !productSize.isEmpty()) {
            sizeText.setText("Size: " + productSize);
        }

        Glide.with(this)
                .load(productImageUrl)
                .placeholder(R.drawable.ic_placeholder)
                .into(productImage);

        loadProductDetails();

        // Quantity buttons
        Button increaseBtn = findViewById(R.id.btnIncrease);
        Button decreaseBtn = findViewById(R.id.btnDecrease);

        increaseBtn.setOnClickListener(v -> {
            if (quantity < productStock) {
                quantity++;
                quantityText.setText(String.valueOf(quantity));
                updatePriceDisplay();
            }
        });

        decreaseBtn.setOnClickListener(v -> {
            if (quantity > 1) {
                quantity--;
                quantityText.setText(String.valueOf(quantity));
                updatePriceDisplay();
            }
        });

        // Add to cart button
        addToCartBtn.setOnClickListener(v -> addToCart());

        // Checkout button
        checkoutBtn.setOnClickListener(v -> {
            try {
                quantity = Integer.parseInt(quantityText.getText().toString());
            } catch (Exception e) {
                quantity = 1;
            }
            if (quantity > currentStock) {
                new AlertDialog.Builder(NewProductDetailActivity.this)
                        .setTitle("Insufficient Stock")
                        .setMessage("You cannot buy quantity of " + quantity +
                                " because only " + currentStock + " items are available.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }
            CartItem item = new CartItem(productKey, productName, productSize, productPrice, quantity, productImageUrl);
            List<CartItem> checkoutList = new ArrayList<>();
            checkoutList.add(item);
            CheckoutData.setSelectedItems(checkoutList);
            startActivity(new Intent(this, CheckoutActivity.class));
        });

        backButton.setOnClickListener(v -> onBackPressed());
    }

    private void loadProductDetails() {
        if (productKey == null || productKey.isEmpty()) {
            priceText.setText("₱0");
            stockText.setText("Stock: 0");
            return;
        }

        inventoryRef.child(productKey).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    priceText.setText("₱0");
                    stockText.setText("Stock: 0");
                    return;
                }

                Object priceObj = snapshot.child("price").getValue();
                Object quantityObj = snapshot.child("quantity").getValue();

                productPrice = priceObj != null ? Integer.parseInt(priceObj.toString()) : 0;
                productStock = quantityObj != null ? Integer.parseInt(quantityObj.toString()) : 0;

                currentStock = productStock;

                stockText.setText("Stock: " + productStock);
                updatePriceDisplay();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(NewProductDetailActivity.this, "Failed to load product", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updatePriceDisplay() {
        priceText.setText("₱" + productPrice);
    }

    private void addToCart() {
        try {
            quantity = Integer.parseInt(quantityText.getText().toString());
        } catch (Exception e) {
            quantity = 1;
        }
        if (currentUser == null || cartRef == null) {
            Toast.makeText(this, "Please log in to add to cart.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (quantity > currentStock) {
            new AlertDialog.Builder(NewProductDetailActivity.this)
                    .setTitle("Insufficient Stock")
                    .setMessage("You cannot add quantity of " + quantity +
                            " because only " + currentStock + " items are available.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        CartItem item = new CartItem(productKey, productName, productSize, productPrice, quantity, productImageUrl);
        String safeKey = getSafeKey(productKey, productSize);

        // Add or update in Firebase
        cartRef.child(safeKey).setValue(item)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Added to cart", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(this, AddToCart.class));
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void removeFromCart() {
        if (currentUser == null || cartRef == null) return;

        String safeKey = getSafeKey(productKey, productSize);
        cartRef.child(safeKey).removeValue()
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Removed from cart", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to remove: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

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
                .setMessage("Please reconnect and restart the app.")
                .setCancelable(false)
                .setPositiveButton("Exit", (dialog, which) -> finishAffinity())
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
