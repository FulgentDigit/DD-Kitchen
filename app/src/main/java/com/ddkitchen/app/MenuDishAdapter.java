package com.ddkitchen.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MenuDishAdapter extends RecyclerView.Adapter<MenuDishAdapter.DishViewHolder> {

    private static final String IMAGE_BASE_URL =
            "https://iyaadam.uhd.com.ng/uploads/.%20menu/";

    private final Context context;
    private final List<Dish> dishes;
    private final DishAdapter.OnDishClickListener listener;

    private final ExecutorService executor =
            Executors.newFixedThreadPool(4);

    private final android.os.Handler mainHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());

    private final LruCache<String, Bitmap> imageCache =
            new LruCache<String, Bitmap>(8 * 1024 * 1024) {
                @Override
                protected int sizeOf(String key, Bitmap bitmap) {
                    return bitmap.getByteCount();
                }
            };

    public MenuDishAdapter(
            Context context,
            List<Dish> dishes,
            DishAdapter.OnDishClickListener listener
    ) {
        this.context = context.getApplicationContext();
        this.dishes = dishes;
        this.listener = listener;
    }

    public MenuDishAdapter(
            List<Dish> dishes,
            DishAdapter.OnDishClickListener listener
    ) {
        this.dishes = dishes;
        this.listener = listener;
        this.context = null;
    }

    @NonNull
    @Override
    public DishViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.menu_dish_card, parent, false);

        return new DishViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull DishViewHolder holder,
            int position
    ) {

        Dish dish = dishes.get(position);

        holder.name.setText(
                dish.name == null ? "" : dish.name
        );

        holder.description.setText(
                dish.description == null ? "" : dish.description
        );

        // Do not display ₦0 for dishes whose prices are unknown.
        if (dish.price > 0) {
            holder.price.setText(
                    "₦" + String.format(Locale.US, "%,d", dish.price)
            );
        } else {
            holder.price.setText("PRICE ON REQUEST");
        }

        holder.prepTime.setText(
                dish.prepTime > 0
                        ? dish.prepTime + " mins"
                        : "Available"
        );

        holder.rating.setText(
                dish.rating > 0
                        ? String.format(
                                Locale.US,
                                "%.1f ★ (%d)",
                                dish.rating,
                                dish.reviewCount
                        )
                        : "New"
        );

        holder.addButton.setEnabled(dish.available);
        holder.addButton.setAlpha(dish.available ? 1f : 0.5f);

        if (!dish.available) {
            holder.addButton.setText("UNAVAILABLE");
        } else if (dish.price > 0) {
            holder.addButton.setText("ADD TO BASKET");
        } else {
            holder.addButton.setText("ORDER ON WHATSAPP");
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDishClick(dish);
            }
        });

        holder.addButton.setOnClickListener(v -> {
            if (listener != null && dish.available) {
                listener.onAddToCart(dish);
            }
        });

        loadImage(dish.imageUrl, holder.image);
    }

    /*
     * IMAGE LOADER
     *
     * drawable:filename = local Android drawable image.
     * HTTP/HTTPS URL = remote image.
     */

    private void loadImage(
            String imagePath,
            ImageView imageView
    ) {

        imageView.setImageResource(R.drawable.logo);
        imageView.setTag(null);

        if (imagePath == null || imagePath.trim().isEmpty()) {
            return;
        }

        String cleaned = imagePath.trim();

        // LOCAL DRAWABLE IMAGE
        if (cleaned.startsWith("drawable:")) {

            String drawableName =
                    cleaned.substring("drawable:".length()).trim();

            int resourceId = imageView.getResources().getIdentifier(
                    drawableName,
                    "drawable",
                    imageView.getContext().getPackageName()
            );

            if (resourceId != 0) {
                imageView.setImageResource(resourceId);
            } else {
                android.util.Log.e(
                        "MenuDishAdapter",
                        "Local drawable not found: " + drawableName
                );
            }

            return;
        }

        // REMOTE IMAGE
        String imageUrl = resolveImageUrl(cleaned);

        Bitmap cachedBitmap = imageCache.get(imageUrl);

        if (cachedBitmap != null) {
            imageView.setTag(imageUrl);
            imageView.setImageBitmap(cachedBitmap);
            return;
        }

        imageView.setTag(imageUrl);

        executor.execute(() -> {

            Bitmap bitmap = downloadImage(imageUrl);

            if (bitmap != null) {

                imageCache.put(imageUrl, bitmap);

                mainHandler.post(() -> {

                    Object tag = imageView.getTag();

                    if (imageUrl.equals(tag)) {
                        imageView.setImageBitmap(bitmap);
                    }
                });
            }
        });
    }

    private String resolveImageUrl(String path) {

        String cleaned = path.trim();

        if (cleaned.startsWith("http://")
                || cleaned.startsWith("https://")) {
            return cleaned.replace(" ", "%20");
        }

        if (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1);
        }

        if (cleaned.startsWith("uploads/")) {
            return "https://iyaadam.uhd.com.ng/"
                    + cleaned.replace(" ", "%20");
        }

        return IMAGE_BASE_URL + cleaned.replace(" ", "%20");
    }

    private Bitmap downloadImage(String imageUrl) {

        HttpURLConnection connection = null;

        try {

            URL url = new URL(imageUrl);

            connection = (HttpURLConnection) url.openConnection();

            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);
            connection.setRequestMethod("GET");
            connection.setDoInput(true);

            connection.connect();

            if (connection.getResponseCode()
                    == HttpURLConnection.HTTP_OK) {

                try (InputStream input =
                             connection.getInputStream()) {

                    return BitmapFactory.decodeStream(input);
                }
            }

        } catch (Exception e) {

            android.util.Log.e(
                    "MenuDishAdapter",
                    "Image loading failed: " + imageUrl,
                    e
            );

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }

        return null;
    }

    @Override
    public int getItemCount() {
        return dishes == null ? 0 : dishes.size();
    }

    @Override
    public void onViewRecycled(@NonNull DishViewHolder holder) {
        super.onViewRecycled(holder);

        holder.image.setTag(null);
        holder.image.setImageResource(R.drawable.logo);
    }

    public static class DishViewHolder extends RecyclerView.ViewHolder {

        ImageView image;
        TextView name;
        TextView description;
        TextView price;
        TextView prepTime;
        TextView rating;
        Button addButton;

        public DishViewHolder(@NonNull View itemView) {
            super(itemView);

            image = itemView.findViewById(R.id.dish_image);
            name = itemView.findViewById(R.id.dish_name);
            description = itemView.findViewById(R.id.dish_description);
            price = itemView.findViewById(R.id.dish_price);
            prepTime = itemView.findViewById(R.id.dish_prep_time);
            rating = itemView.findViewById(R.id.dish_rating);
            addButton = itemView.findViewById(R.id.btn_add_to_cart);
        }
    }
}
