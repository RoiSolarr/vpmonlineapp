package com.example.vpmonline;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Locale;

public class OrderAdapters extends RecyclerView.Adapter<OrderAdapters.ProductViewHolder> {

    private final List<CartItem> productList;
    private final Context context;

    public OrderAdapters(Context context, List<CartItem> productList) {
        this.context = context;
        this.productList = productList;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Use your product item layout (cart_item). Change this if your layout name differs.
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);
        return new ProductViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        CartItem item = productList.get(position);

        holder.textProductName.setText(item.getName() != null ? item.getName() : "Unnamed Product");
        holder.textProductSize.setText("Size: " + (item.getSize() != null ? item.getSize() : "N/A"));
        holder.textProductQuantity.setText("Qty: " + item.getQuantity());
        holder.textProductPrice.setText(String.format(Locale.getDefault(), "₱%.2f", (double) item.getTotalPrice()));

        String imageUrl = item.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_placeholder)
                    .into(holder.imageProduct);
        } else {
            holder.imageProduct.setImageResource(R.drawable.ic_placeholder);
        }
    }

    @Override
    public int getItemCount() {
        return productList != null ? productList.size() : 0;
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView imageProduct;
        TextView textProductName, textProductSize, textProductQuantity, textProductPrice;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            imageProduct = itemView.findViewById(R.id.cartItemImage);
            textProductName = itemView.findViewById(R.id.cartItemName);
            textProductSize = itemView.findViewById(R.id.cartItemSize);
            textProductQuantity = itemView.findViewById(R.id.cartItemQuantity);
            textProductPrice = itemView.findViewById(R.id.cartItemUnitPrice);
        }
    }
}
