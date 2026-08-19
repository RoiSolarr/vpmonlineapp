    package com.example.vpmonline;

    import android.content.Context;
    import android.content.Intent;
    import android.net.ConnectivityManager;
    import android.net.Network;
    import android.net.Uri;
    import android.os.Bundle;
    import android.text.TextUtils;
    import android.util.Log;
    import android.widget.Button;
    import android.widget.EditText;
    import android.widget.ImageView;

    import androidx.annotation.NonNull;
    import androidx.annotation.Nullable;
    import androidx.activity.EdgeToEdge;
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
    import com.google.firebase.database.ChildEventListener;
    import com.google.firebase.database.DataSnapshot;
    import com.google.firebase.database.DatabaseError;
    import com.google.firebase.database.DatabaseReference;
    import com.google.firebase.database.FirebaseDatabase;
    import com.google.firebase.database.ValueEventListener;

    import java.util.ArrayList;
    import java.util.HashMap;
    import java.util.Map;
    import java.util.UUID;

    public class ChatnowActivity extends AppCompatActivity {
        private static final int PICK_IMAGE_REQUEST = 1;
        private ImageView attachImageButton;

        private EditText messageEditText;
        private Button sendButton;
        private RecyclerView chatRecyclerView;
        private ChatAdapter chatAdapter;
        private ArrayList<ChatMessage> messages;

        private DatabaseReference chatRef;
        private FirebaseUser currentUser;

        // User profile info
        private String userId;
        private String fullName = "";
        private String userEmail = "";
        private String userProfilePic = "";

        private ConnectivityManager connectivityManager;
        private ConnectivityManager.NetworkCallback networkCallback;
        private AlertDialog noInternetDialog;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            EdgeToEdge.enable(this);
            setContentView(R.layout.chatnow);

            setupNetworkMonitor();

            CloudinaryManager.init(this);

            // Firebase Auth
            currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null) {
                userId = currentUser.getUid();
                userEmail = currentUser.getEmail();

                // Fetch profile from "users" node
                DatabaseReference userRef = FirebaseDatabase.getInstance(
                                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                        .getReference("users")
                        .child(userId);

                userRef.get().addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String firstName = snapshot.child("firstName").getValue(String.class);
                        String lastName = snapshot.child("lastName").getValue(String.class);
                        fullName = ((firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "")).trim();
                        userProfilePic = snapshot.child("profileImageUrl").getValue(String.class);

                        // Fallbacks
                        if (fullName.isEmpty()) fullName = userEmail;
                        if (TextUtils.isEmpty(userProfilePic))
                            userProfilePic = "https://cdn-icons-png.flaticon.com/512/194/194938.png";
                    } else {
                        // User not in database yet, use email and default pic
                        fullName = userEmail;
                        userProfilePic = "https://cdn-icons-png.flaticon.com/512/194/194938.png";
                    }
                });
            }

            // Firebase chats reference for this user
            chatRef = FirebaseDatabase.getInstance(
                            "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("chats")
                    .child(userId);

            // Initialize UI
            messageEditText = findViewById(R.id.messageEditText);
            sendButton = findViewById(R.id.sendButton);
            chatRecyclerView = findViewById(R.id.chatRecyclerView);
            attachImageButton = findViewById(R.id.attachImageButton);

            // Setup RecyclerView
            messages = new ArrayList<>();
            chatAdapter = new ChatAdapter(messages, userId); // Pass "userId" so adapter knows sender
            chatRecyclerView.setLayoutManager(new LinearLayoutManager(this));
            chatRecyclerView.setAdapter(chatAdapter);

            // Handle send button (text message)
            sendButton.setOnClickListener(v -> {
                String userMessage = messageEditText.getText().toString().trim();
                if (!TextUtils.isEmpty(userMessage) && currentUser != null) {
                    sendMessage(userMessage);
                    messageEditText.setText("");
                }
            });

            // Handle attach button (image upload)
            attachImageButton.setOnClickListener(v -> openFileChooser());

            // Listen for messages
            chatRef.child("messages").addChildEventListener(new ChildEventListener() {
                @Override
                public void onChildAdded(DataSnapshot snapshot, String previousChildName) {
                    ChatMessage chatMessage = snapshot.getValue(ChatMessage.class);
                    if (chatMessage != null) {
                        // Fallback for missing name or profile pic in messages
                        if (TextUtils.isEmpty(chatMessage.getSender())) chatMessage.setSender(fullName);
                        if (TextUtils.isEmpty(chatMessage.getUserProfilePic()))
                            chatMessage.setUserProfilePic(userProfilePic);

                        messages.add(chatMessage);
                        chatAdapter.notifyItemInserted(messages.size() - 1);
                        chatRecyclerView.scrollToPosition(messages.size() - 1);

                    }
                }

                @Override
                public void onChildChanged(DataSnapshot snapshot, String previousChildName) {
                    ChatMessage updatedMsg = snapshot.getValue(ChatMessage.class);
                    if (updatedMsg != null) {
                        // Update status in adapter
                        for (int i = 0; i < messages.size(); i++) {
                            if (messages.get(i).getTimestamp() == updatedMsg.getTimestamp()) {
                                messages.set(i, updatedMsg);
                                chatAdapter.notifyItemChanged(i);
                                break;
                            }
                        }
                    }
                }
                @Override public void onChildRemoved(DataSnapshot snapshot) {}
                @Override public void onChildMoved(DataSnapshot snapshot, String previousChildName) {}
                @Override public void onCancelled(DatabaseError error) {}
            });

            chatRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    super.onScrolled(recyclerView, dx, dy);

                    LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                    if (layoutManager != null) {
                        int lastVisible = layoutManager.findLastCompletelyVisibleItemPosition();
                        int totalItems = layoutManager.getItemCount();

                        // ✅ If user is at the bottom (viewing newest message)
                        if (lastVisible == totalItems - 1 && totalItems > 0) {
                            markAllMessagesAsSeen();
                        }
                    }
                }
            });


            // Back button
            ImageView backButton = findViewById(R.id.backhb);
            backButton.setOnClickListener(v -> {
                finish();
                overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
            });

            // Handle window insets
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        @Override
        protected void onResume() {
            super.onResume();
            markAllMessagesAsSeen();
        }

        /** Mark all admin messages as seen (safe and updated) */
        private void markAllMessagesAsSeen() {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser == null) return;

            String currentUserId = currentUser.getUid();

            chatRef.child("messages").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    for (DataSnapshot msgSnapshot : snapshot.getChildren()) {
                        ChatMessage msg = msgSnapshot.getValue(ChatMessage.class);

                        if (msg != null) {
                            String senderId = msg.getUserId();
                            String status = msg.getStatus();

                            // ✅ Only mark admin messages (not sent by current user) as seen
                            if (senderId != null &&
                                    !senderId.equals(currentUserId) &&
                                    status != null &&
                                    status.equals("sent")) {

                                msgSnapshot.getRef().child("status").setValue("seen");
                            }
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }




        /** Send text message */
        private void sendMessage(String text) {
            DatabaseReference msgRef = chatRef.child("messages").push();
            Map<String, Object> message = new HashMap<>();
            message.put("sender", fullName);
            message.put("text", text);
            message.put("timestamp", System.currentTimeMillis());
            message.put("userId", userId);
            message.put("userEmail", userEmail);
            message.put("userProfilePic", userProfilePic);
            message.put("status", "sent");

            msgRef.setValue(message);
        }

        /** Open file chooser to pick image */
        private void openFileChooser() {
            Intent intent = new Intent();
            intent.setType("image/*");
            intent.setAction(Intent.ACTION_GET_CONTENT);
            startActivityForResult(Intent.createChooser(intent, "Select Picture"), PICK_IMAGE_REQUEST);
        }

        /** Handle result from file chooser */
        @Override
        protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
            super.onActivityResult(requestCode, resultCode, data);
            if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri imageUri = data.getData();
                uploadImageToCloudinary(imageUri);
            }
        }

        /** Upload picked image to Cloudinary */
        private void uploadImageToCloudinary(Uri imageUri) {
            String uniqueId = UUID.randomUUID().toString();
            MediaManager.get().upload(imageUri)
                    .option("public_id", "chat_images/" + uniqueId)
                    .callback(new UploadCallback() {
                        @Override
                        public void onStart(String requestId) {
                            // Optional: show progress indicator
                        }

                        @Override
                        public void onProgress(String requestId, long bytes, long totalBytes) {
                            // You can update progress bar here
                        }

                        @Override
                        public void onSuccess(String requestId, Map resultData) {
                            String imageUrl = resultData.get("secure_url").toString();
                            sendImageMessage(imageUrl);
                        }

                        @Override
                        public void onError(String requestId, ErrorInfo error) {
                            // Handle error
                        }

                        @Override
                        public void onReschedule(String requestId, ErrorInfo error) {}
                    })
                    .dispatch();
        }

        /** Send image message */
        private void sendImageMessage(String imageUrl) {
            DatabaseReference msgRef = chatRef.child("messages").push();
            Map<String, Object> message = new HashMap<>();
            message.put("sender", fullName);
            message.put("imageUrl", imageUrl);
            message.put("timestamp", System.currentTimeMillis());
            message.put("userId", userId);
            message.put("userEmail", userEmail);
            message.put("userProfilePic", userProfilePic);
            message.put("status", "sent");

            msgRef.setValue(message);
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

    }

