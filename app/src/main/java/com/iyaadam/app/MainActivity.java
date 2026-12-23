package com.ddkitchen.app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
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

    private static final int FEATURED_LIMIT = 6;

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
            showMessage("Featured dishes section is unavailable.");
            return;
        }

        dishesRecycler.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        dishesRecycler.setNestedScrollingEnabled(false);
        dishesRecycler.setHasFixedSize(false);

        adapter = new DishAdapter(this, dishes, this);
        dishesRecycler.setAdapter(adapter);
    }

    private void loadFeaturedDishes() {

        if (adapter == null) return;

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(MENU_API);

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(20000);
                connection.setRequestProperty(
                        "Accept", "application/json"
                );

                int responseCode = connection.getResponseCode();

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw new Exception(
                            "Menu server returned HTTP " + responseCode
                    );
                }

                StringBuilder response = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getInputStream(),
                                StandardCharsets.UTF_8
                        ))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }

                JSONObject root =
                        new JSONObject(response.toString());

                if (!root.optBoolean("success", false)) {
                    throw new Exception(
                            root.optString(
                                    "message",
                                    "The menu server did not return success."
                            )
                    );
                }

                JSONArray items = root.optJSONArray("items");

                if (items == null) {
                    throw new Exception(
                            "The menu response has no items array."
                    );
                }

                if (items.length() == 0) {
                    throw new Exception(
                            "There are currently no dishes on the menu."
                    );
                }

                List<Dish> featured = new ArrayList<>();

                // Homepage displays only the first six server dishes.
                int limit = Math.min(items.length(), FEATURED_LIMIT);

                for (int i = 0; i < limit; i++) {

                    JSONObject item = items.optJSONObject(i);

                    if (item == null) continue;

                    String id = item.optString(
                            "dish_id",
                            item.optString("id", String.valueOf(i))
                    );

                    String name = item.optString("name", "Dish");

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

                    boolean available = getAvailability(item);

                    featured.add(new Dish(
                            id,
                            name,
                            price,
                            description,
                            imageUrl,
                            rating,
                            reviews,
                            prepTime,
                            available
                    ));
                }

                if (featured.isEmpty()) {
                    throw new Exception(
                            "No valid featured dishes were received."
                    );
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

                Log.e("IfeoluwaMenu",
                        "Featured menu loading failed", e);

                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        showMessage(
                                "Unable to load featured dishes: "
                                        + e.getMessage()
                        );
                    }
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private boolean getAvailability(JSONObject item) {

        Object value = item.opt("available");

        if (value instanceof Boolean) {
            return (Boolean) value;
        }

        if (value instanceof Number) {
            return ((Number) value).intValue() == 1;
        }

        if (value instanceof String) {
            String text = ((String) value).trim();

            return text.equals("1")
                    || text.equalsIgnoreCase("true")
                    || text.equalsIgnoreCase("yes");
        }

        return true;
    }

    private void setupNavigation() {

        setClickListener(R.id.ic_home, v -> {
            // Already on homepage.
        });

        setClickListener(R.id.ic_search, v -> openMenu());

        setClickListener(R.id.ic_cart_nav, v -> openCart());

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
                Toast.LENGTH_LONG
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

        if (dish == null) return;

        CartManager.getInstance().addToCart(dish);

        showMessage(dish.name + " added to basket");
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
