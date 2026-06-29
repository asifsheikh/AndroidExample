package com.example.interviewreference.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.interviewreference.data.FakeApi
import com.example.interviewreference.data.MemoryCache
import com.example.interviewreference.data.UserRepository
import com.example.interviewreference.databinding.ActivityMainBinding
import kotlinx.coroutines.*

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: LIFECYCLE-AWARE STATE COLLECTION ---
 *
 * This Activity serves as the UI Entry Point.
 * Key Concepts:
 * 1. ViewModel Factory: How to inject constructor arguments into a ViewModel.
 * 2. repeatOnLifecycle: The modern standard for collecting UI streams safely.
 * 3. ViewBinding: Safe, compiler-checked view references.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var userAdapter: UserAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setup ViewBinding
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Manual Dependency Injection & ViewModel Factory Setup
        // INTERVIEW TIP: Be prepared to write simple factories if DI is not available.
        val api = FakeApi()
        val cache = MemoryCache()
        val repository = UserRepository(
            api, 
            cache, 
            CoroutineScope(SupervisorJob() + Dispatchers.Default)
        )
        
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(repository) as T
            }
        }
        viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        setupRecyclerView()
        observeUiState()

        // Setup swipe-to-refresh to fetch fresh data
        binding.swipeRefreshLayout.setOnRefreshListener {
            viewModel.fetchUsers()
        }
    }

    private fun setupRecyclerView() {
        userAdapter = UserAdapter { user ->
            // Trigger single-user fetch (Cache-first strategy)
            viewModel.fetchUserDetails(user.id)
        }

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = userAdapter
            
            // Add custom spacing decorator (16dp spacing - assuming 48px for simplicity)
            addItemDecoration(SpacingItemDecoration(48))
        }
    }

    private fun observeUiState() {
        // lifecycleScope is bound to this Activity's lifecycle.
        // It guarantees that all coroutines launched in it are automatically cancelled when Activity onDestroy is called.
        lifecycleScope.launch {
            // repeatOnLifecycle suspends until the Lifecycle reaches the target state (STARTED).
            // It automatically starts a new coroutine to collect the flow when the lifecycle enters STARTED,
            // and automatically cancels the flow collection when it falls below STARTED (e.g., goes to STOPPED).
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    // 1. Update loading state
                    binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.swipeRefreshLayout.isRefreshing = false

                    // 2. Submit data list to adapter
                    userAdapter.submitList(state.users)

                    // 3. Handle selected user details (single-user cache check outcomes)
                    state.selectedUser?.let { selectedUser ->
                        Toast.makeText(this@MainActivity, "Selected: ${selectedUser.name} (${selectedUser.email})", Toast.LENGTH_SHORT).show()
                    }

                    // 4. Handle errors
                    state.errorMessage?.let { error ->
                        Toast.makeText(this@MainActivity, error, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    /**
     * --- INTERVIEW DISCUSSION: LIFECYCLE & STATE OBSERVATION ---
     *
     * 1. Why repeatOnLifecycle instead of lifecycleScope.launch?
     *    - If we do `lifecycleScope.launch { flow.collect { ... } }`, the flow keeps collecting in the background
     *      even when the Activity is in the STOPPED state (app is minimized, user is on home screen).
     *    - This wastes heavy resources (CPU, Memory, updates, battery) and can cause crashes if you try to perform
     *      Fragment transactions or view changes when the app is in the background.
     *    - `repeatOnLifecycle` completely shuts down the collector in `onStop`, and starts a fresh collection in `onStart`.
     *
     * 2. Why is flow.collect {} a suspending function?
     *    - Flows are cold, and collecting is a terminal action. It loops and waits for values. Since it is suspending,
     *      it does not block the Android Main UI Thread; it suspends until the flow produces a new element.
     *
     * 3. ViewBinding benefits over findViewById:
     *    - Null safety: Direct references prevent NullPointerExceptions since views that exist in only some layout configurations (e.g. landscape) are marked @Nullable.
     *    - Type safety: Fields have the exact type of their XML representation, preventing ClassCastException.
     *    - Compilation Speed: Faster than data binding because it doesn't process expressions or generate heavy code.
     */
}
