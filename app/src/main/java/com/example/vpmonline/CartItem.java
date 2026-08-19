package com.example.vpmonline;

public class CartItem {
    private String productId;
    private String name;
    private String size;
    private int price;
    private int quantity;
    private String imageUrl;
    private boolean isSelected;

    public CartItem() {} // Required for Firebase

    public CartItem(String productId, String name, String size, int price, int quantity, String imageUrl) {
        this.productId = productId != null ? productId : "";
        this.name = name != null ? name : "";
        this.size = size != null ? size : "";
        this.price = price;
        this.quantity = quantity;
        this.imageUrl = imageUrl != null ? imageUrl : "";
        this.isSelected = false;
    }

    // Getters
    public String getProductId() { return productId; }
    public String getName() { return name; }
    public String getSize() { return size; }
    public int getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public String getImageUrl() { return imageUrl; }
    public boolean isSelected() { return isSelected; }

    // Setters
    public void setProductId(String productId) { this.productId = productId != null ? productId : ""; }
    public void setName(String name) { this.name = name != null ? name : ""; }
    public void setSize(String size) { this.size = size; }
    public void setPrice(int price) { this.price = price; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl != null ? imageUrl : ""; }
    public void setSelected(boolean selected) { isSelected = selected; }

    public int getTotalPrice() { return price * quantity; }
}
