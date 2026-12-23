package com.ddkitchen.app;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    private static final String IMAGE_BASE_URL =
            "https://iyaadam.uhd.com.ng/uploads/.%20menu/";
    private static final String UPLOADS_BASE_URL =
            "https://iyaadam.uhd.com.ng/";

    private final Context context;
    private final List<CartManager.CartItem> cartItems;
    private final OnCartChangeListener listener;

    public interface OnCartChangeListener {
        void onCartChanged();
    }

    public CartAdapter(Context context, List<CartManager.CartItem> cartItems,
                       OnCartChangeListener listener) {
        this.context = context;
        this.cartItems = cartItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.cart_item, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        CartManager.CartItem cartItem = cartItems.get(position);
        Dish dish = cartItem.dish;

        holder.dishName.setText(dish.name == null ? "" : dish.name);
        holder.dishPrice.setText("₦" + dish.price);
        holder.subtotal.setText("₦" + cartItem.getSubtotal());
        holder.quantity.setText(String.valueOf(cartItem.quantity));

        // imageUrl is a remote URL/path, not an Android drawable resource name.
        String imageUrl = resolveImageUrl(dish.imageUrl);
        Glide.with(holder.dishImage)
                .load(imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(holder.dishImage);

        holder.btnDecrease.setOnClickListener(v -> {
            CartManager.getInstance().updateQuantity(dish.id, cartItem.quantity - 1);
            notifyDataSetChanged();
            if (listener != null) listener.onCartChanged();
        });

        holder.btnIncrease.setOnClickListener(v -> {
            CartManager.getInstance().updateQuantity(dish.id, cartItem.quantity + 1);
            notifyDataSetChanged();
            if (listener != null) listener.onCartChanged();
        });

        holder.btnRemove.setOnClickListener(v -> {
            CartManager.getInstance().removeFromCart(dish.id);
            notifyDataSetChanged();
            if (listener != null) listener.onCartChanged();
        });
    }

    private String resolveImageUrl(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return null;

        String path = imagePath.trim();
        if (path.startsWith("http://") || path.startsWith("https://")) {
            return path.replace(" ", "%20");
        }

        while (path.startsWith("/")) path = path.substring(1);

        if (path.startsWith("uploads/")) {
            return UPLOADS_BASE_URL + Uri.encode(path, "/");
        }

        if (path.startsWith("upload/products/")) {
            path = path.substring("upload/products/".length());
        } else if (path.startsWith("products/")) {
            return UPLOADS_BASE_URL + Uri.encode("uploads/" + path, "/");
        }

        return IMAGE_BASE_URL + Uri.encode(path, "/");
    }

    @Override
    public int getItemCount() {
        return cartItems == null ? 0 : cartItems.size();
    }

    public static class CartViewHolder extends RecyclerView.ViewHolder {
        TextView dishName, dishPrice, subtotal, quantity;
        Button btnDecrease, btnIncrease, btnRemove;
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
