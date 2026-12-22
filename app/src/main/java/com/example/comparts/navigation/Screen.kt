package com.example.comparts.navigation

sealed class Screen(val route: String) {
    object Items : Screen("items")
    object Transaction : Screen("transaction")
    object Home : Screen("home")
    object Supplier : Screen("supplier")
    object Report : Screen("report")

    object Login : Screen("login")
    object Signup : Screen("signup")
    object Profile : Screen("profile")
    object EditProfile : Screen("edit_profile")

    object AddItem : Screen("add_item")
    object ItemDetail : Screen("item_detail/{itemId}") {
        fun createRoute(itemId: String) = route.replace("{itemId}", itemId)
    }
    object EditItem : Screen("edit_item/{itemId}") {
        fun createRoute(itemId: String) = route.replace("{itemId}", itemId)
    }

    object AddTransaction : Screen("add_transaction")
    object TransactionDetail : Screen("transaction_detail/{transactionId}") {
        fun createRoute(transactionId: String) = route.replace("{transactionId}", transactionId)
    }
    object EditTransaction : Screen("edit_transaction/{transactionId}") {
        fun createRoute(transactionId: String) = route.replace("{transactionId}", transactionId)
    }

    object AddSupplier : Screen("add_supplier")
    object EditSupplier : Screen("edit_supplier/{supplierId}") {
        fun createRoute(supplierId: String) = route.replace("{supplierId}", supplierId)
    }

    object Category : Screen("category")
    object AddCategory : Screen("add_category")
    object EditCategory : Screen("edit_category/{categoryId}") {
        fun createRoute(categoryId: String) = route.replace("{categoryId}", categoryId)
    }
}
