package com.ddkitchen.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.LruCache;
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
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DishAdapter extends RecyclerView.Adapter<DishAdapter.DishViewHolder> {

    private static final String IMAGE_BASE_URL =
            "https://iyaadam.uhd.com.ng/uploads/.%20menu/";

    private final Context context;
    private final List<Dish> dishes;
    private final OnDishClickListener listener;

    private final ExecutorService imageExecutor =
            Executors.newFixedThreadPool(4);

    private final LruCache<String, Bitmap> imageCache =
            new LruCache<String, Bitmap>(8 * 1024 * 1024) {
                @Override
                protected int sizeOf(String key, Bitmap bitmap) {
                    return bitmap.getByteCount();
                }
            };

    public interface OnDishClickListener {
        void onDishClick(Dish dish);
        void onAddToCart(Dish dish);
    }

    public DishAdapter(
            Context context,
            List<Dish> dishes,
            OnDishClickListener listener
    ) {
        this.context = context;
        this.dishes = dishes;
        this.listener = listener;
    }

    @Override
    public DishViewHolder onCreateViewHolder(
            ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.dish_card, parent, false);

        return new DishViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            DishViewHolder holder,
            int position
    ) {
        Dish dish = dishes.get(position);

        holder.dishName.setText(dish.name);
        holder.dishDescription.setText(dish.description);

        if (holder.dishPrice != null) {
            holder.dishPrice.setText(
                    NumberFormat.getCurrencyInstance(
                            new Locale("en", "NG")
                    ).format(dish.price)
            );
        }

        if (holder.prepTime != null) {
            holder.prepTime.setText(dish.prepTime + " mins");
        }

        if (holder.rating != null) {
            holder.rating.setText(
                    String.format(Locale.getDefault(), "%.1f", dish.rating)
            );
        }

        loadDishImage(holder.dishImage, dish.imageUrl);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDishClick(dish);
            }
        });

        if (holder.addToCartButton != null) {
            holder.addToCartButton.setEnabled(dish.available);

            holder.addToCartButton.setText(
                    dish.available ? "ADD TO BASKET" : "UNAVAILABLE"
            );

            holder.addToCartButton.setOnClickListener(v -> {
                if (listener != null && dish.available) {
                    listener.onAddToCart(dish);
                }
            });
        }
    }

    private void loadDishImage(ImageView imageView, String imagePath) {

        imageView.setImageResource(android.R.drawable.ic_menu_gallery);

        if (imagePath == null || imagePath.trim().isEmpty()) {
            return;
        }

        String imageUrl = resolveImageUrl(imagePath);
        imageView.setTag(imageUrl);

        Bitmap cached = imageCache.get(imageUrl);

        if (cached != null) {
            imageView.setImageBitmap(cached);
            return;
        }

        imageExecutor.execute(() -> {
            Bitmap bitmap = downloadImage(imageUrl);

            if (bitmap == null) return;

            imageCache.put(imageUrl, bitmap);

            imageView.post(() -> {
                Object tag = imageView.getTag();

                if (tag != null && imageUrl.equals(tag.toString())) {
                    imageView.setImageBitmap(bitmap);
                }
            });
        });
    }

    private Bitmap downloadImage(String imageUrl) {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(imageUrl);

            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(12000);
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(true);

            connection.connect();

            if (connection.getResponseCode()
                    != HttpURLConnection.HTTP_OK) {
                return null;
            }

            try (InputStream input = connection.getInputStream()) {
                return BitmapFactory.decodeStream(input);
            }

        } catch (Exception e) {
            return null;

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String resolveImageUrl(String imagePath) {

        String path = imagePath.trim();

        if (path.startsWith("http://")
                || path.startsWith("https://")) {
            return path;
        }

        if (path.startsWith("uploads/")) {
            path = path.substring("uploads/".length());
        }

        if (path.startsWith("upload/products/")) {
            path = path.substring("upload/products/".length());
        }

        path = Uri.encode(path, "/");

        return IMAGE_BASE_URL + path;
    }

    @Override
    public int getItemCount() {
        return dishes == null ? 0 : dishes.size();
    }

    static class DishViewHolder extends RecyclerView.ViewHolder {

        ImageView dishImage;
        TextView dishName;
        TextView dishDescription;
        TextView dishPrice;
        TextView prepTime;
        TextView rating;
        Button addToCartButton;

        DishViewHolder(View itemView) {
            super(itemView);

            dishImage = itemView.findViewById(R.id.dish_image);
            dishName = itemView.findViewById(R.id.dish_name);
            dishDescription = itemView.findViewById(R.id.dish_description);
            dishPrice = itemView.findViewById(R.id.dish_price);
            prepTime = itemView.findViewById(R.id.dish_prep_time);
            rating = itemView.findViewById(R.id.dish_rating);
            addToCartButton = itemView.findViewById(R.id.btn_add_to_cart);
        }
    }
}
