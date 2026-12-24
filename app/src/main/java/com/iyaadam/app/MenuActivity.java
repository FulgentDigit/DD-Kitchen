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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MenuActivity extends AppCompatActivity {

    private static final String WHATSAPP_NUMBER = "2347061889237";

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        initializeViews();
        setupRecyclerView();
        setupButtons();
        updateBranding();

        loadLocalMenu();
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
            menuStatus.setText("OUR MENU");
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

                        if (dish.price <= 0) {
                            openWhatsApp(
                                    "Hello Ifeoluwa's Place! I would like to order "
                                            + dish.name
                                            + ". Please confirm the current price."
                            );
                            return;
                        }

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
            customOrder.setOnClickListener(v ->
                    startActivity(new Intent(
                            MenuActivity.this,
                            CustomOrderActivity.class
                    ))
            );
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

    /*
     * LOCAL MENU
     * Images are loaded directly from app/src/main/res/drawable.
     * No internet connection or menu API is required.
     */

    private void loadLocalMenu() {

        allDishes.clear();
        displayedDishes.clear();
        dishCategories.clear();

        // African meals and swallow
        addLocalDish(
                "local_1",
                "Amala with Ewedu and Goat Meat",
                "Amala served with ewedu and goat meat.",
                "amala_with_ewedu_and_goat_meat",
                "African"
        );

        addLocalDish(
                "local_2",
                "Amala with Ewedu",
                "A traditional Nigerian swallow meal.",
                "amarla_with_ewedu",
                "African"
        );

        addLocalDish(
                "local_3",
                "Fufu with Egusi Soup",
                "Fufu served with rich egusi soup.",
                "fufu_egusi_soup",
                "African"
        );

        addLocalDish(
                "local_4",
                "Fufu with Egusi Soup Special",
                "A serving of fufu with egusi soup.",
                "fufu_with_egusi_soup",
                "African"
        );

        addLocalDish(
                "local_5",
                "Fufu with Egusi and Dried Fish",
                "Fufu served with egusi soup and dried fish.",
                "fufu_with_egusi_soup_and_dried_fish",
                "African"
        );

        addLocalDish(
                "local_6",
                "Pounded Yam with Egusi",
                "Pounded yam served with egusi soup.",
                "pounded_yam_with_egusi_soup",
                "African"
        );

        addLocalDish(
                "local_7",
                "Pounded Yam with Egusi and Chicken",
                "Pounded yam served with egusi and chicken.",
                "pounded_yam_with_egusi_soup_and_chicken",
                "African"
        );

        addLocalDish(
                "local_8",
                "Pounded Yam with Egusi and Dried Fish",
                "Pounded yam served with egusi and dried fish.",
                "pounded_yam_with_egusi_soup_and_dried_fish",
                "African"
        );

        addLocalDish(
                "local_9",
                "Pounded Yam with Egusi and Goat Meat",
                "Pounded yam served with egusi and goat meat.",
                "pounded_yam_with_egusi_soup_and_goat_meat",
                "African"
        );

        addLocalDish(
                "local_10",
                "Pounded Yam with Dried Fish",
                "Pounded yam served with dried fish.",
                "pounded_yam_with_dried_fish",
                "African"
        );

        addLocalDish(
                "local_11",
                "Pounded Yam with Chicken",
                "Pounded yam served with chicken.",
                "pounded_yam_chicken",
                "African"
        );

        // Soups
        addLocalDish(
                "local_12",
                "Egusi Soup",
                "Traditional Nigerian egusi soup.",
                "egusi_soup",
                "Soups"
        );

        addLocalDish(
                "local_13",
                "Egusi Soup with Assorted Meat and Fish",
                "Egusi soup prepared with assorted meat and fish.",
                "egusi_soup_with_assorted_meat_and_fish",
                "Soups"
        );

        addLocalDish(
                "local_14",
                "Ewedu Soup",
                "Fresh traditional ewedu soup.",
                "ewedu",
                "Soups"
        );

        addLocalDish(
                "local_15",
                "Assorted Meat Pepper Soup",
                "Pepper soup prepared with assorted meat.",
                "assorted_meat_pepper_soup",
                "Soups"
        );

        addLocalDish(
                "local_16",
                "Goat Meat Pepper Soup",
                "Spicy goat meat pepper soup.",
                "goat_meat_peppersoup",
                "Soups"
        );

        addLocalDish(
                "local_17",
                "Egusi Soup Special",
                "A special serving of egusi soup.",
                "egusi_soul",
                "Soups"
        );

        // Rice
        addLocalDish(
                "local_18",
                "Rice and Egg",
                "Rice served with egg.",
                "rice_and_egg",
                "Rice"
        );

        addLocalDish(
                "local_19",
                "Vegetable Rice with Boiled Eggs",
                "Vegetable rice served with boiled eggs.",
                "vegetable_rice_with_boiled_eggs",
                "Rice"
        );

        addLocalDish(
                "local_20",
                "Vegetable Rice with Egg",
                "Vegetable rice served with egg.",
                "vegetable_rice_with_egg",
                "Rice"
        );

        // Other existing food images.
        // These are intentionally given neutral names because
        // their exact dish identities have not been confirmed.

        addLocalDish(
                "special_1",
                "Chef's Special 1",
                "Ask us about today's selection.",
                "images",
                "Other"
        );

        addLocalDish(
                "special_2",
                "Chef's Special 2",
                "Ask us about today's selection.",
                "images6",
                "Other"
        );

        addLocalDish(
                "special_3",
                "Chef's Special 3",
                "Ask us about today's selection.",
                "images7",
                "Other"
        );

        addLocalDish(
                "special_4",
                "Chef's Special 4",
                "Ask us about today's selection.",
                "images8",
                "Other"
        );

        addLocalDish(
                "special_5",
                "Chef's Special 5",
                "Ask us about today's selection.",
                "images9",
                "Other"
        );

        addLocalDish(
                "special_6",
                "Chef's Special 6",
                "Ask us about today's selection.",
                "images10",
                "Other"
        );

        addLocalDish(
                "special_7",
                "Chef's Special 7",
                "Ask us about today's selection.",
                "images11",
                "Other"
        );

        addLocalDish(
                "special_8",
                "Chef's Special 8",
                "Ask us about today's selection.",
                "images13",
                "Other"
        );

        addLocalDish(
                "special_9",
                "Chef's Special 9",
                "Ask us about today's selection.",
                "images15",
                "Other"
        );

        addLocalDish(
                "special_10",
                "Chef's Special 10",
                "Ask us about today's selection.",
                "images23",
                "Other"
        );

        addLocalDish(
                "special_11",
                "Chef's Special 11",
                "Ask us about today's selection.",
                "images33",
                "Other"
        );

        addLocalDish(
                "special_12",
                "Chef's Special 12",
                "Ask us about today's selection.",
                "images189",
                "Other"
        );

        addLocalDish(
                "special_13",
                "Chef's Special 13",
                "Ask us about today's selection.",
                "images213",
                "Other"
        );

        addLocalDish(
                "special_14",
                "Chef's Special 14",
                "Ask us about today's selection.",
                "images231",
                "Other"
        );

        addLocalDish(
                "special_15",
                "Chef's Special 15",
                "Ask us about today's selection.",
                "images234",
                "Other"
        );

        addLocalDish(
                "special_16",
                "Chef's Special 16",
                "Ask us about today's selection.",
                "images235",
                "Other"
        );

        addLocalDish(
                "special_17",
                "Chef's Special 17",
                "Ask us about today's selection.",
                "images289",
                "Other"
        );

        addLocalDish(
                "special_18",
                "Chef's Special 18",
                "Ask us about today's selection.",
                "images322",
                "Other"
        );

        addLocalDish(
                "special_19",
                "Chef's Special 19",
                "Ask us about today's selection.",
                "images334",
                "Other"
        );

        addLocalDish(
                "special_20",
                "Chef's Special 20",
                "Ask us about today's selection.",
                "images344",
                "Other"
        );

        displayedDishes.addAll(allDishes);

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        if (menuStatus != null) {
            menuStatus.setText(
                    "OUR MENU • " + allDishes.size() + " ITEMS"
            );
        }

        if (allDishes.isEmpty()) {
            if (menuStatus != null) {
                menuStatus.setText("MENU UNAVAILABLE");
            }
        }
    }

    private void addLocalDish(
            String id,
            String name,
            String description,
            String drawableName,
            String category
    ) {

        int imageResource = getResources().getIdentifier(
                drawableName,
                "drawable",
                getPackageName()
        );

        // Do not add an item if its image does not exist.
        if (imageResource == 0) {
            android.util.Log.w(
                    "IfeoluwaMenu",
                    "Missing drawable: " + drawableName
            );
            return;
        }

        Dish dish = new Dish(
                id,
                name,
                0,
                description,
                "drawable:" + drawableName,
                0,
                0,
                30,
                true
        );

        allDishes.add(dish);
        dishCategories.put(id, category);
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

        if (menuStatus != null) {
            menuStatus.setText(
                    category.toUpperCase(Locale.ROOT)
                            + " • "
                            + displayedDishes.size()
                            + " ITEMS"
            );
        }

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
                        || name.contains("amala")
                        || name.contains("ewedu")
                        || name.contains("fufu")
                        || name.contains("eba")
                        || name.contains("pounded yam");

            case "rice":
                return category.contains("rice")
                        || name.contains("rice");

            case "soups":
                return category.contains("soup")
                        || name.contains("soup")
                        || name.contains("ewedu");

            case "grills":
                return category.contains("grill")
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
}
