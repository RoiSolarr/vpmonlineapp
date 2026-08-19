public class ProductItem {
    private String productName;
    private String size;
    private int unitPrice;
    private int quantity;
    private int totalPrice;
    private int imageResId;

    public ProductItem() {}

    public ProductItem(String productName, String size, int unitPrice, int quantity, int totalPrice, int imageResId) {
        this.productName = productName;
        this.size = size;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.imageResId = imageResId;
    }

}
