package com.ddkitchen.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MenuActivity extends AppCompatActivity {

    private static final String MENU_API =
            "https://iyaadam.uhd.com.ng/api/menu.php";

    private static final String WHATSAPP_NUMBER =
            "2347061889237";

    private static final String RESTAURANT_NAME =
            "Ifeoluwa's Place";

    private static final String RESTAURANT_ADDRESS =
            "54 Abeokuta Road, Folagbade Street, Ijebu Ode 120261, Ogun State, Nigeria";

    private RecyclerView menuRecycler;
    private TextView restaurantName;
    private TextView restaurantAddress;
    private TextView menuStatus;
    private TextView whatsappButton;

    private final List<Dish> allDishes = new ArrayList<>();
    private final List<Dish> displayedDishes = new ArrayList<>();

    private final Map<String, String> dishCategories = new HashMap<>();

    private MenuDishAdapter adapter;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        initializeViews();
        setupRecyclerView();
        setupButtons();
        updateBranding();

        loadMenuFromServer();
    }

    private void initializeViews() {
        menuRecycler = findViewById(R.id.menu_recycler);
        restaurantName = findViewById(R.id.restaurant_name);
        restaurantAddress = findViewById(R.id.restaurant_address);
        menuStatus = findViewById(R.id.menu_status);
        whatsappButton = findViewById(R.id.whatsapp_btn);
    }

    private void updateBranding() {

        if (restaurantName != null) {
            restaurantName.setText(RESTAURANT_NAME);
        }

        if (restaurantAddress != null) {
            restaurantAddress.setText(RESTAURANT_ADDRESS);
        }

        if (menuStatus != null) {
            menuStatus.setText("LOADING MENU...");
        }
    }

    private void setupRecyclerView() {

        if (menuRecycler == null) {
            Toast.makeText(
                    this,
                    "Menu display could not be initialized.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        // New single-column editorial menu layout.
        menuRecycler.setLayoutManager(
                new LinearLayoutManager(this)
        );

        menuRecycler.setNestedScrollingEnabled(false);
        menuRecycler.setHasFixedSize(false);

        adapter = new MenuDishAdapter(
                this,
                displayedDishes,
                new DishAdapter.OnDishClickListener() {

                    @Override
                    public void onDishClick(Dish dish) {

                        if (dish == null) return;

                        Toast.makeText(
                                MenuActivity.this,
                                dish.name,
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onAddToCart(Dish dish) {

                        if (dish == null) return;

                        CartManager.getInstance().addToCart(dish);

                        Toast.makeText(
                                MenuActivity.this,
                                dish.name + " added to basket",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );

        menuRecycler.setAdapter(adapter);
    }

    private void setupButtons() {

        View backBtn = findViewById(R.id.back_btn);

        if (backBtn != null) {
            backBtn.setOnClickListener(v -> finish());
        }

        setCategoryClick(R.id.category_all, "All");
        setCategoryClick(R.id.category_african, "African");
        setCategoryClick(R.id.category_continental, "Continental");
        setCategoryClick(R.id.category_grills, "Grills");
        setCategoryClick(R.id.category_rice, "Rice");
        setCategoryClick(R.id.category_soups, "Soups");

        View customOrder = findViewById(R.id.custom_order_btn);

        if (customOrder != null) {
            customOrder.setOnClickListener(v -> {
                startActivity(new Intent(
                        MenuActivity.this,
                        CustomOrderActivity.class
                ));
            });
        }

        if (whatsappButton != null) {
            whatsappButton.setOnClickListener(v ->
                    openWhatsApp(
                            "Hello Ifeoluwa's Place! I would like to make an order."
                    )
            );
        }

        View basketButton = findViewById(R.id.menu_basket_btn);

        if (basketButton != null) {
            basketButton.setOnClickListener(v -> openCart());
        }
    }

    private void setCategoryClick(int viewId, String category) {

        TextView categoryView = findViewById(viewId);

        if (categoryView != null) {
            categoryView.setOnClickListener(v ->
                    showCategory(category)
            );
        }
    }

    private void loadMenuFromServer() {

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
                        "Accept",
                        "application/json"
                );

                int responseCode = connection.getResponseCode();

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    showLoadError(
                            "Menu server returned error " + responseCode
                    );
                    return;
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
                    showLoadError(
                            "Unable to retrieve the restaurant menu."
                    );
                    return;
                }

                JSONArray items = root.optJSONArray("items");

                if (items == null) {
                    showLoadError(
                            "The menu response contains no items."
                    );
                    return;
                }

                List<Dish> serverDishes = new ArrayList<>();
                Map<String, String> categories = new HashMap<>();

                for (int i = 0; i < items.length(); i++) {

                    JSONObject item = items.optJSONObject(i);

                    if (item == null) continue;

                    String dishId = item.optString(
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

                    int reviewCount =
                            item.optInt("review_count", 0);

                    int prepTime =
                            item.optInt("prep_time", 30);

                    boolean available = isAvailable(item);

                    if (!available) continue;

                    String category =
                            item.optString("category", "").trim();

                    Dish dish = new Dish(
                            dishId,
                            name,
                            price,
                            description,
                            imageUrl,
                            rating,
                            reviewCount,
                            prepTime,
                            available
                    );

                    serverDishes.add(dish);
                    categories.put(dishId, category);
                }

                if (serverDishes.isEmpty()) {
                    showLoadError(
                            "There are currently no available dishes."
                    );
                    return;
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()
                            || adapter == null) {
                        return;
                    }

                    allDishes.clear();
                    allDishes.addAll(serverDishes);

                    dishCategories.clear();
                    dishCategories.putAll(categories);

                    displayedDishes.clear();
                    displayedDishes.addAll(serverDishes);

                    adapter.notifyDataSetChanged();

                    if (menuStatus != null) {
                        menuStatus.setText(
                                "MENU • " + serverDishes.size() + " DISHES"
                        );
                    }
                });

            } catch (Exception e) {

                showLoadError(
                        "Unable to load menu. Please check your internet connection."
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private boolean isAvailable(JSONObject item) {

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

    private void showLoadError(String message) {

        runOnUiThread(() -> {

            if (isFinishing() || isDestroyed()) return;

            allDishes.clear();
            displayedDishes.clear();
            dishCategories.clear();

            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }

            if (menuStatus != null) {
                menuStatus.setText("MENU UNAVAILABLE");
            }

            Toast.makeText(
                    MenuActivity.this,
                    message,
                    Toast.LENGTH_LONG
            ).show();
        });
    }

    private void showCategory(String category) {

        if (adapter == null) return;

        displayedDishes.clear();

        if (category == null ||
                category.equalsIgnoreCase("All")) {

            displayedDishes.addAll(allDishes);

        } else {

            for (Dish dish : allDishes) {

                String actualCategory =
                        dishCategories.get(dish.id);

                if (matchesCategory(
                        dish,
                        actualCategory,
                        category
                )) {
                    displayedDishes.add(dish);
                }
            }
        }

        adapter.notifyDataSetChanged();

        if (displayedDishes.isEmpty()) {
            Toast.makeText(
                    this,
                    "No dishes found in this category",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private boolean matchesCategory(
            Dish dish,
            String actualCategory,
            String selectedCategory
    ) {

        String category = actualCategory == null
                ? ""
                : actualCategory.toLowerCase(Locale.ROOT).trim();

        String selected =
                selectedCategory.toLowerCase(Locale.ROOT).trim();

        String name = dish.name == null
                ? ""
                : dish.name.toLowerCase(Locale.ROOT);

        if (category.equals(selected)) return true;

        switch (selected) {

            case "african":
                return category.contains("african")
                        || category.contains("local")
                        || category.contains("swallow")
                        || category.contains("nigerian")
                        || name.contains("amala")
                        || name.contains("ewedu")
                        || name.contains("fufu")
                        || name.contains("eba")
                        || name.contains("pounded yam")
                        || name.contains("suya");

            case "rice":
                return category.contains("rice")
                        || name.contains("rice");

            case "soups":
                return category.contains("soup")
                        || name.contains("soup")
                        || name.contains("ewedu");

            case "grills":
                return category.contains("grill")
                        || category.contains("protein")
                        || name.contains("grill")
                        || name.contains("suya")
                        || name.contains("roast")
                        || name.contains("barbecue")
                        || name.contains("bbq")
                        || name.contains("chicken");

            case "continental":
                return category.contains("continental");

            default:
                return false;
        }
    }

    private void openCart() {

        try {

            startActivity(new Intent(
                    MenuActivity.this,
                    CartActivity.class
            ));

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to open basket.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void openWhatsApp(String message) {

        String url = "https://wa.me/"
                + WHATSAPP_NUMBER
                + "?text="
                + Uri.encode(message);

        try {

            startActivity(new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
            ));

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to open WhatsApp. Please try again.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
