package com.ddkitchen.app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    private final Context context;
    private final List<CartManager.CartItem> cartItems;
    private final OnCartChangeListener listener;

    public interface OnCartChangeListener {
        void onCartChanged();
    }

    public CartAdapter(
            Context context,
            List<CartManager.CartItem> cartItems,
            OnCartChangeListener listener
    ) {
        this.context = context;
        this.cartItems = cartItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.cart_item, parent, false);

        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CartViewHolder holder,
            int position
    ) {
        CartManager.CartItem cartItem = cartItems.get(position);
        Dish dish = cartItem.dish;

        holder.dishName.setText(dish.name == null ? "" : dish.name);

        if (dish.price > 0) {
            holder.dishPrice.setText("₦" + dish.price);
            holder.subtotal.setText("₦" + cartItem.getSubtotal());
        } else {
            holder.dishPrice.setText("PRICE ON REQUEST");
            holder.subtotal.setText("PRICE ON REQUEST");
        }

        holder.quantity.setText(String.valueOf(cartItem.quantity));

        loadDishImage(holder.dishImage, dish.imageUrl);

        holder.btnDecrease.setOnClickListener(v -> {
            CartManager.getInstance().updateQuantity(
                    dish.id,
                    cartItem.quantity - 1
            );

            notifyDataSetChanged();

            if (listener != null) {
                listener.onCartChanged();
            }
        });

        holder.btnIncrease.setOnClickListener(v -> {
            CartManager.getInstance().updateQuantity(
                    dish.id,
                    cartItem.quantity + 1
            );

            notifyDataSetChanged();

            if (listener != null) {
                listener.onCartChanged();
            }
        });

        holder.btnRemove.setOnClickListener(v -> {
            CartManager.getInstance().removeFromCart(dish.id);

            notifyDataSetChanged();

            if (listener != null) {
                listener.onCartChanged();
            }
        });
    }

    /**
     * Supports all image formats used by the app:
     * drawable:food_image
     * food_image
     * food_image.jpeg
     * https://example.com/food_image.jpg
     * uploads/food_image.jpg
     */
    private void loadDishImage(ImageView imageView, String imagePath) {

        Glide.with(imageView)
                .load(R.drawable.logo)
                .centerCrop()
                .into(imageView);

        if (imagePath == null || imagePath.trim().isEmpty()) {
            return;
        }

        String cleaned = imagePath.trim();

        // Local drawable marker used by MenuActivity.
        if (cleaned.startsWith("drawable:")) {
            cleaned = cleaned.substring("drawable:".length()).trim();
        }

        // Remote full URL.
        if (cleaned.startsWith("https://")
                || cleaned.startsWith("http://")) {
            Glide.with(imageView)
                    .load(cleaned)
                    .centerCrop()
                    .placeholder(R.drawable.logo)
                    .error(R.drawable.logo)
                    .into(imageView);
            return;
        }

        // Local drawable resource name. Remove an optional extension.
        String resourceName = cleaned;

        int slash = resourceName.lastIndexOf('/');
        if (slash >= 0) {
            resourceName = resourceName.substring(slash + 1);
        }

        int dot = resourceName.lastIndexOf('.');
        if (dot > 0) {
            resourceName = resourceName.substring(0, dot);
        }

        int imageRes = context.getResources().getIdentifier(
                resourceName,
                "drawable",
                context.getPackageName()
        );

        if (imageRes != 0) {
            Glide.with(imageView)
                    .load(imageRes)
                    .centerCrop()
                    .placeholder(R.drawable.logo)
                    .error(R.drawable.logo)
                    .into(imageView);
            return;
        }

        // Support relative uploads paths from the older menu API.
        if (cleaned.startsWith("uploads/")) {
            String url = "https://iyaadam.uhd.com.ng/" + cleaned;
            Glide.with(imageView)
                    .load(url.replace(" ", "%20"))
                    .centerCrop()
                    .placeholder(R.drawable.logo)
                    .error(R.drawable.logo)
                    .into(imageView);
        }
    }

    @Override
    public void onViewRecycled(@NonNull CartViewHolder holder) {
        super.onViewRecycled(holder);
        Glide.with(holder.dishImage).clear(holder.dishImage);
        holder.dishImage.setImageResource(R.drawable.logo);
    }

    @Override
    public int getItemCount() {
        return cartItems == null ? 0 : cartItems.size();
    }

    public static class CartViewHolder extends RecyclerView.ViewHolder {

        TextView dishName;
        TextView dishPrice;
        TextView subtotal;
        TextView quantity;

        Button btnDecrease;
        Button btnIncrease;
        Button btnRemove;

        ImageView dishImage;

        public CartViewHolder(@NonNull View itemView) {
            super(itemView);

            dishImage = itemView.findViewById(R.id.dish_image);
            dishName = itemView.findViewById(R.id.dish_name);
            dishPrice = itemView.findViewById(R.id.dish_price);
            subtotal = itemView.findViewById(R.id.subtotal);
            quantity = itemView.findViewById(R.id.quantity);

            btnDecrease = itemView.findViewById(R.id.btn_decrease);
            btnIncrease = itemView.findViewById(R.id.btn_increase);
            btnRemove = itemView.findViewById(R.id.btn_remove);
        }
    }
}
