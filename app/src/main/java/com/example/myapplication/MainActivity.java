package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import com.example.myapplication.adapter.ProductAdapter;
import com.example.myapplication.data.AppDatabase;
import com.example.myapplication.data.CartItem;
import com.example.myapplication.data.Product;
import com.example.myapplication.data.ProductDao;
import com.example.myapplication.data.CartItemDao;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements ProductAdapter.OnAddToCartClickListener {

    private static final String TAG = "MainActivity";

    private AppDatabase db;
    private ProductDao productDao;
    private CartItemDao cartItemDao;
    private ProductAdapter adapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize database
        db = AppDatabase.getInstance(this);
        productDao = db.productDao();
        cartItemDao = db.cartItemDao();

        // Set up RecyclerView
        RecyclerView recyclerView = findViewById(R.id.recyclerViewProducts);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter(this);
        recyclerView.setAdapter(adapter);

        // Seed database with dummy data if empty, then load products
        executor.execute(() -> {
            if (productDao.getProductCount() == 0) {
                Log.d(TAG, "Database is empty. Inserting dummy products...");
                productDao.insertProduct(new Product(
                        "Wireless Headphones",
                        "Premium noise-cancelling Bluetooth headphones with 30h battery life.",
                        79.99, 15
                ));
                productDao.insertProduct(new Product(
                        "Smartphone Stand",
                        "Adjustable aluminum stand compatible with all phones and tablets.",
                        24.95, 30
                ));
                productDao.insertProduct(new Product(
                        "USB-C Hub",
                        "7-in-1 USB-C hub with HDMI, USB 3.0, SD card reader, and PD charging.",
                        49.99, 10
                ));
                Log.d(TAG, "Dummy products inserted successfully.");
            }

            // Load products and update the UI on the main thread
            List<Product> products = productDao.getAllProducts();
            runOnUiThread(() -> adapter.setProducts(products));
        });

        // FAB to open Cart
        FloatingActionButton fabCart = findViewById(R.id.fabCart);
        fabCart.setOnClickListener(v -> {
            Intent cartIntent = new Intent(MainActivity.this, CartActivity.class);
            startActivity(cartIntent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the product list when returning from ProductDetailActivity or CartActivity
        executor.execute(() -> {
            List<Product> products = productDao.getAllProducts();
            runOnUiThread(() -> adapter.setProducts(products));
        });
    }

    @Override
    public void onAddToCartClick(Product product) {
        executor.execute(() -> {
            // Insert a cart item
            CartItem cartItem = new CartItem(
                    product.getId(),
                    product.getName(),
                    product.getPrice(),
                    1
            );
            cartItemDao.insertCartItem(cartItem);
            Log.d(TAG, "Added to cart: " + product.getName());

            // Decrement stock
            product.setStock(product.getStock() - 1);
            productDao.updateProduct(product);

            // Refresh the product list on the UI thread
            List<Product> updatedProducts = productDao.getAllProducts();
            runOnUiThread(() -> {
                adapter.setProducts(updatedProducts);
                Toast.makeText(this,
                        product.getName() + " added to cart!",
                        Toast.LENGTH_SHORT).show();
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}