package com.ddkitchen.app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "IfeoluwaDebug";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            setContentView(R.layout.activity_main);

            Log.d(TAG, "Homepage layout loaded successfully");

            setupNavigation();
            setupActionButtons();

            // TEMPORARILY DISABLED FOR CRASH DIAGNOSIS:
            // initializeDishes();
            // loadFeaturedDishes();

            Log.d(TAG, "Homepage initialization completed");

        } catch (Exception e) {
            Log.e(TAG, "Homepage initialization failed", e);

            Toast.makeText(
                    this,
                    "Homepage error: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            throw e;
        }
    }

    private void setupNavigation() {

        setClickListener(R.id.ic_home, v ->
                Toast.makeText(
                        MainActivity.this,
                        "Welcome to Ifeoluwa's Place!",
                        Toast.LENGTH_SHORT
                ).show()
        );

        setClickListener(R.id.ic_search, v -> openMenu());

        setClickListener(R.id.ic_cart_nav, v -> openCart());

        setClickListener(R.id.ic_orders, v ->
                startActivity(new Intent(
                        MainActivity.this,
                        MusicPlayerActivity.class
                ))
        );

        setClickListener(R.id.ic_person, v ->
                startActivity(new Intent(
                        MainActivity.this,
                        ProfileActivity.class
                ))
        );
    }

    private void setupActionButtons() {

        setClickListener(R.id.btn_order_now, v -> openMenu());

        setClickListener(R.id.btn_view_all, v -> openMenu());

        setClickListener(R.id.menu_callout, v -> openMenu());

        setClickListener(R.id.ic_cart_header, v -> openCart());
    }

    private void setClickListener(
            int viewId,
            View.OnClickListener listener
    ) {
        View view = findViewById(viewId);

        if (view != null) {
            view.setOnClickListener(listener);
        }
    }

    private void openMenu() {
        startActivity(new Intent(
                MainActivity.this,
                MenuActivity.class
        ));
    }

    private void openCart() {
        startActivity(new Intent(
                MainActivity.this,
                CartActivity.class
        ));
    }
}
