package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class NewProductAdapter extends RecyclerView.Adapter<NewProductAdapter.ProductViewHolder> {

    private Context context;
    private List<Product> productList;

    public NewProductAdapter(Context context, List<Product> productList) {
        this.context = context;
        this.productList = productList;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.new_product_item, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);

        holder.productName.setText(product.getName());
        holder.productSize.setText("Size: " + product.getSize());
        holder.productPrice.setText("₱" + product.getPrice()); // no need for %.2f if price is int

        Glide.with(context)
                .load(product.getImageUrl())
                .placeholder(R.drawable.ic_placeholder)
                .into(holder.productImage);

        // ✅ Make the whole item clickable
        View.OnClickListener openDetailListener = v -> {
            Intent intent = new Intent(context, NewProductDetailActivity.class);
            intent.putExtra("productKey", product.getProductId());
            intent.putExtra("productName", product.getName());
            intent.putExtra("productImage", product.getImageUrl());
            intent.putExtra("productPrice", product.getPrice());
            intent.putExtra("productCategory", product.getCategory());
            intent.putExtra("productSize", product.getSize());
            context.startActivity(intent);
        };

        // Apply click listener to all clickable parts
        holder.itemView.setOnClickListener(openDetailListener);
        holder.productImage.setOnClickListener(openDetailListener);
        holder.productName.setOnClickListener(openDetailListener);
        holder.productSize.setOnClickListener(openDetailListener);
        holder.productPrice.setOnClickListener(openDetailListener);
    }

    @Override
    public int getItemCount() {
        return productList != null ? productList.size() : 0;
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView productImage;
        TextView productName, productSize, productPrice;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            productImage = itemView.findViewById(R.id.productImage);
            productName = itemView.findViewById(R.id.productName);
            productSize = itemView.findViewById(R.id.productSize);
            productPrice = itemView.findViewById(R.id.productPrice);
        }
    }
}
