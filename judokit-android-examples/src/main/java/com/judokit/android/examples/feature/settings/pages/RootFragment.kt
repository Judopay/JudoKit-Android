package com.judokit.android.examples.feature.settings.pages

import android.content.Context
import android.os.Bundle
import android.util.AttributeSet
import android.view.View
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.judokit.android.examples.R
import com.judokit.android.examples.appContainer
import com.judopay.judokit.android.service.DsCertificateCache
import com.judopay.judokit.android.ui.common.ButtonState
import com.judopay.judokit.android.ui.common.ProgressButton
import kotlinx.coroutines.launch

/** The "Generate payment session" button, shown as a preference. */
class CustomPreference
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet,
        defStyleAttr: Int = 0,
    ) : Preference(context, attrs, defStyleAttr) {
        var onGeneratePaymentSessionClick: (() -> Unit)? = null

        var isLoading: Boolean = false
            set(value) {
                if (field != value) {
                    field = value
                    notifyChanged()
                }
            }

        override fun onBindViewHolder(holder: PreferenceViewHolder) {
            super.onBindViewHolder(holder)
            holder.itemView.findViewById<ProgressButton>(R.id.generatePaymentSessionButton).apply {
                state =
                    when {
                        isLoading -> ButtonState.Loading
                        // Disabled while payment sessions are switched off (the preference's dependency).
                        isEnabled -> ButtonState.Enabled(R.string.generate_payment_session_title)
                        else -> ButtonState.Disabled(R.string.generate_payment_session_title)
                    }
                setOnClickListener { onGeneratePaymentSessionClick?.invoke() }
            }
        }
    }

class RootFragment : SettingsPageFragment() {
    private val paymentSessionViewModel: PaymentSessionViewModel by viewModels {
        PaymentSessionViewModel.factory(requireContext().appContainer.paymentSessionRepository)
    }

    private val generatePaymentSessionPreference: CustomPreference
        get() = requireNotNull(findPreference("generate_payment_session"))

    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        setPreferencesFromResource(R.xml.root_preferences, rootKey)

        generatePaymentSessionPreference.onGeneratePaymentSessionClick = {
            paymentSessionViewModel.onIntent(PaymentSessionUiIntent.GenerateClicked)
        }

        findPreference<Preference>("clear_ds_certificate_cache")?.setOnPreferenceClickListener {
            DsCertificateCache.clear(requireContext())
            Toast.makeText(requireContext(), R.string.clear_ds_certificate_cache_done, Toast.LENGTH_SHORT).show()
            true
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    paymentSessionViewModel.uiState.collect { generatePaymentSessionPreference.isLoading = it.isLoading }
                }
                launch { paymentSessionViewModel.effects.collect(::handleEffect) }
            }
        }
    }

    private fun handleEffect(effect: PaymentSessionUiEffect) {
        when (effect) {
            PaymentSessionUiEffect.SessionCreated -> {
                Toast.makeText(requireContext(), "Payment session created!", Toast.LENGTH_LONG).show()
                onClose?.invoke()
            }
            is PaymentSessionUiEffect.ShowError -> Toast.makeText(requireContext(), effect.message, Toast.LENGTH_LONG).show()
        }
    }
}
