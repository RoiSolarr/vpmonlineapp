package com.example.vpmonline;

import java.util.List;
public class CheckoutData {
    private static List<CartItem> selectedItems;

    public static void setSelectedItems(List<CartItem> items) {
        selectedItems = items;
    }

    public static List<CartItem> getSelectedItems() {
        return selectedItems;
    }
}
