package com.example.myapplication.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CartItemDao {

    @Query("SELECT * FROM cart_items")
    List<CartItem> getAllCartItems();

    @Insert
    void insertCartItem(CartItem cartItem);
}
