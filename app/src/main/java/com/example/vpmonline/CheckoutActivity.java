package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CheckoutActivity extends AppCompatActivity {
    private RecyclerView checkoutRecyclerView;
    private TextView checkoutTotalPrice, gcashInfoText, tvUploadStatus, shippingFeeAmount, cashWarningText, downPaymentAmountText;
    private RadioGroup orderTypeGroup, paymentRadioGroup;
    private RadioButton radioGCash, radioCOD, radioCash;
    private Button btnPlaceOrder, btnUpload;
    private ImageView backButton, uploadedImage;
    private Spinner municipalitySpinner, barangaySpinner;
    private List<CartItem> cartItemList;
    private CartAdapter cartAdapter;
    private DatabaseReference ordersRef;

    private static final int PICK_IMAGE_REQUEST = 101;
    private Uri imageUri;
    private String uploadedImageUrl = null;

    private double totalCartPrice = 0.0;
    private double shippingFee = 0.0;

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.checkout);

        setupNetworkMonitor();

        FirebaseDatabase database = FirebaseDatabase.getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/");
        ordersRef = database.getReference("orders");

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        checkoutRecyclerView = findViewById(R.id.checkoutRecyclerView);
        checkoutTotalPrice = findViewById(R.id.checkoutTotalPrice);
        shippingFeeAmount = findViewById(R.id.shippingFeeAmount);
        orderTypeGroup = findViewById(R.id.deliveryOptionGroup);
        paymentRadioGroup = findViewById(R.id.paymentRadioGroup);
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);
        backButton = findViewById(R.id.backButton);
        municipalitySpinner = findViewById(R.id.addressDropdown);
        barangaySpinner = findViewById(R.id.addressDropdowns);

        radioGCash = findViewById(R.id.radioGCash);
        radioCOD = findViewById(R.id.radioCOD);
        gcashInfoText = findViewById(R.id.gcashInfoText);
        radioCash = findViewById(R.id.radioCash);
        cashWarningText = findViewById(R.id.cashWarningText);
        downPaymentAmountText = findViewById(R.id.downPaymentAmountText);

        uploadedImage = findViewById(R.id.uploadedImage);
        btnUpload = findViewById(R.id.btnUpload);
        tvUploadStatus = findViewById(R.id.tvUploadStatus);

        cashWarningText.setOnClickListener(v -> {
            new AlertDialog.Builder(CheckoutActivity.this)
                    .setTitle("Cash Pickup Rule")
                    .setMessage("Cash for Pickup requires 30% GCash downpayment before placing your order. Please upload your proof of payment.")
                    .setPositiveButton("OK", null)
                    .show();
        });


        radioGCash.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                gcashInfoText.setVisibility(android.view.View.VISIBLE);
                findViewById(R.id.uploadPictureLayout).setVisibility(android.view.View.VISIBLE);
            }
        });
        radioCOD.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                gcashInfoText.setVisibility(android.view.View.GONE);
                findViewById(R.id.uploadPictureLayout).setVisibility(android.view.View.GONE);

            }
        });

        gcashInfoText.setOnClickListener(v -> {
            startActivity(new Intent(CheckoutActivity.this, QrcodeActivity.class));
        });

        btnUpload.setOnClickListener(v -> openGallery());

        cartItemList = CheckoutData.getSelectedItems();
        if (cartItemList == null || cartItemList.isEmpty()) {
            Toast.makeText(this, "No items selected for checkout.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        checkoutRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        cartAdapter = new CartAdapter(this, cartItemList);
        checkoutRecyclerView.setAdapter(cartAdapter);

        calculateCartTotal();

        setupSpinners();

        orderTypeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioPickup) {
                municipalitySpinner.setEnabled(false);
                barangaySpinner.setEnabled(false);
                shippingFee = 0.0;
                updateTotalPriceDisplay();

                radioCOD.setVisibility(View.GONE);
                radioGCash.setVisibility(android.view.View.VISIBLE);
                radioCash.setVisibility(View.VISIBLE);
                paymentRadioGroup.clearCheck();

            } else if (checkedId == R.id.radioDelivery) {
                municipalitySpinner.setEnabled(true);
                barangaySpinner.setEnabled(true);
                updateShippingFee();

                radioCOD.setVisibility(android.view.View.VISIBLE);
                radioGCash.setVisibility(android.view.View.VISIBLE);
                radioCash.setVisibility(View.GONE);
                paymentRadioGroup.clearCheck();
            }
        });

        paymentRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {

            boolean isPickup = (orderTypeGroup.getCheckedRadioButtonId() == R.id.radioPickup);

            if (checkedId == R.id.radioCash && isPickup) {

                cashWarningText.setVisibility(View.VISIBLE);
                double dp = totalCartPrice * 0.30;
                downPaymentAmountText.setVisibility(View.VISIBLE);
                downPaymentAmountText.setText("Required Downpayment: ₱" + dp);
                findViewById(R.id.uploadPictureLayout).setVisibility(View.VISIBLE);

            } else {
                cashWarningText.setVisibility(View.GONE);
                downPaymentAmountText.setVisibility(View.GONE);
            }
            updateTotalPriceDisplay();
        });

        btnPlaceOrder.setOnClickListener(v -> {
            new AlertDialog.Builder(CheckoutActivity.this)
                    .setTitle("Confirm Order")
                    .setMessage("Are you sure you want to place this order?")
                    .setPositiveButton("Yes", (dialog, which) -> {

                        placeOrder();
                    })
                    .setNegativeButton("Cancel", (dialog, which) -> {
                        dialog.dismiss();
                    })
                    .show();
        });

        backButton.setOnClickListener(v -> onBackPressed());
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "Select Proof of Payment"), PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            imageUri = data.getData();
            uploadedImage.setImageURI(imageUri);

            uploadToCloudinary(imageUri);
        }
    }

    private void uploadToCloudinary(Uri fileUri) {
        tvUploadStatus.setText("Uploading...");

        CloudinaryManager.uploadImage(this, fileUri, new UploadCallback() {
            @Override
            public void onStart(String requestId) {
                Log.d("Cloudinary", "Upload started...");
            }

            @Override
            public void onProgress(String requestId, long bytes, long totalBytes) {
                int progress = (int) (bytes * 100 / totalBytes);
                tvUploadStatus.setText("Uploading: " + progress + "%");
                Log.d("Cloudinary", "Uploading: " + progress + "%");
            }

            @Override
            public void onSuccess(String requestId, Map resultData) {
                uploadedImageUrl = resultData.get("url").toString();
                tvUploadStatus.setText("Uploaded Successfully");
                Log.d("Cloudinary", "Uploaded! URL: " + uploadedImageUrl);
            }

            @Override
            public void onError(String requestId, ErrorInfo error) {
                tvUploadStatus.setText("Upload Failed");
                Log.e("Cloudinary", "Upload error: " + error.getDescription());
            }

            @Override
            public void onReschedule(String requestId, ErrorInfo error) {
                Log.e("Cloudinary", "Reschedule: " + error.getDescription());
            }
        });
    }

    private void setupSpinners() {

        String[] municipalities = {"Select Municipality", "Ibaan, Batangas", "Rosario, Batangas", "San Jose, Batangas"};
        ArrayAdapter<String> municipalityAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, municipalities);
        municipalityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        municipalitySpinner.setAdapter(municipalityAdapter);

        Map<String, String[]> barangaysMap = new HashMap<>();
        barangaysMap.put("Ibaan, Batangas", new String[]{"Bago", "Balanga", "Bungahan", "Calamias", "Catandala", "Coliat", "Dayapan", "Lapu-lapu", "Lucsuhin", "Mabalor", "Malainin", "Matala", "Munting-tubig", "Palindan", "Pangao", "Panghayaan", "Poblacion", "Quilo", "Sabang", "Salaban I", "Salaban II", "San Agustin", "Sandalan", "Sto. Niño", "Talaibon", "Tulay Na Patpat"});
        barangaysMap.put("Rosario, Batangas", new String[]{"Alupay", "Antipolo", "Bagong Pook", "Balibago", "Bayawang", "Baybayin", "Bulihan", "Cahigam", "Calantas", "Colongan", "Itlugan", "Lumbangan"});
        barangaysMap.put("San Jose, Batangas", new String[]{"Aguila", "Anus", "Aya", "Bagong Pook", "Balagtasin I", "Balagtasin II", "Banay-banay I", "Banay-banay II", "Bigain I", "Bigain II", "Calansayan"});

        municipalitySpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String selectedMunicipality = municipalitySpinner.getSelectedItem().toString();
                if (barangaysMap.containsKey(selectedMunicipality)) {
                    ArrayAdapter<String> barangayAdapter = new ArrayAdapter<>(CheckoutActivity.this, android.R.layout.simple_spinner_item, barangaysMap.get(selectedMunicipality));
                    barangayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    barangaySpinner.setAdapter(barangayAdapter);
                } else {
                    barangaySpinner.setAdapter(null);
                }
                updateShippingFee();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
    }

    private void calculateCartTotal() {
        totalCartPrice = 0.0;
        for (CartItem item : cartItemList) {
            totalCartPrice += item.getTotalPrice();
        }
        updateTotalPriceDisplay();
    }

    private void updateTotalPriceDisplay() {
        double grandTotal = totalCartPrice + shippingFee;

        boolean isPickup = (orderTypeGroup.getCheckedRadioButtonId() == R.id.radioPickup);
        boolean isCash = (paymentRadioGroup.getCheckedRadioButtonId() == R.id.radioCash);

        if (isPickup && isCash) {
            double downPayment = grandTotal * 0.30;
            double remainingBalance = grandTotal - downPayment;
            checkoutTotalPrice.setText("₱" + String.format("%.2f", remainingBalance) + " (Remaining Balance)");
            downPaymentAmountText.setVisibility(View.VISIBLE);
            downPaymentAmountText.setText("Down Payment Price: ₱" + String.format("%.2f", downPayment));
        } else {
            checkoutTotalPrice.setText("₱" + String.format("%.2f", grandTotal));
            downPaymentAmountText.setVisibility(View.GONE);
        }

        shippingFeeAmount.setText("₱" + String.format("%.2f", shippingFee));
    }

    private void updateShippingFee() {
        String selectedMunicipality = municipalitySpinner.getSelectedItem() != null
                ? municipalitySpinner.getSelectedItem().toString() : "";

        if (selectedMunicipality.equals("Ibaan, Batangas")) {
            shippingFee = 50.0;
        } else if (selectedMunicipality.equals("Rosario, Batangas")) {
            shippingFee = 80.0;
        } else if (selectedMunicipality.equals("San Jose, Batangas")) {
            shippingFee = 90.0;
        } else {
            shippingFee = 0.0;
        }

        updateTotalPriceDisplay();
    }

    private void placeOrder() {
        int selectedOrderTypeId = orderTypeGroup.getCheckedRadioButtonId();
        if (selectedOrderTypeId == -1) {
            Toast.makeText(this, "Please select Delivery or Pickup.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isDelivery = (selectedOrderTypeId == R.id.radioDelivery);
        String address;
        if (isDelivery) {
            String municipality = municipalitySpinner.getSelectedItem() != null
                    ? municipalitySpinner.getSelectedItem().toString() : "";
            String barangay = barangaySpinner.getSelectedItem() != null
                    ? barangaySpinner.getSelectedItem().toString() : "";
            if (TextUtils.isEmpty(municipality) || municipality.equals("Select Municipality")
                    || TextUtils.isEmpty(barangay) || barangay.equals("Select Barangay")) {
                Toast.makeText(this, "Please select Municipality and Barangay.", Toast.LENGTH_SHORT).show();
                return;
            }
            address = barangay + ", " + municipality;
        } else {
            address = "In store";
        }

        int selectedPaymentId = paymentRadioGroup.getCheckedRadioButtonId();
        if (selectedPaymentId == -1) {
            Toast.makeText(this, "Please select a payment method.", Toast.LENGTH_SHORT).show();
            return;
        }

        RadioButton selectedPayment = findViewById(selectedPaymentId);
        String paymentMethod = selectedPayment.getText().toString();

        if (paymentMethod.equals("GCash") && uploadedImageUrl == null) {
            Toast.makeText(this, "Please upload proof of payment.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isPickup = (orderTypeGroup.getCheckedRadioButtonId() == R.id.radioPickup);
        if (isPickup && paymentMethod.equals("Cash") && uploadedImageUrl == null) {
            Toast.makeText(this, "For Pickup + Cash, please upload your 30% GCash downpayment proof.", Toast.LENGTH_LONG).show();
            return;
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "You must be logged in to place an order.", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();

        DatabaseReference userRef = FirebaseDatabase.getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("users")
                .child(userId);

        userRef.get().addOnCompleteListener(task -> {
            String fullName = "Guest";
            String phoneNumber = "N/A";

            if (task.isSuccessful() && task.getResult() != null) {
                if (task.getResult().child("name").exists()) {
                    fullName = task.getResult().child("name").getValue(String.class);
                }
                if (task.getResult().child("phone").exists()) {
                    phoneNumber = task.getResult().child("phone").getValue(String.class);
                }
            }

            double totalPrice = 0 + shippingFee;
            List<Map<String, Object>> productsList = new ArrayList<>();

            for (CartItem item : cartItemList) {
                if (item.getProductId() == null || item.getProductId().isEmpty()) {
                    Log.e("CHECKOUT_DEBUG", "Skipping product with null productId: " + item.getName());
                    continue;
                }
                Map<String, Object> productMap = new HashMap<>();
                productMap.put("productId", item.getProductId());
                productMap.put("name", item.getName());
                productMap.put("quantity", item.getQuantity());
                productMap.put("size", item.getSize());
                productMap.put("price", item.getPrice());
                productMap.put("imageUrl", item.getImageUrl());
                productsList.add(productMap);
                totalPrice += item.getPrice() * item.getQuantity();
            }

            Map<String, Object> orderData = new HashMap<>();
            orderData.put("userId", userId);
            orderData.put("name", fullName);
            orderData.put("phone", phoneNumber);
            orderData.put("prices", totalPrice);
            orderData.put("orderType", isDelivery ? "Delivery" : "Pickup");
            orderData.put("address", address);
            orderData.put("estimatedTime", "2 hours 10 minutes");
            orderData.put("paymentMethod", paymentMethod);
            orderData.put("proofOfPayment", uploadedImageUrl);
            orderData.put("products", productsList);
            orderData.put("shippingFee", shippingFee);
            orderData.put("status", "Pending");
            orderData.put("timestamp", System.currentTimeMillis());
            if (!isDelivery && paymentMethod.equals("Cash")) {
                double grandTotal = totalPrice;
                double downPayment = grandTotal * 0.30;
                double remainingBalance = grandTotal - downPayment;

                orderData.put("downPayment", downPayment);
                orderData.put("remainingBalance", remainingBalance);
            }

            ordersRef.child("lastOrderId").get().addOnCompleteListener(taskId -> {
                long newOrderId = 1000001;

                if (taskId.isSuccessful() && taskId.getResult().exists()) {
                    try {
                        long lastId = taskId.getResult().getValue(Long.class);
                        if (lastId < 1000000) {
                            lastId = 1000000;
                        }
                        newOrderId = lastId + 1;
                    } catch (Exception e) {
                        Log.e("ORDER_ID", "Error reading last order id: " + e.getMessage());
                    }
                }

                ordersRef.child("lastOrderId").setValue(newOrderId);

                orderData.put("orderId", String.valueOf(newOrderId));

                ordersRef.child(String.valueOf(newOrderId)).setValue(orderData).addOnCompleteListener(saveTask -> {
                    if (saveTask.isSuccessful()) {

                        DatabaseReference cartRef = FirebaseDatabase.getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                .getReference("cart")
                                .child(userId);

                        for (CartItem item : cartItemList) {
                            if (item.getProductId() != null && !item.getProductId().isEmpty()) {
                                String safeKey = getSafeKey(item.getProductId(), item.getSize());
                                cartRef.child(safeKey).removeValue();

                            }
                        }

                        Toast.makeText(this, "Order placed successfully!", Toast.LENGTH_SHORT).show();
                        CheckoutData.setSelectedItems(null);
                        CartData.cartItemList.removeAll(cartItemList);
                        setResult(RESULT_OK);
                        finish();

                    } else {
                        Toast.makeText(this, "Failed to place order: " + saveTask.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            });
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
}