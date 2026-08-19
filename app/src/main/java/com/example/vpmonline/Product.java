package com.example.vpmonline;

public class Product {
    private String productId;   // Unique ID for each product+size
    private String name;
    private String category;
    private String description;
    private String size;
    private int quantity;       // stock
    private int price;
    private String imageUrl;
    private long createdAt;
    private String productKey;
    private boolean newProduct;

    // Empty constructor required for Firebase
    public Product() {
        this.productId = "";    // default empty
        this.name = "Unknown";
        this.category = "Uncategorized";
        this.description = "";
        this.size = "-";
        this.quantity = 0;
        this.price = 0;
        this.imageUrl = "";
        this.createdAt = System.currentTimeMillis();
        this.productKey = "";
        this.newProduct = true;
    }

    // Full constructor
    public Product(String productId, String name,  String category, String description, String size, int quantity, int price, String imageUrl, long createdAt, String productKey, boolean newProduct) {
        this.productId = productId != null ? productId : "";
        this.name = name != null ? name : "Unknown";
        this.category = category != null ? category : "Uncategorized";
        this.description = description != null ? description : "";
        this.size = size != null ? size : "-";
        this.quantity = quantity;
        this.price = price;
        this.imageUrl = imageUrl != null ? imageUrl : "";
        this.createdAt = createdAt;
        this.productKey = productKey != null ? productKey : "";

        this.newProduct = createdAt > 0;
    }

    // Getters
    public String getProductId() { return productId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getSize() { return size; }
    public int getQuantity() { return quantity; }
    public int getPrice() { return price; }
    public String getImageUrl() { return imageUrl; }
    public long getCreatedAt() { return createdAt; }
    public String getProductKey() { return productKey; }
    public boolean isNewProduct() { return newProduct; }

    // Setters
    public void setProductId(String productId) { this.productId = productId != null ? productId : ""; }
    public void setName(String name) { this.name = name != null ? name : "Unknown"; }
    public void setCategory(String category) { this.category = category != null ? category : "Uncategorized"; }
    public void setDescription(String description) { this.description = description != null ? description : ""; }
    public void setSize(String size) { this.size = size != null ? size : "-"; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public void setPrice(int price) { this.price = price; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl != null ? imageUrl : ""; }
    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
        this.newProduct = createdAt > 0; }
    public void setProductKey(String productKey) { this.productKey = productKey != null ? productKey : ""; }
    public void setNewProduct(boolean newProduct) { this.newProduct = newProduct; }
}
