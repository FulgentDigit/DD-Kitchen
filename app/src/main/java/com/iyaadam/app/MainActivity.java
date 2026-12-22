package com.ddkitchen.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity
        implements DishAdapter.OnDishClickListener {

    private static final String MENU_API =
            "https://iyaadam.uhd.com.ng/api/menu.php";

    private RecyclerView dishesRecycler;
    private DishAdapter adapter;
    private final List<Dish> dishes = new ArrayList<>();

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeDishes();
        setupNavigation();
        setupActionButtons();
        loadFeaturedDishes();
    }

    private void initializeDishes() {
        dishesRecycler = findViewById(R.id.dishes_recycler);

        if (dishesRecycler == null) {
            Toast.makeText(
                    this,
                    "The menu could not be loaded. Please try again.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        dishesRecycler.setLayoutManager(
                new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        );

        dishesRecycler.setNestedScrollingEnabled(false);
        dishesRecycler.setHasFixedSize(false);

        adapter = new DishAdapter(this, dishes, this);
        dishesRecycler.setAdapter(adapter);
    }

    private void loadFeaturedDishes() {
        executor.execute(() -> {
            HttpURLConnection connection = null;

            try {
                connection = (HttpURLConnection)
                        new URL(MENU_API).openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                if (connection.getResponseCode()
                        != HttpURLConnection.HTTP_OK) {
                    showMenuError();
                    return;
                }

                StringBuilder response = new StringBuilder();

                try (BufferedReader reader =
                             new BufferedReader(
                                     new InputStreamReader(
                                             connection.getInputStream(),
                                             StandardCharsets.UTF_8
                                     )
                             )) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }

                JSONObject root =
                        new JSONObject(response.toString());

                if (!root.optBoolean("success", false)) {
                    showMenuError();
                    return;
                }

                JSONArray items = root.optJSONArray("items");

                if (items == null) {
                    showMenuError();
                    return;
                }

                List<Dish> featured = new ArrayList<>();

                for (int i = 0; i < items.length(); i++) {
                    JSONObject item = items.optJSONObject(i);

                    if (item == null) {
                        continue;
                    }

                    int price = (int) item.optDouble("price", 0);
                    boolean available =
                            item.optInt("available", 1) == 1;

                    String imageUrl =
                            item.optString("image_url", "");

                    if (!available || price <= 0
                            || imageUrl.trim().isEmpty()) {
                        continue;
                    }

                    featured.add(new Dish(
                            item.optString(
                                    "dish_id",
                                    item.optString("id", String.valueOf(i))
                            ),
                            item.optString("name", "Menu Item"),
                            price,
                            item.optString("description", ""),
                            imageUrl,
                            item.optDouble("rating", 4.8),
                            item.optInt("review_count", 0),
                            item.optInt("prep_time", 30),
                            true
                    ));

                    if (featured.size() == 8) {
                        break;
                    }
                }

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || adapter == null) {
                        return;
                    }

                    dishes.clear();
                    dishes.addAll(featured);
                    adapter.notifyDataSetChanged();

                    if (featured.isEmpty()) {
                        Toast.makeText(
                                MainActivity.this,
                                "No featured meals are available right now.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });

            } catch (Exception e) {
                android.util.Log.e(
                        "MainActivity",
                        "Unable to load homepage menu",
                        e
                );
                showMenuError();

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private void showMenuError() {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(
                        MainActivity.this,
                        "Unable to load meals. Please check your connection.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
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
        setClickListener(R.id.btn_order_bottom, v -> openMenu());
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
        startActivity(new Intent(this, MenuActivity.class));
    }

    private void openCart() {
        startActivity(new Intent(this, CartActivity.class));
    }

    @Override
    public void onDishClick(Dish dish) {
        addDishToCart(dish);
    }

    @Override
    public void onAddToCart(Dish dish) {
        addDishToCart(dish);
    }

    private void addDishToCart(Dish dish) {
        CartManager.getInstance().addToCart(dish);

        Toast.makeText(
                this,
                dish.name + " added to your basket",
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
