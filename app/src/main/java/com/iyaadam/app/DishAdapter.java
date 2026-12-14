package com.ddkitchen.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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
            "https://iyaadam.uhd.com.ng/";

    private final Context context;
    private final List<Dish> dishes;
    private final OnDishClickListener listener;

    private final ExecutorService imageExecutor =
            Executors.newFixedThreadPool(4);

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
        View view = LayoutInflater.from(context).inflate(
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
                dish.description != null
                        ? dish.description
                        : ""
        );

        holder.prepTime.setText(
                dish.prepTime + " mins"
        );

        holder.rating.setText(
                String.format(
                        Locale.getDefault(),
                        "%.1f ⭐ (%d)",
                        dish.rating,
                        dish.reviewCount
                )
        );

        // Prevent recycled views from showing the wrong dish image.
        holder.dishImage.setTag(dish.imageUrl);

        holder.dishImage.setImageResource(
                android.R.drawable.ic_menu_gallery
        );

        loadImage(
                holder.dishImage,
                dish.imageUrl
        );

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

        if (imageSource.startsWith("https://")
                || imageSource.startsWith("http://")) {
            return imageSource;
        }

        if (imageSource.startsWith("/")) {
            return IMAGE_BASE_URL + imageSource.substring(1);
        }

        // Relative image paths from the existing menu API.
        if (imageSource.contains("/")) {
            return IMAGE_BASE_URL + imageSource;
        }

        // Handle image names such as images8 or dish.jpg.
        return IMAGE_BASE_URL + "upload/products/" + imageSource;
    }

    private void loadImage(
            ImageView imageView,
            String imageSource
    ) {
        if (imageSource == null || imageSource.trim().isEmpty()) {
            return;
        }

        String imageUrl = resolveImageUrl(imageSource);

        if (imageUrl.isEmpty()) {
            return;
        }

        imageExecutor.execute(() -> {
            Bitmap bitmap = null;
            HttpURLConnection connection = null;
            InputStream input = null;

            try {
                URL url = new URL(imageUrl);

                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setRequestMethod("GET");
                connection.setDoInput(true);

                connection.connect();

                if (connection.getResponseCode()
                        == HttpURLConnection.HTTP_OK) {

                    input = connection.getInputStream();

                    BitmapFactory.Options options =
                            new BitmapFactory.Options();

                    options.inSampleSize = 2;

                    bitmap = BitmapFactory.decodeStream(
                            input,
                            null,
                            options
                    );
                }

            } catch (Exception ignored) {
            } finally {
                try {
                    if (input != null) {
                        input.close();
                    }
                } catch (Exception ignored) {
                }

                if (connection != null) {
                    connection.disconnect();
                }
            }

            Bitmap finalBitmap = bitmap;

            imageView.post(() -> {
                Object currentTag = imageView.getTag();

                if (currentTag == null
                        || !currentTag.equals(imageSource)) {
                    return;
                }

                if (finalBitmap != null) {
                    imageView.setImageBitmap(finalBitmap);
                } else {
                    imageView.setImageResource(
                            android.R.drawable.ic_menu_gallery
                    );
                }
            });
        });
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
