package de.haushaltsplaner.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val key: String,
    val icon: ImageVector,
    val label: String
)

object CategoryIcons {
    val all: List<CategoryIconOption> = listOf(
        CategoryIconOption("home", Icons.Rounded.Home, "Housing"),
        CategoryIconOption("shopping_cart", Icons.Rounded.ShoppingCart, "Groceries"),
        CategoryIconOption("directions_car", Icons.Rounded.DirectionsCar, "Car"),
        CategoryIconOption("local_gas_station", Icons.Rounded.LocalGasStation, "Fuel"),
        CategoryIconOption("restaurant", Icons.Rounded.Restaurant, "Dining"),
        CategoryIconOption("coffee", Icons.Rounded.Coffee, "Coffee"),
        CategoryIconOption("subscriptions", Icons.Rounded.Subscriptions, "Subscriptions"),
        CategoryIconOption("phone", Icons.Rounded.PhoneAndroid, "Phone"),
        CategoryIconOption("favorite", Icons.Rounded.Favorite, "Health"),
        CategoryIconOption("shopping_bag", Icons.Rounded.ShoppingBag, "Shopping"),
        CategoryIconOption("checkroom", Icons.Rounded.Checkroom, "Clothing"),
        CategoryIconOption("sports_esports", Icons.Rounded.SportsEsports, "Leisure"),
        CategoryIconOption("flight", Icons.Rounded.Flight, "Travel"),
        CategoryIconOption("school", Icons.Rounded.School, "Education"),
        CategoryIconOption("child_care", Icons.Rounded.ChildCare, "Kids"),
        CategoryIconOption("pets", Icons.Rounded.Pets, "Pets"),
        CategoryIconOption("receipt_long", Icons.AutoMirrored.Rounded.ReceiptLong, "Bills"),
        CategoryIconOption("work", Icons.Rounded.Work, "Salary"),
        CategoryIconOption("payments", Icons.Rounded.Payments, "Income"),
        CategoryIconOption("account_balance", Icons.Rounded.AccountBalance, "Bank"),
        CategoryIconOption("savings", Icons.Rounded.Savings, "Savings"),
        CategoryIconOption("category", Icons.Rounded.Category, "Other")
    )

    private val iconMap = all.associate { it.key to it.icon }

    fun iconFor(key: String): ImageVector = iconMap[key] ?: Icons.Rounded.Category

    val colorSwatches: List<Long> = listOf(
        0xFF1B6B5A,
        0xFF059669,
        0xFF10B981,
        0xFF0EA5E9,
        0xFF3B82F6,
        0xFF6366F1,
        0xFF8B5CF6,
        0xFFEC4899,
        0xFFEF4444,
        0xFFF97316,
        0xFFF59E0B,
        0xFF06B6D4,
        0xFF64748B
    )

    fun colorFromArgb(argb: Long): Color = Color(argb.toInt())
}
