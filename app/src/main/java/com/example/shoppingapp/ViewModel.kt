package com.example.shoppingapp

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.launch

// สร้าง Database Singleton
@Database(entities = [CartEntity::class, HistoryEntity::class], version = 2,exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cartDao(): CartDao
}

class ProductViewModel(application: Application) : AndroidViewModel(application) {
    private val db = Room.databaseBuilder(application, AppDatabase::class.java, "shop_db").fallbackToDestructiveMigration().build()
    private val cartDao = db.cartDao()

    val productList = mutableStateListOf<Product>()
    val cartItems = cartDao.getAllCartItems() // ดึงข้อมูล Real-time จาก DB (Flow)

    val historyItems = cartDao.getAllHistory()

    init {
        fetchProducts()
    }

    private fun fetchProducts() {
        viewModelScope.launch {
            try {
                val products = ApiService.getInstance().getProducts()
                productList.addAll(products)
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    fun addToCart(product: Product, qty: Int) {
        viewModelScope.launch {
            cartDao.insertCartItem(CartEntity(
                productId = product.id,
                title = product.title,
                price = product.price,
                quantity = qty,
                image = product.image
            ))
        }
    }

    // เพิ่มฟังก์ชันเหล่านี้ใน ProductViewModel
    fun updateQuantity(item: CartEntity, newQty: Int) {
        if (newQty > 0) {
            viewModelScope.launch {
                cartDao.updateCartItem(item.copy(quantity = newQty))
            }
        }
    }

    fun removeFromCart(item: CartEntity) {
        viewModelScope.launch {
            cartDao.deleteCartItem(item)
        }
    }

    fun checkout(itemsInCart: List<CartEntity>) { // เพิ่มพารามิเตอร์ตรงนี้
        viewModelScope.launch {
            if (itemsInCart.isNotEmpty()) {
                val summary = itemsInCart.joinToString { "${it.title} x${it.quantity}" }
                val total = itemsInCart.sumOf { it.price * it.quantity }
                val date = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())

                // บันทึกลงตาราง History
                cartDao.insertHistory(
                    HistoryEntity(
                        itemsSummary = summary,
                        totalPrice = total,
                        date = date
                    )
                )

                // ล้างตะกร้าใน DB
                cartDao.clearCart()
            }
        }
    }
}