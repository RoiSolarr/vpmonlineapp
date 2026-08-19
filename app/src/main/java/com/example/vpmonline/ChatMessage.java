package com.example.vpmonline;

public class ChatMessage {
    private String sender;
    private String text;
    private long timestamp;
    private String userId;
    private String userEmail;
    private String userProfilePic;
    private String imageUrl;
    private String status;

    // Required empty constructor for Firebase
    public ChatMessage() {
    }

    public ChatMessage(String sender, String text, long timestamp,  String userId, String userEmail, String userProfilePic, String imageUrl, String status) {
        this.sender = sender;
        this.text = text;
        this.timestamp = timestamp;
        this.userId = userId;
        this.userEmail = userEmail;
        this.userProfilePic = userProfilePic;
        this.imageUrl = imageUrl;
        this.status = status;
    }

    // Getters (used by Firebase and your adapter)
    public String getSender() {
        return sender;
    }

    public String getText() {
        return text;
    }

    public long getTimestamp() {
        return timestamp;
    }
    public String getUserId() { return userId; }
    public String getUserEmail() { return userEmail; }
    public String getUserProfilePic() { return userProfilePic; }
    public String getImageUrl() { return imageUrl; }
    public String getStatus() { return status; }



    public void setSender(String sender) {
        this.sender = sender;
    }

    public void setText(String text) {
        this.text = text;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
    public void setUserId(String userId) { this.userId = userId; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
    public void setUserProfilePic(String userProfilePic) { this.userProfilePic = userProfilePic; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setStatus(String status) { this.status = status; }
}


