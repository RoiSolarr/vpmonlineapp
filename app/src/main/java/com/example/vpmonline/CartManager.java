package com.example.vpmonline;

import java.util.ArrayList;
import java.util.List;

public class CartManager {
    private static final List<CartItem> cartItems = new ArrayList<>();

    public static void addItem(CartItem item) {
        cartItems.add(item);
    }

    public static List<CartItem> getItems() {
        return cartItems;
    }

    public static void removeItem(CartItem item) {
        cartItems.remove(item);
    }

    public static void clearCart() {
        cartItems.clear();
    }
}