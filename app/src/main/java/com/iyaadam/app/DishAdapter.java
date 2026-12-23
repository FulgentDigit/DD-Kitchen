package com.ddkitchen.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.LruCache;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DishAdapter
        extends RecyclerView.Adapter<DishAdapter.DishViewHolder> {

    private static final String IMAGE_BASE_URL =
            "https://iyaadam.uhd.com.ng/uploads/.%20menu/";

    private final Context context;
    private final List<Dish> dishes;
    private final OnDishClickListener listener;

    private final ExecutorService imageExecutor =
            Executors.newFixedThreadPool(4);

    private final LruCache<String, Bitmap> imageCache;

    public interface OnDishClickListener {
        void onDishClick(Dish dish);
        void onAddToCart(Dish dish);
    }

    public DishAdapter(
            Context context,
            List<Dish> dishes,
            OnDishClickListener listener
    ) {
        this.context = context.getApplicationContext();
        this.dishes = dishes;
        this.listener = listener;

        int cacheSize = (int) (
                Runtime.getRuntime().maxMemory() / 1024 / 8
        );

        imageCache = new LruCache<String, Bitmap>(cacheSize) {
            @Override
            protected int sizeOf(String key, Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };
    }

    @Override
    public DishViewHolder onCreateViewHolder(
            ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext()).inflate(
                R.layout.dish_card,
                parent,
                false
        );

        return new DishViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            DishViewHolder holder,
            int position
    ) {
        Dish dish = dishes.get(position);

        holder.dishName.setText(
                dish.name != null ? dish.name : "Menu Item"
        );

        holder.dishPrice.setText(
                "₦" + formatPrice(dish.price)
        );

        holder.dishDescription.setText(
                dish.description != null ? dish.description : ""
        );

        holder.prepTime.setText(dish.prepTime + " mins");

        holder.rating.setText(
                String.format(
                        Locale.getDefault(),
                        "%.1f ⭐ (%d)",
                        dish.rating,
                        dish.reviewCount
                )
        );

        loadImage(holder.dishImage, dish.imageUrl);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDishClick(dish);
            }
        });

        holder.addToCartBtn.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAddToCart(dish);
            }
        });
    }

    @Override
    public int getItemCount() {
        return dishes.size();
    }

    private String formatPrice(double price) {
        if (price == (long) price) {
            return String.format(
                    Locale.US,
                    "%,d",
                    (long) price
            );
        }

        return String.format(
                Locale.US,
                "%,.2f",
                price
        );
    }

    private String resolveImageUrl(String imageSource) {

        if (imageSource == null || imageSource.trim().isEmpty()) {
            return "";
        }

        imageSource = imageSource.trim();

        // API already provides a complete image URL.
        if (imageSource.startsWith("https://")
                || imageSource.startsWith("http://")) {
            return imageSource.replace(" ", "%20");
        }

        while (imageSource.startsWith("/")) {
            imageSource = imageSource.substring(1);
        }

        if (imageSource.startsWith("uploads/")) {
            imageSource = imageSource.substring("uploads/".length());
        }

        if (imageSource.startsWith("upload/products/")) {
            imageSource = imageSource.substring(
                    "upload/products/".length()
            );
        }

        String encodedName = imageSource.replace(" ", "%20");

        return IMAGE_BASE_URL + encodedName;
    }

    private void loadImage(
            ImageView imageView,
            String imageSource
    ) {
        String imageUrl = resolveImageUrl(imageSource);

        imageView.setTag(imageUrl);
        imageView.setImageResource(
                android.R.drawable.ic_menu_gallery
        );

        if (imageUrl.isEmpty()) {
            return;
        }

        Bitmap cachedBitmap = imageCache.get(imageUrl);

        if (cachedBitmap != null) {
            imageView.setImageBitmap(cachedBitmap);
            return;
        }

        imageExecutor.execute(() -> {

            Bitmap bitmap = downloadBitmap(imageUrl);

            if (bitmap != null) {
                imageCache.put(imageUrl, bitmap);
            }

            imageView.post(() -> {

                Object currentTag = imageView.getTag();

                if (currentTag == null
                        || !imageUrl.equals(currentTag)) {
                    return;
                }

                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap);
                } else {
                    imageView.setImageResource(
                            android.R.drawable.ic_menu_gallery
                    );
                }
            });
        });
    }

    private Bitmap downloadBitmap(String imageUrl) {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(imageUrl);

            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty(
                    "User-Agent",
                    "IfeoluwasPlace-Android"
            );

            int responseCode = connection.getResponseCode();

            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.e(
                        "DishAdapter",
                        "Image HTTP error: "
                                + responseCode + " - " + imageUrl
                );
                return null;
            }

            try (InputStream input = connection.getInputStream()) {

                BitmapFactory.Options options =
                        new BitmapFactory.Options();

                options.inSampleSize = 2;

                return BitmapFactory.decodeStream(
                        input,
                        null,
                        options
                );
            }

        } catch (Exception e) {

            Log.e(
                    "DishAdapter",
                    "Image loading failed: " + imageUrl,
                    e
            );

            return null;

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    public static class DishViewHolder
            extends RecyclerView.ViewHolder {

        TextView dishName;
        TextView dishPrice;
        TextView dishDescription;
        TextView prepTime;
        TextView rating;

        ImageView dishImage;
        Button addToCartBtn;

        public DishViewHolder(View itemView) {
            super(itemView);

            dishImage = itemView.findViewById(R.id.dish_image);
            dishName = itemView.findViewById(R.id.dish_name);
            dishPrice = itemView.findViewById(R.id.dish_price);
            dishDescription = itemView.findViewById(R.id.dish_description);
            prepTime = itemView.findViewById(R.id.prep_time);
            rating = itemView.findViewById(R.id.rating);
            addToCartBtn = itemView.findViewById(R.id.btn_add_to_cart);
        }
    }
}
