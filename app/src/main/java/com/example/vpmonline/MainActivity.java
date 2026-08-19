package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import android.Manifest;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText editTextEmail, etPassword;
    private Button buttonLogin, buttonCreateAccount;
    private TextView textForgotPassword;
    private FirebaseAuth mAuth;

    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final int NOTIFICATION_REQUEST_CODE = 101;
    private static final int LOCATION_REQUEST_CODE = 102;


    // 🔹 Added missing variable
    private boolean isPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        requestNotificationPermissionFirst();

        checkPermissions();

        // Check internet at startup
        if (!isInternetAvailable()) {
            showNoInternetDialog();
        }

        // Initialize FirebaseAuth
        mAuth = FirebaseAuth.getInstance();

        // Bind views
        editTextEmail = findViewById(R.id.editTextEmail);
        etPassword = findViewById(R.id.editTextPassword);
        buttonLogin = findViewById(R.id.buttonLogin);
        buttonCreateAccount = findViewById(R.id.buttonCreateAccount);
        textForgotPassword = findViewById(R.id.textForgotPassword);

        setupPasswordToggle();

        // Navigate to Sign Up
        buttonCreateAccount.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, SignUppActivity.class))
        );

        // Navigate to Forgot Password
        textForgotPassword.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, ForgotPassActivity.class))
        );

        // Login button logic
        buttonLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String email = editTextEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        // Validation
        if (email.isEmpty()) {
            editTextEmail.setError("Email is required");
            editTextEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editTextEmail.setError("Enter a valid email");
            editTextEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return;
        }

        loginUser(email, password);
    }

    private void loginUser(String email, String password) {
        if (!isInternetAvailable()) {
            showNoInternetDialog();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            if (user.isEmailVerified()) {
                                // Update status to "Active"
                                DatabaseReference userRef = FirebaseDatabase.getInstance(
                                        "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
                                ).getReference("users").child(user.getUid());

                                userRef.child("status").setValue("Active")
                                        .addOnCompleteListener(updateTask -> {
                                            if (updateTask.isSuccessful()) {
                                                Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show();
                                                goToMainpage();
                                            } else {
                                                Toast.makeText(this, "Failed to update status: "
                                                        + updateTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                                            }
                                        });

                            } else {
                                Toast.makeText(this, "Please verify your email first!", Toast.LENGTH_LONG).show();
                                mAuth.signOut();
                            }
                        }
                    } else {
                        Toast.makeText(this, "Login failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setupPasswordToggle() {
        etPassword.setOnTouchListener((v, event) -> {
            final int DRAWABLE_RIGHT_INDEX = 2; // right drawable index

            if (event.getAction() == MotionEvent.ACTION_UP) {
                EditText editText = (EditText) v;
                if (editText.getCompoundDrawables()[DRAWABLE_RIGHT_INDEX] != null) {
                    float eventX = event.getX();
                    float drawableRightEdge = editText.getWidth() - editText.getPaddingRight();
                    float drawableLeftEdge = drawableRightEdge -
                            editText.getCompoundDrawables()[DRAWABLE_RIGHT_INDEX].getIntrinsicWidth();

                    if (eventX >= drawableLeftEdge && eventX <= drawableRightEdge) {
                        togglePasswordVisibility();
                        return true;
                    }
                }
            }
            return false;
        });
    }

    private void togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible;

        if (isPasswordVisible) {
            // Show password
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            etPassword.setCompoundDrawablesWithIntrinsicBounds(
                    null, null,
                    ContextCompat.getDrawable(this, R.drawable.ic_visibility),
                    null
            );
        } else {
            // Hide password
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            etPassword.setCompoundDrawablesWithIntrinsicBounds(
                    null, null,
                    ContextCompat.getDrawable(this, R.drawable.ic_visibility_off),
                    null
            );
        }

        etPassword.setSelection(etPassword.getText().length()); // keep cursor at end
    }

    private void goToMainpage() {
        Intent intent = new Intent(MainActivity.this, MainpageActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private boolean isInternetAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        return activeNetwork != null && activeNetwork.isConnected();
    }

    private void showNoInternetDialog() {
        new AlertDialog.Builder(this)
                .setTitle("No Internet Connection")
                .setMessage("Please connect to the internet to continue.")
                .setCancelable(false)
                .setPositiveButton("Exit", (dialog, which) -> finish())
                .show();
    }

    private void checkPermissions() {
        List<String> permissionsNeeded = new ArrayList<>();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.READ_EXTERNAL_STORAGE);
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        }

        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(
                    this,
                    permissionsNeeded.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE
            );
        } else {
            // Storage permissions granted, now request notifications
            requestNotificationPermissionFirst();
        }
    }

    private void requestNotificationPermissionFirst() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                new AlertDialog.Builder(this)
                        .setTitle("Enable Notifications")
                        .setMessage("VPM ONLINE would like to send you notifications for updates and orders.")
                        .setCancelable(false)
                        .setPositiveButton("Allow", (dialog, which) -> {
                            ActivityCompat.requestPermissions(
                                    MainActivity.this,
                                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                                    NOTIFICATION_REQUEST_CODE
                            );
                        })
                        .show();

            } else {
                // Already granted
                askLocationPermission();
            }
        } else {
            askLocationPermission();
        }
    }

    private void askLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    MainActivity.this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_REQUEST_CODE
            );
        } else {
            continueLogin();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE) {
            continueLogin();
        }

        if (requestCode == NOTIFICATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notifications allowed", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Notifications denied", Toast.LENGTH_SHORT).show();
            }
            // 🔹 Request location permission after notification
            askLocationPermission();
        }

        if (requestCode == LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Location permission granted", Toast.LENGTH_SHORT).show();
                continueLogin();
            } else {
                Toast.makeText(this,
                        "Location permission denied. Please enable Location in App Settings.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void continueLogin() {
        Toast.makeText(this, "All permissions granted", Toast.LENGTH_SHORT).show();
    }

}

