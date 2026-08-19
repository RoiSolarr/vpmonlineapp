package com.example.vpmonline;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class OrderHistoryAdapter extends RecyclerView.Adapter<OrderHistoryAdapter.HistoryViewHolder> {

    private final List<Order> historyList;
    private final Context context;

    public OrderHistoryAdapter(Context context, List<Order> historyList) {
        this.context = context;
        this.historyList = historyList;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.order_history_item, parent, false);
        return new HistoryViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        Order order = historyList.get(position);

        holder.orderIdText.setText("Order ID: " + (order.getOrderId() != null ? order.getOrderId() : "N/A"));
        holder.orderStatusText.setText("Status: " + (order.getStatus() != null ? order.getStatus() : "Completed"));

        double total = 0;
        if (order.getProducts() != null && !order.getProducts().isEmpty()) {
            for (CartItem item : order.getProducts()) {
                total += item.getTotalPrice();
            }

            OrderAdapters innerAdapter = new OrderAdapters(context, order.getProducts());
            holder.orderItemsRecycler.setLayoutManager(new LinearLayoutManager(context));
            holder.orderItemsRecycler.setAdapter(innerAdapter);
            holder.orderItemsRecycler.setNestedScrollingEnabled(false);
        } else {
            holder.orderItemsRecycler.setAdapter(null);
        }

        double shippingFee = order.getShippingFee();
        double grandTotal = total + shippingFee;

        holder.orderTotalText.setText(String.format(Locale.getDefault(),
                "Total: ₱%.2f" , grandTotal));

    }

    @Override
    public int getItemCount() {
        return historyList != null ? historyList.size() : 0;
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView orderIdText, orderStatusText, orderTotalText;
        RecyclerView orderItemsRecycler;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            orderIdText = itemView.findViewById(R.id.orderIdText);
            orderStatusText = itemView.findViewById(R.id.orderStatusText);
            orderTotalText = itemView.findViewById(R.id.orderTotalText);
            orderItemsRecycler = itemView.findViewById(R.id.orderItemsRecycler);
        }
    }
}
