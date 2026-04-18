package com.example.myapplication;

import android.os.Bundle;
import android.util.Log;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.myapplication.data.AppDatabase;
import com.example.myapplication.data.CartItem;
import com.example.myapplication.data.CartItemDao;
import com.example.myapplication.data.ProductDao;
import com.google.android.material.button.MaterialButton;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ProductDetailActivity extends AppCompatActivity {

    private static final String TAG = "ProductDetailActivity";

    public static final String EXTRA_PRODUCT_ID = "extra_product_id";
    public static final String EXTRA_PRODUCT_NAME = "extra_product_name";
    public static final String EXTRA_PRODUCT_DESCRIPTION = "extra_product_description";
    public static final String EXTRA_PRODUCT_PRICE = "extra_product_price";
    public static final String EXTRA_PRODUCT_STOCK = "extra_product_stock";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private int productId;
    private String productName;
    private String productDescription;
    private double productPrice;
    private int productStock;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_detail);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.productDetailRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Retrieve product data from Intent extras
        productId = getIntent().getIntExtra(EXTRA_PRODUCT_ID, -1);
        productName = getIntent().getStringExtra(EXTRA_PRODUCT_NAME);
        productDescription = getIntent().getStringExtra(EXTRA_PRODUCT_DESCRIPTION);
        productPrice = getIntent().getDoubleExtra(EXTRA_PRODUCT_PRICE, 0.0);
        productStock = getIntent().getIntExtra(EXTRA_PRODUCT_STOCK, 0);

        // Bind data to views
        TextView tvName = findViewById(R.id.tvDetailProductName);
        TextView tvDescription = findViewById(R.id.tvDetailProductDescription);
        TextView tvPrice = findViewById(R.id.tvDetailProductPrice);
        TextView tvStock = findViewById(R.id.tvDetailProductStock);
        MaterialButton btnAddToCart = findViewById(R.id.btnDetailAddToCart);
        ImageButton btnBack = findViewById(R.id.btnBack);

        tvName.setText(productName);
        tvDescription.setText(productDescription);
        tvPrice.setText(String.format(Locale.US, "$%.2f", productPrice));
        tvStock.setText(String.format(Locale.US, "%d units", productStock));

        // Disable button if out of stock
        boolean inStock = productStock > 0;
        btnAddToCart.setEnabled(inStock);
        btnAddToCart.setText(inStock ? "🛒  Add to Cart" : "Out of Stock");

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Add to Cart button
        btnAddToCart.setOnClickListener(v -> {
            AppDatabase db = AppDatabase.getInstance(this);
            CartItemDao cartItemDao = db.cartItemDao();
            ProductDao productDao = db.productDao();

            executor.execute(() -> {
                // Insert cart item
                CartItem cartItem = new CartItem(productId, productName, productPrice, 1);
                cartItemDao.insertCartItem(cartItem);
                Log.d(TAG, "Added to cart: " + productName);

                // Decrement stock in the database
                com.example.myapplication.data.Product product = productDao.getProductById(productId);
                if (product != null && product.getStock() > 0) {
                    product.setStock(product.getStock() - 1);
                    productDao.updateProduct(product);
                }

                runOnUiThread(() -> {
                    productStock = Math.max(0, productStock - 1);
                    tvStock.setText(String.format(Locale.US, "%d units", productStock));

                    boolean stillInStock = productStock > 0;
                    btnAddToCart.setEnabled(stillInStock);
                    btnAddToCart.setText(stillInStock ? "🛒  Add to Cart" : "Out of Stock");

                    Toast.makeText(this,
                            productName + " added to cart!",
                            Toast.LENGTH_SHORT).show();
                });
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
