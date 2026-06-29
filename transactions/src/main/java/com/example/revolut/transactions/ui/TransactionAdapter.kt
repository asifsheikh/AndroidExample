package com.example.revolut.transactions.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.DiffUtil.ItemCallback
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.revolut.transactions.databinding.ItemTransactionBinding
import com.example.revolut.transactions.domain.Transaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionAdapter : ListAdapter<Transaction, TransactionAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(private val binding: ItemTransactionBinding) : RecyclerView.ViewHolder(binding.root) {
        
        private val dateFormatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

        fun bind(transaction: Transaction) {
            binding.textTitle.text = transaction.title
            
            val formattedDate = dateFormatter.format(Date(transaction.timestamp))
            binding.textSubtitle.text = "${transaction.category} • $formattedDate"
            
            binding.textCategoryIcon.text = getCategoryEmoji(transaction.category)
            
            val isIncome = transaction.amount > 0
            val sign = if (isIncome) "+" else ""
            binding.textAmount.text = "$sign${transaction.amount} ${transaction.currency}"
            
            if (isIncome) {
                binding.textAmount.setTextColor(Color.parseColor("#2E7D32"))
            } else {
                binding.textAmount.setTextColor(Color.parseColor("#C62828"))
            }
        }

        private fun getCategoryEmoji(category: String): String {
            return when (category.lowercase(Locale.getDefault())) {
                "food" -> "🍔"
                "income" -> "💰"
                "transport" -> "🚇"
                "shopping" -> "🛍️"
                "entertainment" -> "🎬"
                else -> "💳"
            }
        }
    }

    private class DiffCallback : ItemCallback<Transaction>() {
        override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Transaction, newItem: Transaction): Boolean =
            oldItem == newItem
    }
}