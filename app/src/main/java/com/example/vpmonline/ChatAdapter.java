package com.example.vpmonline;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    private List<ChatMessage> messageList;
    private String currentUserId; // logged-in user's UID

    public ChatAdapter(List<ChatMessage> messageList, String currentUserId) {
        this.messageList = messageList;
        this.currentUserId = currentUserId;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.chat_item, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage message = messageList.get(position);

        // Format timestamp
        String formattedTime = "";
        if (message.getTimestamp() > 0) {
            formattedTime = new SimpleDateFormat("hh:mm a", Locale.getDefault())
                    .format(new Date(message.getTimestamp()));
        }

        boolean isUser = message.getUserId() != null
                && !message.getUserId().isEmpty()
                && currentUserId != null
                && message.getUserId().equals(currentUserId);

        if (isUser) {
            // User message (right side)
            holder.userContainer.setVisibility(View.VISIBLE);
            holder.adminContainer.setVisibility(View.GONE);

            // Show text or image
            if (message.getImageUrl() != null && !message.getImageUrl().isEmpty()) {
                holder.userMessageText.setVisibility(View.GONE);
                holder.userImage.setVisibility(View.VISIBLE);
                Glide.with(holder.userImage.getContext())
                        .load(message.getImageUrl())
                        .into(holder.userImage);

                // Open image in full screen
                holder.userImage.setOnClickListener(v -> {
                    Intent intent = new Intent(v.getContext(), FullScreenImageActivity.class);
                    intent.putExtra("imageUrl", message.getImageUrl());
                    v.getContext().startActivity(intent);
                });

            } else {
                holder.userMessageText.setVisibility(View.VISIBLE);
                holder.userImage.setVisibility(View.GONE);
                holder.userMessageText.setText(message.getText() != null ? message.getText() : "");
            }

            holder.userTimeText.setText(formattedTime);

            // ✅ Sent/Seen status
            if ("seen".equals(message.getStatus())) {
                holder.userStatusText.setText("Seen");
            } else {
                holder.userStatusText.setText("Sent");
            }

        } else {
            // Admin/other message (left side)
            holder.adminContainer.setVisibility(View.VISIBLE);
            holder.userContainer.setVisibility(View.GONE);

            if (message.getImageUrl() != null && !message.getImageUrl().isEmpty()) {
                holder.adminMessageText.setVisibility(View.GONE);
                holder.adminImage.setVisibility(View.VISIBLE);
                Glide.with(holder.adminImage.getContext())
                        .load(message.getImageUrl())
                        .into(holder.adminImage);
            } else {
                holder.adminMessageText.setVisibility(View.VISIBLE);
                holder.adminImage.setVisibility(View.GONE);
                holder.adminMessageText.setText(message.getText() != null ? message.getText() : "");
            }

            holder.adminSenderText.setText(
                    message.getSender() != null && !message.getSender().isEmpty()
                            ? message.getSender()
                            : "Admin"
            );
            holder.adminTimeText.setText(formattedTime);
        }
    }

    @Override
    public int getItemCount() {
        return messageList != null ? messageList.size() : 0;
    }

    public static class ChatViewHolder extends RecyclerView.ViewHolder {
        LinearLayout userContainer, adminContainer;
        TextView userMessageText, userTimeText, userStatusText;
        TextView adminSenderText, adminMessageText, adminTimeText;
        ImageView userImage, adminImage;

        public ChatViewHolder(View itemView) {
            super(itemView);

            userContainer = itemView.findViewById(R.id.userMessageContainer);
            adminContainer = itemView.findViewById(R.id.adminMessageContainer);

            userMessageText = itemView.findViewById(R.id.userMessageText);
            userTimeText = itemView.findViewById(R.id.userTimeText);
            userStatusText = itemView.findViewById(R.id.userStatusText); // ✅ Fixed: inside ViewHolder
            userImage = itemView.findViewById(R.id.userMessageImage);

            adminSenderText = itemView.findViewById(R.id.adminSenderText);
            adminMessageText = itemView.findViewById(R.id.adminMessageText);
            adminTimeText = itemView.findViewById(R.id.adminTimeText);
            adminImage = itemView.findViewById(R.id.adminMessageImage);
        }
    }
}
