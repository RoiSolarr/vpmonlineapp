package com.example.vpmonline;

import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Patterns;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import android.os.CountDownTimer;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class SignUppActivity extends AppCompatActivity {

    private EditText editTextFirstName, editTextLastName, editTextPhone, editTextEmail, editTextOtp;
    private EditText etPassword, editTextConfirmPassword;
    private TextView tvPasswordHints, tvPasswordMatch;
    private Button buttonSignUp, buttonSendOTP;
    private TextView textTimer;
    private ImageView backbtns;
    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    private boolean isPhoneVerified = false;



    private TextView textViewTermsDropdown, textViewTermsFull;
    private LinearLayout layoutTermsFull;
    private CheckBox checkBoxAgreeInside;

    private FirebaseAuth auth;
    private DatabaseReference databaseReference;

    private String semaphoreApiKey = BuildConfig.SEMAPHORE_API_KEY;
    private String generatedOtp = "";
    private CountDownTimer otpTimer;
    private Handler handler = new Handler(Looper.getMainLooper());

    private static final Pattern UPPERCASE_PATTERN = Pattern.compile(".*[A-Z].*");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile(".*[a-z].*");
    private static final Pattern DIGIT_PATTERN = Pattern.compile(".*\\d.*");
    private static final Pattern SPECIAL_PATTERN = Pattern.compile(".*[!@#$%^*()_\\+-=\\[\\]{}|;:,.<>?].*");


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.sign_upp);

        // Firebase Auth & Database initialization
        auth = FirebaseAuth.getInstance();
        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        );
        databaseReference = database.getReference("users");

        // Initialize Views
        editTextFirstName = findViewById(R.id.editTextFirstName);
        editTextLastName = findViewById(R.id.editTextLastName);
        editTextPhone = findViewById(R.id.editTextPhone);
        editTextOtp = findViewById(R.id.editTextOtp);
        buttonSendOTP = findViewById(R.id.buttonSendOTP);
        textTimer = findViewById(R.id.textTimer);
        editTextPhone.setInputType(InputType.TYPE_CLASS_NUMBER);
        editTextPhone.setFilters(new InputFilter[]{new InputFilter.LengthFilter(11)});
        editTextPhone.setLongClickable(false);
        editTextPhone.setTextIsSelectable(false);
        editTextEmail = findViewById(R.id.editTextEmail);
        etPassword = findViewById(R.id.editTextPasswords);
        editTextConfirmPassword = findViewById(R.id.editTextConfirmPassword);
        buttonSignUp = findViewById(R.id.buttonSignUp);
        backbtns = findViewById(R.id.backbtn);
        tvPasswordHints = findViewById(R.id.tvPasswordHints);
        tvPasswordMatch = findViewById(R.id.tvPasswordMatch);

        textViewTermsDropdown = findViewById(R.id.textViewTermsDropdown);
        layoutTermsFull = findViewById(R.id.layoutTermsFull);
        textViewTermsFull = findViewById(R.id.textViewTermsFull);
        checkBoxAgreeInside = findViewById(R.id.checkBoxAgreeInside);

        setupPasswordToggle(etPassword, true);
        setupPasswordToggle(editTextConfirmPassword, false);

        setupPasswordTextWatcher();
        setupConfirmPasswordTextWatcher();

        buttonSendOTP.setOnClickListener(v -> sendOtp());


        // Set full Terms text
        String fullTerms = "Terms and Conditions\n\n" +
                "Welcome to VPM ONLINE! By creating an account and using our app, you agree to the following terms and conditions:\n\n" +
                "1. Account Registration\n- Users must provide accurate and complete information.\n- Keep your account credentials safe and confidential.\n\n" +
                "2. Product Orders\n- All products are sourced from our hardware inventory.\n- Product images, descriptions, and prices are for reference only.\n\n" +
                "3. Payment\n- Orders will be processed once payment is confirmed.\n\n" +
                "4. Shipping and Delivery\n- Delivery times are estimates and may vary.\n- Users are responsible for correct delivery details.\n\n" +
                "5. Cancellations\n- Orders can be canceled before shipment.\n\n" +
                "6. User Conduct\n- No illegal activity or rights infringement.\n- Fraudulent activity may result in account termination.\n\n" +
                "7. Intellectual Property\n- All app content belongs to [Your Company Name].\n- No reproduction without permission.\n\n" +
                "8. Limitation of Liability\n- We are not liable for damages resulting from app use or purchased products.\n\n" +
                "9. Changes to Terms\n- Terms may be updated at any time. Continued use means acceptance.\n\n" +
                "10. Contact Us\n- Questions: [vpmonline8@gmail.com]";
        textViewTermsFull.setText(fullTerms);

        // Toggle dropdown visibility
        textViewTermsDropdown.setOnClickListener(v -> {
            if (layoutTermsFull.getVisibility() == View.GONE) {
                layoutTermsFull.setVisibility(View.VISIBLE);
                textViewTermsDropdown.setText("Hide Terms and Conditions");
            } else {
                layoutTermsFull.setVisibility(View.GONE);
                textViewTermsDropdown.setText("Tap to read full Terms and Conditions");
            }
        });

        // Enable Sign Up button only if checkbox inside is checked
        checkBoxAgreeInside.setOnCheckedChangeListener((buttonView, isChecked) -> {
            buttonSignUp.setEnabled(isChecked);
        });

        backbtns.setOnClickListener(v -> finish());
        buttonSignUp.setOnClickListener(v -> {
            if (!checkBoxAgreeInside.isChecked()) {
                // Show alert dialog if user didn't agree
                new AlertDialog.Builder(SignUppActivity.this)
                        .setTitle("Terms & Conditions")
                        .setMessage("Please agree to the Terms and Conditions to sign up.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }
            signUpUser();
        });
    }

    private void setupPasswordTextWatcher() {
        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String password = s.toString();
                updatePasswordHints(password);
            }
        });
    }

    private void setupConfirmPasswordTextWatcher() {
        editTextConfirmPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String confirm = s.toString();
                String password = etPassword.getText().toString();
                updatePasswordMatch(confirm, password);
            }
        });
    }

    // New: Update match feedback
    private void updatePasswordMatch(String confirm, String password) {
        if (TextUtils.isEmpty(confirm) || TextUtils.isEmpty(password)) {
            tvPasswordMatch.setText("");
            tvPasswordMatch.setVisibility(View.GONE);
            return;
        }

        if (confirm.equals(password)) {
            tvPasswordMatch.setText("Passwords match ✅");
            tvPasswordMatch.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        } else {
            tvPasswordMatch.setText("Passwords don't match ❌");
            tvPasswordMatch.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        }
        tvPasswordMatch.setVisibility(View.VISIBLE);
    }

    // Update hints based on current password
    private void updatePasswordHints(String password) {
        boolean hasLength = password.length() >= 8;
        boolean hasUpper = UPPERCASE_PATTERN.matcher(password).matches();
        boolean hasLower = LOWERCASE_PATTERN.matcher(password).matches();
        boolean hasDigit = DIGIT_PATTERN.matcher(password).matches();
        boolean hasSpecial = SPECIAL_PATTERN.matcher(password).matches();

        int metCount = 0;
        if (hasLength) metCount++;
        if (hasUpper) metCount++;
        if (hasLower) metCount++;
        if (hasDigit) metCount++;
        if (hasSpecial) metCount++;

        // If all criteria met: Show "Strong password!" then hide after delay
        if (metCount == 5) {
            tvPasswordHints.setText("Strong password! 💪");
            tvPasswordHints.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            tvPasswordHints.setVisibility(View.VISIBLE);

            // Delay hide with fade-out animation (2 seconds)
            handler.postDelayed(() -> {
                AlphaAnimation fadeOut = new AlphaAnimation(1.0f, 0.0f);
                fadeOut.setDuration(500); // 0.5s fade
                fadeOut.setFillAfter(true);
                tvPasswordHints.startAnimation(fadeOut);
                tvPasswordHints.setVisibility(View.GONE);
            }, 20000);
            return;
        }

        // Otherwise: Show checklist with checkmarks and suggestion
        tvPasswordHints.setVisibility(View.VISIBLE);
        StringBuilder hints = new StringBuilder();
        int color = metCount >= 3 ? getResources().getColor(android.R.color.holo_orange_dark) :
                getResources().getColor(android.R.color.holo_red_dark);

        // Build checklist (hides bullets, uses ✅/❌)
        hints.append(hasLength ? "✅ " : "❌ ").append("At least 8 characters\n");
        hints.append(hasUpper ? "✅ " : "❌ ").append("At least one uppercase letter (A-Z)\n");
        hints.append(hasLower ? "✅ " : "❌ ").append("At least one lowercase letter (a-z)\n");
        hints.append(hasDigit ? "✅ " : "❌ ").append("At least one number (0-9)\n");
        hints.append(hasSpecial ? "✅ " : "❌ ").append("At least one special character (!@#$%^*()_+-=[]{}|;:,.?)\n");

        // Suggestion for next unmet
        if (metCount < 5) {
            String suggestion = getNextSuggestion(hasLength, hasUpper, hasLower, hasDigit, hasSpecial);
            hints.append("\n💡 Suggestion: Add a ").append(suggestion).append(".");
        }

        tvPasswordHints.setText(hints.toString());
        tvPasswordHints.setTextColor(color);
    }

    // Suggest the next requirement to add
    private String getNextSuggestion(boolean hasLength, boolean hasUpper, boolean hasLower, boolean hasDigit, boolean hasSpecial) {
        if (!hasLength) return "longer password";
        if (!hasUpper) return "uppercase letter";
        if (!hasLower) return "lowercase letter";
        if (!hasDigit) return "number";
        if (!hasSpecial) return "special character";
        return "stronger element";
    }

    private void signUpUser() {
        String firstName = editTextFirstName.getText().toString().trim();
        String lastName = editTextLastName.getText().toString().trim();
        String phone = editTextPhone.getText().toString().trim();
        String email = editTextEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword = editTextConfirmPassword.getText().toString();
        String otpInput = editTextOtp.getText().toString().trim();

        // === Validations (same as before) ===
        if (TextUtils.isEmpty(firstName)) { editTextFirstName.setError("Required"); return; }
        if (TextUtils.isEmpty(lastName)) { editTextLastName.setError("Required"); return; }
        if (TextUtils.isEmpty(phone)) { editTextPhone.setError("Required"); return; }
        if (TextUtils.isEmpty(email)) { editTextEmail.setError("Required"); return; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { editTextEmail.setError("Enter a valid email"); return; }
        if (TextUtils.isEmpty(password)) { etPassword.setError("Required"); return; }

        if (password.length() < 8) {
            etPassword.setError("Password must be at least 8 characters");
            return;
        }
        if (!UPPERCASE_PATTERN.matcher(password).matches()) {
            etPassword.setError("Password must include at least one uppercase letter (A-Z)");
            return;
        }
        if (!LOWERCASE_PATTERN.matcher(password).matches()) {
            etPassword.setError("Password must include at least one lowercase letter (a-z)");
            return;
        }
        if (!DIGIT_PATTERN.matcher(password).matches()) {
            etPassword.setError("Password must include at least one number (0-9)");
            return;
        }
        if (!SPECIAL_PATTERN.matcher(password).matches()) {
            etPassword.setError("Password must include at least one special character (!@#$%^*()_+-=[]{}|;:,.<>?)");
            return;
        }

        if (!password.equals(confirmPassword)) { editTextConfirmPassword.setError("Passwords do not match"); return; }
        if (TextUtils.isEmpty(otpInput)) { editTextOtp.setError("Enter OTP"); return; }

        if (!otpInput.equals(generatedOtp)) {
            editTextOtp.setError("Incorrect OTP");
            editTextOtp.requestFocus();
            return;
        }

        if (!isNetworkAvailable()) {
            showNoInternetDialog();
            return;
        }

        // === Check if phone already exists in database ===
        databaseReference.orderByChild("phone").equalTo(phone)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult().exists()) {
                        // Phone number already exists
                        editTextPhone.setError("Phone number already registered");
                        editTextPhone.requestFocus();
                    } else {
                        // Phone not used yet → create Firebase Auth account
                        auth.createUserWithEmailAndPassword(email, password)
                                .addOnCompleteListener(authTask -> {
                                    if (authTask.isSuccessful()) {
                                        FirebaseUser user = auth.getCurrentUser();
                                        if (user != null) {
                                            saveUserInfo(user, firstName, lastName, phone);
                                        }
                                    } else {
                                        Toast.makeText(this, "Sign up failed: " + authTask.getException().getMessage(),
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                    }
                });
    }

    private void saveUserInfo(FirebaseUser user, String firstName, String lastName, String phone) {
        String userId = user.getUid();
        long dateJoined = System.currentTimeMillis();
        String fullName = firstName + " " + lastName;

        Map<String, Object> userMap = new HashMap<>();
        userMap.put("firstName", firstName);
        userMap.put("lastName", lastName);
        userMap.put("name", fullName);
        userMap.put("email", user.getEmail());
        userMap.put("phone", phone);
        userMap.put("dateJoined", dateJoined);
        userMap.put("status", "Pending");

        databaseReference.child(userId).setValue(userMap)
                .addOnCompleteListener(dbTask -> {
                    if (dbTask.isSuccessful()) {
                        // Send email verification after saving
                        user.sendEmailVerification()
                                .addOnCompleteListener(verifyTask -> {
                                    if (verifyTask.isSuccessful()) {
                                        Toast.makeText(this,
                                                "Account created! Verification email sent. Check your email.",
                                                Toast.LENGTH_LONG).show();
                                        Intent intent = new Intent(SignUppActivity.this, MainActivity.class);
                                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                        startActivity(intent);
                                        finish();
                                    } else {
                                        Toast.makeText(this,
                                                "Failed to send verification email: " + verifyTask.getException().getMessage(),
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                    } else {
                        Toast.makeText(this, "Failed to save user info: " + dbTask.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnected();
        }
        return false;
    }

    private void showNoInternetDialog() {
        new AlertDialog.Builder(this)
                .setTitle("No Internet Connection")
                .setMessage("Connect to the internet to continue.")
                .setPositiveButton("OK", null)
                .show();
    }
    private void setupPasswordToggle(EditText editText, boolean isMainPassword) {
        editText.setCompoundDrawablesWithIntrinsicBounds(
                null, null,
                ContextCompat.getDrawable(this, R.drawable.ic_visibility_off),
                null
        );

        editText.setOnTouchListener((v, event) -> {
            final int DRAWABLE_RIGHT_INDEX = 2;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (editText.getCompoundDrawables()[DRAWABLE_RIGHT_INDEX] != null) {
                    float touchX = event.getX();
                    float drawableRightEdge = editText.getWidth() - editText.getPaddingRight();
                    float drawableLeftEdge = drawableRightEdge -
                            editText.getCompoundDrawables()[DRAWABLE_RIGHT_INDEX].getIntrinsicWidth();

                    if (touchX >= drawableLeftEdge && touchX <= drawableRightEdge) {
                        if (isMainPassword) {
                            togglePasswordVisibility(editText, true);
                        } else {
                            togglePasswordVisibility(editText, false);
                        }
                        return true;
                    }
                }
            }
            return false;
        });
    }

    private void togglePasswordVisibility(EditText editText, boolean isMainPassword) {
        if (isMainPassword) {
            isPasswordVisible = !isPasswordVisible;
            if (isPasswordVisible) {
                editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                editText.setCompoundDrawablesWithIntrinsicBounds(null, null,
                        ContextCompat.getDrawable(this, R.drawable.ic_visibility), null);
            } else {
                editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                editText.setCompoundDrawablesWithIntrinsicBounds(null, null,
                        ContextCompat.getDrawable(this, R.drawable.ic_visibility_off), null);
            }
        } else {
            isConfirmPasswordVisible = !isConfirmPasswordVisible;
            if (isConfirmPasswordVisible) {
                editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                editText.setCompoundDrawablesWithIntrinsicBounds(null, null,
                        ContextCompat.getDrawable(this, R.drawable.ic_visibility), null);
            } else {
                editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                editText.setCompoundDrawablesWithIntrinsicBounds(null, null,
                        ContextCompat.getDrawable(this, R.drawable.ic_visibility_off), null);
            }
        }
        editText.setSelection(editText.getText().length());
    }

    private void sendOtp() {
        String phone = editTextPhone.getText().toString().trim();

        if (phone.length() != 11) {
            editTextPhone.setError("Enter valid 11-digit phone number");
            return;
        }

        generatedOtp = String.valueOf((int) (Math.random() * 9000) + 1000);
        String message = "Your VPM Online verification code is: " + generatedOtp;

        sendSmsSemaphore(phone, message);

        // After sending, change button to "Resend OTP"
        buttonSendOTP.setText("Resend OTP");

        // Start countdown
        startOtpTimer();
    }

    private void startOtpTimer() {

        buttonSendOTP.setEnabled(false);

        if (otpTimer != null)
            otpTimer.cancel();

        otpTimer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long ms) {
                long seconds = ms / 1000;
                textTimer.setText("You can resend in: " + seconds + "s");
            }

            @Override
            public void onFinish() {
                textTimer.setText("");
                buttonSendOTP.setEnabled(true);
            }
        }.start();
    }

    private void sendSmsSemaphore(String phone, String message) {

        OkHttpClient client = new OkHttpClient();

        RequestBody formBody = new FormBody.Builder()
                .add("apikey", semaphoreApiKey)
                .add("number", phone)
                .add("message", message)
                .add("sendername", "VPMTrading")
                .build();

        Request request = new Request.Builder()
                .url("https://semaphore.co/api/v4/messages")
                .post(formBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(SignUppActivity.this, "Failed to send OTP", Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(Call call, Response response) {
                runOnUiThread(() ->
                        Toast.makeText(SignUppActivity.this, "OTP Sent!", Toast.LENGTH_SHORT).show()
                );
            }
        });
    }

    public void manualVerify(View view) {
        String code = editTextOtp.getText().toString().trim();

        if (code.equals(generatedOtp)) {
            Toast.makeText(this, "Phone Verified!", Toast.LENGTH_SHORT).show();
            isPhoneVerified = true;
            buttonSendOTP.setText("Verified");
            buttonSendOTP.setEnabled(false);
        } else {
            Toast.makeText(this, "Incorrect OTP", Toast.LENGTH_SHORT).show();
        }
    }

}




