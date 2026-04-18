package com.example.myapplication;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.adapter.CartAdapter;
import com.example.myapplication.data.AppDatabase;
import com.example.myapplication.data.CartItem;
import com.example.myapplication.data.CartItemDao;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CartActivity extends AppCompatActivity {

    private CartAdapter cartAdapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cart);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.cartRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Back button
        ImageButton btnBack = findViewById(R.id.btnCartBack);
        btnBack.setOnClickListener(v -> finish());

        // Set up RecyclerView
        RecyclerView recyclerView = findViewById(R.id.recyclerViewCart);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        cartAdapter = new CartAdapter();
        recyclerView.setAdapter(cartAdapter);

        TextView tvTotalPrice = findViewById(R.id.tvTotalPrice);
        TextView tvEmptyCart = findViewById(R.id.tvEmptyCart);

        // Load cart items from database on a background thread
        AppDatabase db = AppDatabase.getInstance(this);
        CartItemDao cartItemDao = db.cartItemDao();

        executor.execute(() -> {
            List<CartItem> cartItems = cartItemDao.getAllCartItems();

            // Calculate total price
            double total = 0;
            for (CartItem item : cartItems) {
                total += item.getPrice() * item.getQuantity();
            }

            final double finalTotal = total;
            final boolean isEmpty = cartItems.isEmpty();

            runOnUiThread(() -> {
                cartAdapter.setCartItems(cartItems);
                tvTotalPrice.setText(String.format(Locale.US, "$%.2f", finalTotal));

                if (isEmpty) {
                    tvEmptyCart.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    tvEmptyCart.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
