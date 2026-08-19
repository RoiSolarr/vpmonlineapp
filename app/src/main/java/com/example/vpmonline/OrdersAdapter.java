package com.example.vpmonline;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;
import java.util.Locale;

public class OrdersAdapter extends RecyclerView.Adapter<OrdersAdapter.OrderViewHolder> {

    private final List<Order> orderList;
    private final Context context;

    public OrdersAdapter(Context context, List<Order> orderList) {
        this.context = context;
        this.orderList = orderList;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.order_item, parent, false);
        return new OrderViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orderList.get(position);
        String status = order.getStatus() != null ? order.getStatus() : "Pending";

        holder.orderIdText.setText("Order ID: " + (order.getOrderId() != null ? order.getOrderId() : "N/A"));
        holder.orderStatusText.setText("Status: " + status);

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

        if ("Pickup".equalsIgnoreCase(order.getOrderType())) {
            holder.downPaymentText.setVisibility(View.VISIBLE);
            holder.remainingBalanceText.setVisibility(View.VISIBLE);

            double downPayment = order.getDownPayment();
            double remainingBalance = order.getRemainingBalance();
            holder.downPaymentText.setText(String.format(Locale.getDefault(),
                    "Down Payment: ₱%.2f", downPayment));
            holder.remainingBalanceText.setText(String.format(Locale.getDefault(),
                    "Remaining Balance: ₱%.2f", remainingBalance));

            holder.orderTotalText.setText(String.format(Locale.getDefault(),
                    "Total: ₱%.2f", total));

            holder.btnTrackOrder.setVisibility(View.GONE);

            if ("Pending".equalsIgnoreCase(status)) {

                holder.btnCancelOrder.setVisibility(View.VISIBLE);
                holder.btnCancelOrder.setText("Cancel Order");
                holder.btnCancelOrder.setOnClickListener(v -> cancelOrder(order.getOrderId(), holder));
            } else if ("Picked Up".equalsIgnoreCase(status)) {

                holder.btnCancelOrder.setVisibility(View.VISIBLE);
                holder.btnCancelOrder.setText("Order Received");
                holder.btnCancelOrder.setOnClickListener(v -> moveOrderToHistory(order, holder));
            } else {
                holder.btnCancelOrder.setVisibility(View.GONE);
            }
        }

        else if ("Delivery".equalsIgnoreCase(order.getOrderType())) {
            holder.downPaymentText.setVisibility(View.GONE);
            holder.remainingBalanceText.setVisibility(View.GONE);

            double shippingFee = order.getShippingFee();
            double grandTotal = total + shippingFee;
            holder.orderTotalText.setText(String.format(Locale.getDefault(),
                    "Total: ₱%.2f", grandTotal));


            holder.btnTrackOrder.setVisibility(View.VISIBLE);
            if ("Delivered".equalsIgnoreCase(status)) {
                holder.btnTrackOrder.setText("Order Received");
                holder.btnTrackOrder.setOnClickListener(v -> moveOrderToHistory(order, holder));
            } else {
                holder.btnTrackOrder.setText("Track");
                holder.btnTrackOrder.setOnClickListener(v -> {
                    Intent intent = new Intent(v.getContext(), OrderTrackActivity.class);
                    intent.putExtra("orderId", order.getOrderId());
                    intent.putExtra("estimatedTime", order.getEstimatedTime() != null ? order.getEstimatedTime() : "Not set");
                    v.getContext().startActivity(intent);
                });
            }


            if ("Pending".equalsIgnoreCase(status)) {
                holder.btnCancelOrder.setVisibility(View.VISIBLE);
                holder.btnCancelOrder.setText("Cancel Order");
                holder.btnCancelOrder.setOnClickListener(v -> cancelOrder(order.getOrderId(), holder));
            } else {
                holder.btnCancelOrder.setVisibility(View.GONE);
            }
        }

        Log.d("OrdersAdapter", "Order ID: " + order.getOrderId() + " total: " + total);
    }

    @Override
    public int getItemCount() {
        return orderList != null ? orderList.size() : 0;
    }

    private void cancelOrder(String orderId, OrderViewHolder holder) {
        DatabaseReference orderRef = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        ).getReference("orders").child(orderId);

        orderRef.removeValue()
                .addOnSuccessListener(aVoid -> Toast.makeText(context, "Order cancelled successfully", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(context, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void moveOrderToHistory(Order order, OrderViewHolder holder) {
        DatabaseReference dbRef = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        ).getReference();

        DatabaseReference orderRef = dbRef.child("orders").child(order.getOrderId());
        DatabaseReference historyRef = dbRef.child("orderHistory").child(order.getOrderId());

        orderRef.get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                Order orderData = snapshot.getValue(Order.class);
                if (orderData != null) {
                    orderData.setDeliveredAt(System.currentTimeMillis());
                    orderData.setStatus("Completed");

                    historyRef.setValue(orderData).addOnSuccessListener(aVoid ->
                            orderRef.removeValue().addOnSuccessListener(r -> {
                                Toast.makeText(context, "Order moved to history", Toast.LENGTH_SHORT).show();

                                int position = orderList.indexOf(order);
                                if (position != -1) {
                                    orderList.remove(position);
                                    notifyItemRemoved(position);
                                }
                            }).addOnFailureListener(e ->
                                    Toast.makeText(context, "Failed to remove from active orders: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                            )
                    ).addOnFailureListener(e ->
                            Toast.makeText(context, "Failed to move to history: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
                }
            } else {
                Toast.makeText(context, "Order not found", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e ->
                Toast.makeText(context, "Error reading order: " + e.getMessage(), Toast.LENGTH_SHORT).show()
        );
    }
    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView orderIdText, orderStatusText, orderTotalText;
        TextView downPaymentText, remainingBalanceText;
        RecyclerView orderItemsRecycler;
        Button btnTrackOrder, btnCancelOrder;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            orderIdText = itemView.findViewById(R.id.orderIdText);
            orderStatusText = itemView.findViewById(R.id.orderStatusText);
            orderTotalText = itemView.findViewById(R.id.orderTotalText);
            orderItemsRecycler = itemView.findViewById(R.id.orderItemsRecycler);
            btnTrackOrder = itemView.findViewById(R.id.btnTrackOrder);
            btnCancelOrder = itemView.findViewById(R.id.btnCancelOrder);
            downPaymentText = itemView.findViewById(R.id.DownPayment);
            remainingBalanceText = itemView.findViewById(R.id.RemainingBal);
        }
    }
}
