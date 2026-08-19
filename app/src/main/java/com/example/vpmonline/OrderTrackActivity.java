package com.example.vpmonline;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import android.animation.ValueAnimator;
import android.animation.TypeEvaluator;

import com.bumptech.glide.Glide;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;

public class OrderTrackActivity extends AppCompatActivity implements OnMapReadyCallback {

    ImageView backbtns, deliverytruck;
    TextView estimatedDeliveryTime, countdownTimers;
    CountDownTimer countDownTimer;

    private GoogleMap mMap;
    private Marker deliveryBoyMarker;
    private String orderId;
    private Circle deliveryCircle;
    private LatLng customerLatLng;
    private Marker customerMarker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.ordertrack);

        orderId = getIntent().getStringExtra("orderId");

        if (orderId == null || orderId.isEmpty()) {
            Toast.makeText(this, "Missing order ID", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        DatabaseReference orderRef = FirebaseDatabase.getInstance(
                "https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/"
        ).getReference("orders").child(orderId);

        orderRef.get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                Double lat = snapshot.child("customerLat").getValue(Double.class);
                Double lng = snapshot.child("customerLng").getValue(Double.class);

                if (lat != null && lng != null) {
                    customerLatLng = new LatLng(lat, lng);

                    if (mMap != null) {
                        addCustomerMarker(customerLatLng);
                    }
                }
            }
        });


        orderId = getIntent().getStringExtra("orderId");

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        if (orderId != null) {
            fetchRemainingTime(orderId);
            listenDeliveryLocation(orderId);
        }


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        estimatedDeliveryTime = findViewById(R.id.estimatedDeliveryTime);
        countdownTimers = findViewById(R.id.countdownTimer);
        backbtns = findViewById(R.id.backbtnTrack);
        Button chatNowButton = findViewById(R.id.chat);

        estimatedDeliveryTime.setVisibility(android.view.View.GONE);


        String orderId = getIntent().getStringExtra("orderId");

        if (orderId != null) {
            fetchRemainingTime(orderId);
        } else {
            countdownTimers.setText("Waiting...");
        }

        backbtns.setOnClickListener(v -> finish());

        chatNowButton.setOnClickListener(v -> {
            Intent intent = new Intent(OrderTrackActivity.this, ChatnowActivity.class);
            startActivity(intent);
        });

    }

    private void fetchRemainingTime(String orderId) {
        DatabaseReference orderRef = FirebaseDatabase
                .getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("orders")
                .child(orderId);

        orderRef.addValueEventListener(new ValueEventListener() {
            CountDownTimer timer;

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    countdownTimers.setText("Order not found");
                    return;
                }

                Long deliveryDeadline = snapshot.child("deliveryDeadline").getValue(Long.class);

                if (deliveryDeadline == null) {
                    countdownTimers.setText("Waiting...");
                    return;
                }

                long remainingMs = deliveryDeadline - System.currentTimeMillis();

                if (remainingMs <= 0) {
                    countdownTimers.setText(R.string.delivered);
                    return;
                }

                if (timer != null) timer.cancel();

                timer = new CountDownTimer(remainingMs, 1000) {
                    @Override
                    public void onTick(long millisUntilFinished) {
                        long hours = (millisUntilFinished / (1000 * 60 * 60));
                        long minutes = (millisUntilFinished / (1000 * 60)) % 60;
                        long seconds = (millisUntilFinished / 1000) % 60;

                        String time = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
                        countdownTimers.setText(time);
                    }

                    @Override
                    public void onFinish() {
                        countdownTimers.setText(R.string.delivered);
                    }
                }.start();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                countdownTimers.setText("Error loading time");
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (countDownTimer != null) countDownTimer.cancel();
        super.onDestroy();
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        if (customerLatLng != null) {
            addCustomerMarker(customerLatLng);
        }
    }

    private void listenDeliveryLocation(String orderId) {
        DatabaseReference locationRef = FirebaseDatabase
                .getInstance("https://vpmonline-99ca1-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("deliveryLocations")
                .child(orderId);

        locationRef.addValueEventListener(new ValueEventListener() {
            LatLng lastPosition = null;
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Double lat = snapshot.child("lat").getValue(Double.class);
                Double lng = snapshot.child("lng").getValue(Double.class);

                if (lat != null && lng != null && mMap != null) {
                    LatLng newPosition = new LatLng(lat, lng);

                    if (deliveryCircle == null) {
                        deliveryCircle = mMap.addCircle(new CircleOptions()
                                .center(newPosition)
                                .radius(50)
                                .strokeColor(Color.BLUE)
                                .fillColor(Color.argb(128, 0, 0, 255)));
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(newPosition, 15f));
                    } else {
                        if (lastPosition != null) {
                            animateCircleMovement(deliveryCircle, lastPosition, newPosition);
                        } else {
                            deliveryCircle.setCenter(newPosition);
                        }
                    }

                    lastPosition = newPosition;
                    mMap.animateCamera(CameraUpdateFactory.newLatLng(newPosition));
                }
            }


            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(OrderTrackActivity.this, "Failed to get delivery location", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void animateCircleMovement(Circle circle, LatLng from, LatLng to) {
        ValueAnimator animator = ValueAnimator.ofFloat(0, 1);
        animator.setDuration(1000);
        animator.addUpdateListener(animation -> {
            float fraction = animation.getAnimatedFraction();
            double lat = (to.latitude - from.latitude) * fraction + from.latitude;
            double lng = (to.longitude - from.longitude) * fraction + from.longitude;
            circle.setCenter(new LatLng(lat, lng));
        });
        animator.start();
    }

    private void addCustomerMarker(LatLng latLng) {
        if (customerMarker == null) {
            customerMarker = mMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title("You (Customer)"));
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f));
        } else {
            customerMarker.setPosition(latLng);
        }
    }


}