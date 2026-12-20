package com.example.comparts.data.repository

import com.example.comparts.data.model.Item
import com.example.comparts.data.model.Transaction
import com.example.comparts.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc

class TransactionRepository {

    suspend fun getTransactions(): List<Transaction> {
        return SupabaseClient.client
            .from("transaction")
            .select()
            .decodeList<Transaction>()
    }

    suspend fun getUserNameById(userId: String?): String {
        if (userId.isNullOrBlank()) return "System"
        return try {
            val response = SupabaseClient.client.postgrest.rpc(
                "get_user_name",
                mapOf("user_uuid" to userId)
            )
            response.decodeAs<String>()
        } catch (e: Exception) {
            e.printStackTrace()
            "Unknown User"
        }
    }

    suspend fun addTransaction(transaction: Transaction) {
        val item = SupabaseClient.client.from("item").select {
            filter { eq("item_id", transaction.itemId) }
        }.decodeSingleOrNull<Item>()
            ?: throw IllegalStateException("Selected item not found.")

        val newQty = if (transaction.transactionType.uppercase() == "IN") {
            item.itemStockQuantity + transaction.transactionQuantity
        } else {
            item.itemStockQuantity - transaction.transactionQuantity
        }

        if (newQty < 0) {
            throw IllegalStateException(
                "INSUFFICIENT_STOCK: Available stock (${item.itemStockQuantity}) is less than requested deduction (${transaction.transactionQuantity})."
            )
        }

        SupabaseClient.client
            .from("transaction")
            .insert(transaction)

        SupabaseClient.client.from("item").update(mapOf("item_stock_quantity" to newQty)) {
            filter { eq("item_id", transaction.itemId) }
        }
    }

    suspend fun updateTransaction(transaction: Transaction) {
        val oldTransaction = SupabaseClient.client.from("transaction").select {
            filter { eq("transaction_id", transaction.transactionId) }
        }.decodeSingleOrNull<Transaction>()
            ?: throw IllegalStateException("Original transaction record not found.")

        if (oldTransaction.itemId == transaction.itemId) {
            val item = SupabaseClient.client.from("item").select {
                filter { eq("item_id", transaction.itemId) }
            }.decodeSingleOrNull<Item>()
                ?: throw IllegalStateException("Associated item not found.")

            var adjustedStock = item.itemStockQuantity
            if (oldTransaction.transactionType.uppercase() == "IN") {
                adjustedStock -= oldTransaction.transactionQuantity
            } else {
                adjustedStock += oldTransaction.transactionQuantity
            }

            if (transaction.transactionType.uppercase() == "IN") {
                adjustedStock += transaction.transactionQuantity
            } else {
                adjustedStock -= transaction.transactionQuantity
            }

            if (adjustedStock < 0) {
                throw IllegalStateException(
                    "INSUFFICIENT_STOCK: Updated transaction would result in negative stock ($adjustedStock)."
                )
            }

            SupabaseClient.client.from("item").update(mapOf("item_stock_quantity" to adjustedStock)) {
                filter { eq("item_id", transaction.itemId) }
            }
        } else {
            val oldItem = SupabaseClient.client.from("item").select {
                filter { eq("item_id", oldTransaction.itemId) }
            }.decodeSingleOrNull<Item>()
                ?: throw IllegalStateException("Original item not found.")

            val newItem = SupabaseClient.client.from("item").select {
                filter { eq("item_id", transaction.itemId) }
            }.decodeSingleOrNull<Item>()
                ?: throw IllegalStateException("New target item not found.")

            val revertedOldStock = if (oldTransaction.transactionType.uppercase() == "IN") {
                oldItem.itemStockQuantity - oldTransaction.transactionQuantity
            } else {
                oldItem.itemStockQuantity + oldTransaction.transactionQuantity
            }

            val updatedNewStock = if (transaction.transactionType.uppercase() == "IN") {
                newItem.itemStockQuantity + transaction.transactionQuantity
            } else {
                newItem.itemStockQuantity - transaction.transactionQuantity
            }

            if (revertedOldStock < 0 || updatedNewStock < 0) {
                throw IllegalStateException(
                    "INSUFFICIENT_STOCK: Changing item would result in negative inventory balance."
                )
            }

            SupabaseClient.client.from("item").update(mapOf("item_stock_quantity" to revertedOldStock)) {
                filter { eq("item_id", oldTransaction.itemId) }
            }
            SupabaseClient.client.from("item").update(mapOf("item_stock_quantity" to updatedNewStock)) {
                filter { eq("item_id", transaction.itemId) }
            }
        }

        SupabaseClient.client
            .from("transaction")
            .update(transaction) {
                filter { eq("transaction_id", transaction.transactionId) }
            }
    }

    suspend fun deleteTransaction(transactionId: String) {
        val existing = SupabaseClient.client.from("transaction").select {
            filter { eq("transaction_id", transactionId) }
        }.decodeSingleOrNull<Transaction>()
            ?: throw IllegalStateException("Transaction record not found.")

        val item = SupabaseClient.client.from("item").select {
            filter { eq("item_id", existing.itemId) }
        }.decodeSingleOrNull<Item>()

        item?.let {
            val revertedStock = if (existing.transactionType.uppercase() == "IN") {
                it.itemStockQuantity - existing.transactionQuantity
            } else {
                it.itemStockQuantity + existing.transactionQuantity
            }

            if (revertedStock < 0) {
                throw IllegalStateException(
                    "INSUFFICIENT_STOCK: Deleting this Stock In record would reduce stock below zero."
                )
            }

            SupabaseClient.client.from("item").update(mapOf("item_stock_quantity" to revertedStock)) {
                filter { eq("item_id", existing.itemId) }
            }
        }

        SupabaseClient.client
            .from("transaction")
            .delete {
                filter { eq("transaction_id", transactionId) }
            }
    }
}