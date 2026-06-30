package com.example.revolut.transactions.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.revolut.transactions.databinding.FragmentTransactionsBinding
import com.example.revolut.transactions.presentation.TransactionEvent
import com.example.revolut.transactions.presentation.TransactionUiEffect
import com.example.revolut.transactions.presentation.TransactionUiState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Fragment displaying the list of transactions.
 * It listens to user interactions, dispatches them as Events to the ViewModel,
 * and renders state updates and UI effects.
 */
@AndroidEntryPoint
class TransactionFragment : Fragment() {

    private var _binding: FragmentTransactionsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TransactionViewModel by viewModels()
    private lateinit var adapter: TransactionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter()
        binding.recyclerViewTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewTransactions.adapter = adapter
    }

    private fun setupListeners() {
        binding.editSearch.doAfterTextChanged { text ->
            viewModel
                .onEvent(
                    TransactionEvent
                        .SearchQueryChanged(text?.toString().orEmpty())
                )
        }

        binding.btnRetry.setOnClickListener {
            viewModel.onEvent(TransactionEvent.RetryClicked)
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Collect UI state
                launch {
                    viewModel.uiState.collect { state ->
                        renderState(state)
                    }
                }

                // Collect one-time UI effects
                launch {
                    viewModel.uiEffect.collect { effect ->
                        when (effect) {
                            is TransactionUiEffect.ShowToast -> {
                                Toast.makeText(
                                    requireContext(),
                                    effect.message,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun renderState(state: TransactionUiState) {
        if (state.isLoading) {
            binding.progressBar.visibility = View.VISIBLE
            binding.recyclerViewTransactions.visibility = View.GONE
            binding.errorStateView.visibility = View.GONE
            binding.emptyStateView.visibility = View.GONE
        } else if (state.errorMessage != null) {
            binding.progressBar.visibility = View.GONE
            binding.recyclerViewTransactions.visibility = View.GONE
            binding.emptyStateView.visibility = View.GONE
            binding.errorStateView.visibility = View.VISIBLE
            binding.textError.text = state.errorMessage
        } else {
            binding.progressBar.visibility = View.GONE
            binding.errorStateView.visibility = View.GONE
            
            if (state.transactions.isEmpty()) {
                binding.recyclerViewTransactions.visibility = View.GONE
                binding.emptyStateView.visibility = View.VISIBLE
            } else {
                binding.recyclerViewTransactions.visibility = View.VISIBLE
                binding.emptyStateView.visibility = View.GONE
                adapter.submitList(state.transactions)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
