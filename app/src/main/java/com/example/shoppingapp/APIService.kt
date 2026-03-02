package com.example.shoppingapp

import androidx.room.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

// 1. Data Class สำหรับ API
data class Product(
    val id: Int,
    val title: String,
    val price: Double,
    val image: String
)

// 2. Entity สำหรับเก็บลง Database (ตะกร้าสินค้า)
@Entity(tableName = "cart_table")
data class CartEntity(
    @PrimaryKey(autoGenerate = true) val dbId: Int = 0,
    val productId: Int,
    val title: String,
    val price: Double,
    val quantity: Int,
    val image: String
)

@Entity(tableName = "history_table")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val itemsSummary: String, // เช่น "Smartphone A x2, Laptop B x1"
    val totalPrice: Double,
    val date: String
)

// 3. DAO (Data Access Object) สั่งการ Database
@Dao
interface CartDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItem(item: CartEntity)

    @Query("SELECT * FROM cart_table")
    fun getAllCartItems(): kotlinx.coroutines.flow.Flow<List<CartEntity>>

    // เพิ่มการอัปเดตจำนวนสินค้า
    @Update
    suspend fun updateCartItem(item: CartEntity)

    // เพิ่มการลบสินค้ารายชิ้น
    @Delete
    suspend fun deleteCartItem(item: CartEntity)

    @Query("DELETE FROM cart_table")
    suspend fun clearCart()

    @Insert
    suspend fun insertHistory(history: HistoryEntity)

    @Query("SELECT * FROM history_table ORDER BY id DESC")
    fun getAllHistory(): kotlinx.coroutines.flow.Flow<List<HistoryEntity>>
}

// 4. Retrofit Service เหมือนเดิม
interface ApiService {
    @GET("products")
    suspend fun getProducts(): List<Product>

    companion object {
        fun getInstance(): ApiService = Retrofit.Builder()
            .baseUrl("https://fakestoreapi.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(ApiService::class.java)
    }
}