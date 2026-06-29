package com.example.interviewreference.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.interviewreference.data.User
import com.example.interviewreference.databinding.ItemUserBinding

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: RECYCLERVIEW OPTIMIZATION ---
 *
 * This adapter implements ListAdapter with DiffUtil.
 * Key Concepts:
 * 1. ListAdapter: Simplifies list changes using a background thread differential calculator.
 * 2. DiffUtil: Calculates minimum changes between old and new lists (O(N) best case).
 * 3. View recycling and the ViewHolder Pattern: Avoiding expensive UI allocations.
 * 4. Change Payloads: Implementing partial cell updates.
 */
class UserAdapter(
    private val onUserClicked: (User) -> Unit
) : ListAdapter<User, UserAdapter.UserViewHolder>(UserDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemUserBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return UserViewHolder(binding, onUserClicked)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /**
     * Overloaded bind method to support partial updates via payloads.
     */
    override fun onBindViewHolder(holder: UserViewHolder, position: Int, payloads: List<Any>) {
        if (payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads)
        } else {
            // Retrieve partial changes from payloads and apply them directly
            val user = getItem(position)
            holder.updatePartial(user, payloads)
        }
    }

    class UserViewHolder(
        private val binding: ItemUserBinding,
        private val onUserClicked: (User) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(user: User) {
            binding.userName.text = user.name
            binding.userEmail.text = user.email
            binding.root.setOnClickListener { onUserClicked(user) }
        }

        /**
         * Applies partial changes to avoid re-binding unchanged views.
         */
        fun updatePartial(user: User, payloads: List<Any>) {
            for (payload in payloads) {
                when (payload) {
                    PAYLOAD_NAME_CHANGED -> binding.userName.text = user.name
                    PAYLOAD_EMAIL_CHANGED -> binding.userEmail.text = user.email
                }
            }
        }
    }

    /**
     * DiffUtil Callback to calculate structural changes.
     */
    private class UserDiffCallback : DiffUtil.ItemCallback<User>() {

        override fun areItemsTheSame(oldItem: User, newItem: User): Boolean {
            // Unique key comparison
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: User, newItem: User): Boolean {
            // Value equality comparison (data class auto-generates equals)
            return oldItem == newItem
        }

        override fun getChangePayload(oldItem: User, newItem: User): Any? {
            // Optional optimization: returns specific properties that changed
            // to run partial animations/updates instead of rebinding the whole cell.
            return when {
                oldItem.name != newItem.name && oldItem.email != newItem.email -> null
                oldItem.name != newItem.name -> PAYLOAD_NAME_CHANGED
                oldItem.email != newItem.email -> PAYLOAD_EMAIL_CHANGED
                else -> super.getChangePayload(oldItem, newItem)
            }
        }
    }

    companion object {
        const val PAYLOAD_NAME_CHANGED = "payload_name"
        const val PAYLOAD_EMAIL_CHANGED = "payload_email"
    }

    /**
     * --- INTERVIEW DISCUSSION: RECYCLERVIEW INTERVIEW QUESTIONS ---
     *
     * 1. Why use ListAdapter over RecyclerView.Adapter?
     *    - Traditional `notifyDataSetChanged()` is extremely expensive. It forces rebinding and relaying out of every visible item.
     *    - `ListAdapter` takes a new list, computes the difference using `DiffUtil` on a background thread (via AsyncListDiffer),
     *      and calls fine-grained updates like `notifyItemInserted`, `notifyItemRemoved`, etc. This keeps UI frame rates smooth (60/120fps).
     *
     * 2. What is the ViewHolder Pattern?
     *    - Inflating layouts and searching for views with `findViewById` is slow.
     *      The `ViewHolder` stores references to child views (e.g., `userName`, `userEmail`) in memory.
     *      When scrolling, views are reused, and we just modify properties instead of re-inflating or searching the view hierarchy.
     *
     * 3. How does View Recycling work?
     *    - RecyclerView holds a pool of ViewHolders. When an item scrolls off the screen, its ViewHolder is detached and put in a cache.
     *      When a new item scrolls onto the screen, RecyclerView pulls an idle ViewHolder from the cache and rebinds its data.
     *
     * 4. What are Payloads?
     *    - By default, if a single value inside a list item changes, the entire ViewHolder is rebound, flashing the item.
     *    - Overriding `getChangePayload` and using `onBindViewHolder(holder, position, payloads)` lets you update only the specific view that changed
     *      (e.g., updating just the email text without restarting image loaders or flashing the item).
     */
}
