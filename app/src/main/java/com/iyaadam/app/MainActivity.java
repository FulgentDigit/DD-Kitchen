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
                    "Featured dishes section is unavailable.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        dishesRecycler.setLayoutManager(
                new LinearLayoutManager(
                        this,
                        RecyclerView.HORIZONTAL,
                        false
                )
        );

        dishesRecycler.setNestedScrollingEnabled(false);
        dishesRecycler.setHasFixedSize(false);

        adapter = new DishAdapter(
                this,
                dishes,
                this
        );

        dishesRecycler.setAdapter(adapter);
    }

    private void loadFeaturedDishes() {

        if (adapter == null) {
            return;
        }

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(MENU_API);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                int responseCode = connection.getResponseCode();

                if (responseCode != HttpURLConnection.HTTP_OK) {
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
                    return;
                }

                JSONArray items = root.optJSONArray("items");

                if (items == null || items.length() == 0) {
                    return;
                }

                List<Dish> featured = new ArrayList<>();

                for (int i = 0; i < items.length(); i++) {

                    JSONObject item = items.optJSONObject(i);

                    if (item == null) {
                        continue;
                    }

                    String id = item.optString(
                            "dish_id",
                            item.optString(
                                    "id",
                                    String.valueOf(i)
                            )
                    );

                    String name =
                            item.optString("name", "Dish");

                    String description =
                            item.optString("description", "");

                    int price = (int) item.optDouble("price", 0);

                    String imageUrl =
                            item.optString("image_url", "");

                    double rating =
                            item.optDouble("rating", 4.8);

                    int reviews =
                            item.optInt("review_count", 0);

                    int prepTime =
                            item.optInt("prep_time", 30);

                    boolean available =
                            item.optInt("available", 1) == 1;

                    if (!available || price <= 0 ||
                            imageUrl.trim().isEmpty()) {
                        continue;
                    }

                    featured.add(new Dish(
                            id,
                            name,
                            price,
                            description,
                            imageUrl,
                            rating,
                            reviews,
                            prepTime,
                            true
                    ));

                    // Keep the homepage section focused.
                    if (featured.size() >= 10) {
                        break;
                    }
                }

                if (featured.isEmpty()) {
                    return;
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()
                            || adapter == null) {
                        return;
                    }

                    dishes.clear();
                    dishes.addAll(featured);

                    adapter.notifyDataSetChanged();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(
                                MainActivity.this,
                                "Featured dishes could not be loaded. Please check your connection.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private void setupNavigation() {

        setClickListener(R.id.ic_home, v -> {
            // Already on homepage.
        });

        setClickListener(R.id.ic_search, v ->
                openMenu()
        );

        setClickListener(R.id.ic_cart_nav, v ->
                openCart()
        );

        setClickListener(R.id.ic_orders, v -> {
            try {
                startActivity(new Intent(
                        MainActivity.this,
                        MusicPlayerActivity.class
                ));
            } catch (Exception e) {
                showMessage("Unable to open this section.");
            }
        });

        setClickListener(R.id.ic_person, v -> {
            try {
                startActivity(new Intent(
                        MainActivity.this,
                        ProfileActivity.class
                ));
            } catch (Exception e) {
                showMessage("Unable to open profile.");
            }
        });
    }

    private void setupActionButtons() {

        setClickListener(R.id.btn_order_now, v ->
                openMenu()
        );

        setClickListener(R.id.btn_view_all, v ->
                openMenu()
        );

        setClickListener(R.id.menu_callout, v ->
                openMenu()
        );

        setClickListener(R.id.ic_cart_header, v ->
                openCart()
        );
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

        try {
            startActivity(new Intent(
                    MainActivity.this,
                    MenuActivity.class
            ));
        } catch (Exception e) {
            showMessage("Unable to open menu.");
        }
    }

    private void openCart() {

        try {
            startActivity(new Intent(
                    MainActivity.this,
                    CartActivity.class
            ));
        } catch (Exception e) {
            showMessage("Unable to open basket.");
        }
    }

    private void showMessage(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    public void onDishClick(Dish dish) {
        if (dish != null) {
            Toast.makeText(
                    this,
                    dish.name,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    public void onAddToCart(Dish dish) {

        if (dish == null) {
            return;
        }

        CartManager.getInstance().addToCart(dish);

        Toast.makeText(
                this,
                dish.name + " added to basket",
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
