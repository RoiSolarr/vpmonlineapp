package com.example.vpmonline;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    public interface OnItemCheckListener {
        void onItemCheckChanged();
    }

    private OnItemCheckListener checkListener;

    public void setOnItemCheckListener(OnItemCheckListener listener) {
        this.checkListener = listener;
    }

    private Context context;
    private List<CartItem> cartItemList;

    public CartAdapter(Context context, List<CartItem> cartItemList) {
        this.context = context;
        this.cartItemList = cartItemList != null ? cartItemList : new ArrayList<>();
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.cart_item, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        CartItem item = cartItemList.get(position);
        if (item == null) return;

        holder.productName.setText(item.getName() != null ? item.getName() : "");
        holder.productSize.setText("Size: " + (item.getSize() != null ? item.getSize() : ""));
        holder.productQuantity.setText("Qty: " + item.getQuantity());
        holder.unitPrice.setText("Unit: ₱" + String.format("%.2f", (float) item.getPrice()));
        holder.totalPrice.setText("Total: ₱" + String.format("%.2f", (float) item.getTotalPrice()));

        // ✅ Load product image from URL with Glide
        if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(item.getImageUrl())
                    .placeholder(R.drawable.placeholder) // fallback while loading
                    .error(R.drawable.placeholder)       // fallback if error
                    .into(holder.productImage);
        } else {
            holder.productImage.setImageResource(R.drawable.placeholder);
        }

        // ✅ Checkbox handling
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(item.isSelected());
        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setSelected(isChecked);
            if (checkListener != null) {
                checkListener.onItemCheckChanged();
            }
        });
    }

    @Override
    public int getItemCount() {
        return cartItemList != null ? cartItemList.size() : 0;
    }

    public List<CartItem> getSelectedItems() {
        List<CartItem> selectedItems = new ArrayList<>();
        for (CartItem item : cartItemList) {
            if (item.isSelected()) {
                selectedItems.add(item);
            }
        }
        return selectedItems;
    }

    public void updateData(List<CartItem> newCartItems) {
        this.cartItemList = newCartItems != null ? newCartItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    public static class CartViewHolder extends RecyclerView.ViewHolder {
        ImageView productImage;
        TextView productName, productSize, productQuantity, unitPrice, totalPrice;
        CheckBox checkBox;

        public CartViewHolder(@NonNull View itemView) {
            super(itemView);
            productImage = itemView.findViewById(R.id.cartItemImage);
            productName = itemView.findViewById(R.id.cartItemName);
            productSize = itemView.findViewById(R.id.cartItemSize);
            productQuantity = itemView.findViewById(R.id.cartItemQuantity);
            unitPrice = itemView.findViewById(R.id.cartItemUnitPrice);
            totalPrice = itemView.findViewById(R.id.cartItemTotalPrice);
            checkBox = itemView.findViewById(R.id.cartItemCheckBox);
        }
    }
}
