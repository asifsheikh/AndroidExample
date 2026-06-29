package com.example.interviewreference.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.interviewreference.data.FakeApi
import com.example.interviewreference.data.MemoryCache
import com.example.interviewreference.data.UserRepository
import com.example.interviewreference.databinding.FragmentMainBinding
import kotlinx.coroutines.*

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: FRAGMENT LIFECYCLE & STATE OBSERVATION ---
 *
 * This Fragment demonstrates correct lifecycle-aware flow collection inside a Fragment.
 * Key Concepts:
 * 1. viewLifecycleOwner: The critical difference between Fragment lifecycle and View lifecycle.
 * 2. Binding cleanup: Preventing leaks in Fragments.
 */
class MainFragment : Fragment() {

    // ViewBinding reference must be nullable and cleared in onDestroyView to prevent memory leaks.
    private var _binding: FragmentMainBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private lateinit var userAdapter: UserAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // ViewModel setup (sharing repository instances for simplicity)
        val api = FakeApi()
        val cache = MemoryCache()
        val repository = UserRepository(
            api, 
            cache, 
            CoroutineScope(SupervisorJob() + Dispatchers.Default)
        )
        viewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(repository) as T
            }
        })[MainViewModel::class.java]

        setupRecyclerView()
        observeUiState()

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
            layoutManager = LinearLayoutManager(requireContext())
            adapter = userAdapter
            addItemDecoration(SpacingItemDecoration(48))
        }
    }

    private fun observeUiState() {
        // INTERVIEW IMPORTANT TIP:
        // Inside a Fragment, always use viewLifecycleOwner.lifecycleScope rather than lifecycleScope!
        // Also use viewLifecycleOwner as the lifecycle receiver for repeatOnLifecycle.
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.swipeRefreshLayout.isRefreshing = false
                    userAdapter.submitList(state.users)
                    // Handle selected user details (single-user cache check outcomes)
                    state.selectedUser?.let { selectedUser ->
                        Toast.makeText(requireContext(), "Selected: ${selectedUser.name} (${selectedUser.email})", Toast.LENGTH_SHORT).show()
                    }

                    state.errorMessage?.let { error ->
                        Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // INTERVIEW TIP:
        // Always null out your binding variable in onDestroyView.
        // On Android, a Fragment instance can outlive its View hierarchy (e.g. when the Fragment goes
        // onto the backstack). Failing to clear this reference will leak the entire view tree.
        _binding = null
    }

    /**
     * --- INTERVIEW DISCUSSION: FRAGMENT LIFECYCLE QUESTIONS ---
     *
     * 1. Why does a Fragment have two lifecycles?
     *    - A Fragment has:
     *      a) Fragment Lifecycle (e.g., onCreate, onDestroy): Represents the Java class instance itself.
     *      b) View Lifecycle (e.g., onCreateView, onDestroyView): Represents the XML layout views on screen.
     *    - When a Fragment is placed on the Back Stack, its View is destroyed, but the Fragment class persists.
     *
     * 2. Why must we use viewLifecycleOwner.lifecycleScope?
     *    - If we use `lifecycleScope`, the flow collection continues even when the fragment is on the backstack
     *      and has no layout view. If an update triggers, it will attempt to access destroyed UI views, causing leaks
     *      or NullPointerExceptions.
     *    - `viewLifecycleOwner.lifecycleScope` is bound to the view's lifecycle. It is cancelled automatically in `onDestroyView`,
     *      ensuring perfect security and clean memory management.
     */
}
