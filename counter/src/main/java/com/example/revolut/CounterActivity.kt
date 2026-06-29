package com.example.revolut

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.revolut.data.CounterRepository
import com.example.revolut.counter.databinding.ActivityCounterBinding
import com.example.revolut.presentation.CounterViewModel
import com.example.revolut.presentation.Event
import com.example.revolut.presentation.UiEffect
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CounterActivity : ComponentActivity() {

    private lateinit var binding: ActivityCounterBinding
    private val viewModel: CounterViewModel by viewModels()

    @Inject
    lateinit var repository: CounterRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCounterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        binding.btnIncrement.setOnClickListener {
            viewModel.onEvent(Event.IncrementClicked)
        }

        binding.btnDecrement.setOnClickListener {
            viewModel.onEvent(Event.DecrementClicked)
        }

        binding.btnReset.setOnClickListener {
            viewModel.onEvent(Event.ResetClicked)
        }

        binding.switchSimulateFailure.isChecked = repository.getShouldFail()
        binding.switchSimulateFailure.setOnCheckedChangeListener { _, isChecked ->
            repository.setShouldFail(isChecked)
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Collect UI state changes
                launch {
                    viewModel.state.collect { state ->
                        binding.textCounter.text = state.counter.toString()
                        binding.loadingOverlay.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                        
                        // Disable controls during reset operation to prevent concurrent inputs
                        val controlsEnabled = !state.isLoading
                        binding.btnIncrement.isEnabled = controlsEnabled
                        binding.btnDecrement.isEnabled = controlsEnabled
                        binding.btnReset.isEnabled = controlsEnabled
                    }
                }

                // Collect UI Effects (one-time events like snackbars)
                launch {
                    viewModel.uiEffect.collect { effect ->
                        when (effect) {
                            is UiEffect.ShowSnackbar -> {
                                Snackbar.make(
                                    binding.coordinatorLayout,
                                    effect.message,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
            }
        }
    }
}