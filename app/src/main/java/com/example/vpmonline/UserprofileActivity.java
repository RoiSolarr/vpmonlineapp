package com.example.vpmonline;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.material.badge.ExperimentalBadgeUtils;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Picasso;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.badge.BadgeUtils;

import java.util.HashMap;
import java.util.Map;

public class UserprofileActivity extends AppCompatActivity {
    private static final int PICK_IMAGE = 100;

    EditText editFirstName, editLastName, editEmail, editPhone, editAddress;
    TextView textGreeting;
    EditText editTextCurrentPassword, editTextNewPassword, editTextConfirmPassword;
    ImageView imageProfile, backbtns, ordersIcon;
    Button buttonChangePhoto, buttonSaveChanges, buttonLogout;
    LinearLayout buttonOrder, buttonOrderHistory;
    Uri imageUri;

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private AlertDialog noInternetDialog;
    private boolean isCurrentPasswordVisible = false;
    private boolean isNewPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    private TextView mssgOrderBadge;


    DatabaseReference databaseReference;
    FirebaseAuth auth;

    @SuppressLint("WrongViewCast")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.userprofile);

        setupNetworkMonitor();

        setupApprovedOrdersBadge();

        CloudinaryManager.init(this);

        // Firebase
        auth = FirebaseAuth.getInstance();
        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        );
        databaseReference = database.getReference("users");

        // Initialize views
        editFirstName = findViewById(R.id.editFirstName);
        editLastName = findViewById(R.id.editLastName);
        editEmail = findViewById(R.id.editEmail);
        editPhone = findViewById(R.id.editPhone);
        editAddress = findViewById(R.id.editAddress);
        textGreeting = findViewById(R.id.textGreeting);

        ordersIcon = findViewById(R.id.ordersIcons);

        editTextCurrentPassword = findViewById(R.id.editTextCurrentPassword);
        editTextNewPassword = findViewById(R.id.editTextNewPassword);
        editTextConfirmPassword = findViewById(R.id.editTextConfirmPassword);

        imageProfile = findViewById(R.id.imageProfile);
        buttonChangePhoto = findViewById(R.id.buttonChangePhoto);
        backbtns = findViewById(R.id.backbtn);
        buttonOrder = findViewById(R.id.buttonOrders);
        buttonOrderHistory = findViewById(R.id.buttonOrderHistory);
        buttonSaveChanges = findViewById(R.id.buttonSaveChanges);
        buttonLogout = findViewById(R.id.buttonLogout);

        setupPasswordToggle(editTextCurrentPassword, "current");
        setupPasswordToggle(editTextNewPassword, "new");
        setupPasswordToggle(editTextConfirmPassword, "confirm");


        // Load user profile
        loadUserProfile();

        // Change photo
        buttonChangePhoto.setOnClickListener(v -> {
            Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            startActivityForResult(galleryIntent, PICK_IMAGE);
        });

        // Back button
        backbtns.setOnClickListener(v -> onBackPressed());

        // Orders
        buttonOrder.setOnClickListener(v -> {
            startActivity(new Intent(UserprofileActivity.this, OrdersActivity.class));
        });

        buttonOrderHistory.setOnClickListener(v -> {
            Intent intent = new Intent(UserprofileActivity.this, OrderHistoryActivity.class);
            startActivity(intent);
        });

        // Save changes
        buttonSaveChanges.setOnClickListener(v -> saveChanges());

        // Logout
        buttonLogout.setOnClickListener(v -> {
            auth.signOut();
            Intent intent = new Intent(UserprofileActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void loadUserProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            String userId = user.getUid();
            databaseReference.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        String firstName = snapshot.child("firstName").getValue(String.class);
                        String lastName = snapshot.child("lastName").getValue(String.class);
                        String email = snapshot.child("email").getValue(String.class);
                        String phone = snapshot.child("phone").getValue(String.class);
                        String address = snapshot.child("address").getValue(String.class);
                        String profileImageUrl = snapshot.child("profileImageUrl").getValue(String.class); // new

                        if (firstName != null) {
                            editFirstName.setText(firstName);
                            textGreeting.setText("Hi, " + firstName);
                        }
                        if (lastName != null) editLastName.setText(lastName);
                        if (email != null) editEmail.setText(email);
                        if (phone != null) editPhone.setText(phone);
                        if (address != null) editAddress.setText(address);

                        // Load profile image
                        if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                            Picasso.get().load(profileImageUrl).into(imageProfile);
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void saveChanges() {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            String userId = user.getUid();

            String phone = editPhone.getText().toString().trim();

            // ✅ PHONE VALIDATION: Must start with 09 and have exactly 11 digits
            if (!phone.matches("^(09)\\d{9}$")) {
                editPhone.setError("Enter a valid PH number (e.g., 09171234567)");
                editPhone.requestFocus();
                return;
            }
            

            // Collect updated data
            Map<String, Object> updates = new HashMap<>();
            updates.put("firstName", editFirstName.getText().toString().trim());
            updates.put("lastName", editLastName.getText().toString().trim());
            updates.put("email", editEmail.getText().toString().trim());
            updates.put("phone", phone);
            updates.put("address", editAddress.getText().toString().trim());

            // Update in database
            databaseReference.child(userId).updateChildren(updates).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(UserprofileActivity.this, "Profile updated!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(UserprofileActivity.this, "Update failed!", Toast.LENGTH_SHORT).show();
                }
            });

            // Handle password update
            String currentPass = editTextCurrentPassword.getText().toString().trim();
            String newPass = editTextNewPassword.getText().toString().trim();
            String confirmPass = editTextConfirmPassword.getText().toString().trim();

            if (!currentPass.isEmpty() && !newPass.isEmpty() && newPass.equals(confirmPass)) {
                AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPass);

                // Re-authenticate before changing password
                user.reauthenticate(credential).addOnCompleteListener(authTask -> {
                    if (authTask.isSuccessful()) {
                        user.updatePassword(newPass).addOnCompleteListener(updateTask -> {
                            if (updateTask.isSuccessful()) {
                                Toast.makeText(UserprofileActivity.this, "Password updated!", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(UserprofileActivity.this, "Password update failed!", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        Toast.makeText(UserprofileActivity.this, "Current password incorrect!", Toast.LENGTH_SHORT).show();
                    }
                });
            } else if (!newPass.equals(confirmPass)) {
                Toast.makeText(this, "New passwords do not match!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            // Display selected image immediately
            imageProfile.setImageURI(imageUri);

            // Upload to Cloudinary
            uploadProfilePicture(imageUri);
        }
    }

    private void uploadProfilePicture(Uri uri) {
        Map<String, String> options = new HashMap<>();
        options.put("resource_type", "image");

        MediaManager.get().upload(uri)
                .options(options)
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                        Toast.makeText(UserprofileActivity.this, "Uploading profile picture...", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) { }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String imageUrl = resultData.get("secure_url").toString();

                        // Save URL in Firebase
                        FirebaseDatabase.getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                .getReference("users")
                                .child(FirebaseAuth.getInstance().getCurrentUser().getUid())
                                .child("profileImageUrl")
                                .setValue(imageUrl);

                        // Load uploaded image
                        Picasso.get().load(imageUrl).into(imageProfile);

                        Toast.makeText(UserprofileActivity.this, "Profile picture updated!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        Toast.makeText(UserprofileActivity.this, "Upload failed: " + error.getDescription(), Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) { }
                }).dispatch();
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

    @SuppressLint("ClickableViewAccessibility")
    private void setupPasswordToggle(EditText editText, String type) {
        editText.setOnTouchListener((v, event) -> {
            final int DRAWABLE_RIGHT = 2; // index for right drawable

            if (event.getAction() == android.view.MotionEvent.ACTION_UP) {
                if (editText.getCompoundDrawables()[DRAWABLE_RIGHT] != null) {
                    float touchX = event.getX();
                    float drawableRightEdge = editText.getWidth() - editText.getPaddingRight();
                    float drawableLeftEdge = drawableRightEdge -
                            editText.getCompoundDrawables()[DRAWABLE_RIGHT].getIntrinsicWidth();

                    if (touchX >= drawableLeftEdge && touchX <= drawableRightEdge) {
                        togglePasswordVisibility(editText, type);
                        return true;
                    }
                }
            }
            return false;
        });
    }

    private void togglePasswordVisibility(EditText editText, String type) {
        boolean isVisible;

        switch (type) {
            case "current":
                isVisible = isCurrentPasswordVisible;
                break;
            case "new":
                isVisible = isNewPasswordVisible;
                break;
            default:
                isVisible = isConfirmPasswordVisible;
                break;
        }

        if (isVisible) {
            // Hide password
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            editText.setCompoundDrawablesWithIntrinsicBounds(
                    null, null,
                    ContextCompat.getDrawable(this, R.drawable.ic_visibility_off),
                    null
            );
        } else {
            // Show password
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            editText.setCompoundDrawablesWithIntrinsicBounds(
                    null, null,
                    ContextCompat.getDrawable(this, R.drawable.ic_visibility),
                    null
            );
        }

        editText.setSelection(editText.getText().length()); // Keep cursor at end

        // Update visibility state
        switch (type) {
            case "current":
                isCurrentPasswordVisible = !isVisible;
                break;
            case "new":
                isNewPasswordVisible = !isVisible;
                break;
            case "confirm":
                isConfirmPasswordVisible = !isVisible;
                break;
        }
    }

    private void setupApprovedOrdersBadge() {
        mssgOrderBadge = findViewById(R.id.mssgOrderBadge); // your account badge
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Log.w("OrdersBadge", "User not logged in yet");
            return;
        }

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference ordersRef = FirebaseDatabase.getInstance(
                        "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("orders");

        Query userOrdersQuery = ordersRef.orderByChild("userId").equalTo(userId);

        userOrdersQuery.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int approvedCount = 0;
                Log.d("OrdersBadge", "Orders snapshot count: " + snapshot.getChildrenCount());

                for (DataSnapshot orderSnap : snapshot.getChildren()) {
                    String status = orderSnap.child("status").getValue(String.class);
                    Log.d("OrdersBadge", "OrderId: " + orderSnap.getKey() + ", Status: " + status);

                    if (status != null && status.trim().equalsIgnoreCase("Approved")) {
                        approvedCount++;
                    }
                }

                if (approvedCount > 0) {
                    mssgOrderBadge.setVisibility(View.VISIBLE);
                    mssgOrderBadge.setText(String.valueOf(approvedCount));
                } else {
                    mssgOrderBadge.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("OrdersBadge", "Failed to read orders", error.toException());
            }
        });
    }
}