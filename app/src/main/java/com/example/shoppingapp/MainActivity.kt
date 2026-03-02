package com.example.shoppingapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: ProductViewModel = viewModel()
            // ดึงข้อมูลตะกร้าจาก DB มาแสดงผลแบบ Real-time
            val cartList by vm.cartItems.collectAsState(initial = emptyList())
            val historyList by vm.historyItems.collectAsState(initial = emptyList())
            var currentScreen by remember { mutableStateOf("home") }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Shopping") },
                        actions = {
                            IconButton(onClick = { currentScreen = "cart" }) {
                                BadgedBox(
                                    badge = {
                                        if (cartList.isNotEmpty()) {
                                            Badge { Text(cartList.size.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentScreen == "home",
                            onClick = { currentScreen = "home" },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("Home") }
                        )
                        NavigationBarItem(
                            selected = currentScreen == "menu",
                            onClick = { currentScreen = "menu" },
                            icon = { Icon(Icons.Default.Menu, contentDescription = "Menu") },
                            label = { Text("Menu") }
                        )
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    when (currentScreen) {
                        "home" -> ProductListUI(vm.productList) { p, q ->
                            vm.addToCart(p, q)
                            currentScreen = "cart" // เมื่อกดสั่งซื้อให้เด้งไปหน้าตะกร้าตามโจทย์
                        }
                        "cart" -> CartListUI(
                            cartItems = cartList,
                            onUpdateQty = { item, newQty -> vm.updateQuantity(item, newQty) },
                            onRemove = { item -> vm.removeFromCart(item) },
                            onConfirm = {
                                vm.checkout(cartList) // ส่ง cartList เข้าไปบันทึกประวัติ
                                currentScreen = "menu"
                            }
                        )
                        "menu" -> HistoryUI(historyList)
                    }
                }
            }
        }
    }
}

@Composable
fun ProductListUI(products: List<Product>, onAdd: (Product, Int) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(products) { product ->
            var qty by remember { mutableIntStateOf(1) }
            Card(modifier = Modifier.padding(8.dp).fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp)) {
                    AsyncImage(
                        model = product.image,
                        contentDescription = null,
                        modifier = Modifier.size(100.dp),
                        contentScale = ContentScale.Fit
                    )
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        Text(product.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text("$${product.price}", color = MaterialTheme.colorScheme.primary)

                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            TextButton(onClick = { if (qty > 1) qty-- }) { Text("-") }
                            Text("$qty")
                            TextButton(onClick = { qty++ }) { Text("+") }
                        }

                        Button(onClick = { onAdd(product, qty) }) {
                            Text("สั่งซื้อ")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CartListUI(
    cartItems: List<CartEntity>,
    onUpdateQty: (CartEntity, Int) -> Unit, // รับฟังก์ชันอัปเดต
    onRemove: (CartEntity) -> Unit,         // รับฟังก์ชันลบ
    onConfirm: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("รายการในตะกร้า", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))

        if (cartItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f)) { Text("ไม่มีสินค้าในตะกร้า") }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(cartItems) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = item.image,
                                contentDescription = null,
                                modifier = Modifier.size(60.dp)
                            )

                            Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                Text(item.title, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                                Text("$${item.price}", color = MaterialTheme.colorScheme.primary)

                                // ส่วนปรับจำนวน
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    IconButton(onClick = { onUpdateQty(item, item.quantity - 1) }) {
                                        Text("-", style = MaterialTheme.typography.headlineSmall)
                                    }
                                    Text("${item.quantity}")
                                    IconButton(onClick = { onUpdateQty(item, item.quantity + 1) }) {
                                        Text("+", style = MaterialTheme.typography.headlineSmall)
                                    }
                                }
                            }

                            // ปุ่มลบสินค้า
                            IconButton(onClick = { onRemove(item) }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // แสดงราคารวมทั้งหมด (แถมให้ครับ)
        val totalPrice = cartItems.sumOf { it.price * it.quantity }
        Text(
            "ราคารวมทั้งหมด: $${String.format("%.2f", totalPrice)}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Button(
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth(),
            enabled = cartItems.isNotEmpty()
        ) {
            Text("ยืนยันการสั่งซื้อ")
        }
    }
}

@Composable
fun HistoryUI(historyItems: List<HistoryEntity>) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("ประวัติการสั่งซื้อ", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (historyItems.isEmpty()) {
            Text("ยังไม่มีประวัติการสั่งซื้อ")
        } else {
            LazyColumn {
                items(historyItems) { history ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("วันที่: ${history.date}", style = MaterialTheme.typography.labelMedium)
                            Text("รายการ: ${history.itemsSummary}", maxLines = 2)
                            Text(
                                "ราคารวม: $${String.format("%.2f", history.totalPrice)}",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}