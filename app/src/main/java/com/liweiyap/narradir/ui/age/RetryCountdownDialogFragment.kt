package com.liweiyap.narradir.ui.age

import android.app.Dialog
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import com.liweiyap.narradir.R
import com.liweiyap.narradir.ui.NarradirDialogFragmentBase
import com.liweiyap.narradir.util.BundleHelper
import com.liweiyap.narradir.util.age.AgeSignalsRetryableWithCountdown
import com.liweiyap.narradir.util.age.AgeSignalsState
import com.liweiyap.narradir.util.age.AgeSignalsStep
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.Long

class RetryCountdownDialogFragment: NarradirDialogFragmentBase() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val args = requireArguments()
        val title = args.getString(getString(R.string.dialog_title_key))
        val message = args.getString(getString(R.string.dialog_msg_key))
        val step = BundleHelper.requireSerializable<AgeSignalsStep>(args, getString(R.string.age_signals_step_enum_key))
        val retryType = BundleHelper.requireSerializable<AgeSignalsRetryableWithCountdown>(args, getString(R.string.age_signals_retryable_with_countdown_enum_key))

        viewModel?.let {
            val ageSignalsState: AgeSignalsState = it.mAgeSignalsState

            if (ageSignalsState.mLastRetryableWithCountdown != retryType) {
                ageSignalsState.mLastRetryCount = 0
                ageSignalsState.mRetryDeadline = 0L
            }

            ageSignalsState.mLastRetryableWithCountdown = retryType
        }

        val retryBtnText = getString(R.string.retry_button_text)

        val dialog = AlertDialog.Builder(requireActivity())
            .setIcon(R.drawable.ic_dialog_warning)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(retryBtnText) { _, _ ->
                mNarradirControl?.playClickSound()

                val isMax: Boolean = viewModel?.let {
                    val ageSignalsState: AgeSignalsState = it.mAgeSignalsState
                    ++ageSignalsState.mLastRetryCount >= retryType.retryMax
                } ?: false
                viewModel?.mAgeSignalsState?.mRetryDeadline = 0L
                mNarradirControl?.retryAgeSignals(step, isMax)
            }
            .create()
        dialog.setCanceledOnTouchOutside(false)

        dialog.setOnShowListener { dialog ->
            destroyTimer()

            val retryBtn: Button = (dialog as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE)
            retryBtn.isEnabled = false

            val ageSignalsState: AgeSignalsState? = viewModel?.mAgeSignalsState
            val timeNow: Long = SystemClock.elapsedRealtime()

            if (ageSignalsState != null && ageSignalsState.mRetryDeadline == 0L) {
                ageSignalsState.mRetryDeadline = timeNow + retryType.getCurrentWaitDurationMillis(ageSignalsState.mLastRetryCount)
            }

            val currentRemainingDurationMillis: Long = if (ageSignalsState == null) {
                retryType.getCurrentWaitDurationMillis(retryCount = null)
            } else {
                (ageSignalsState.mRetryDeadline - timeNow).coerceAtLeast(minimumValue = 0L)
            }

            mCountdownTimer = object : CountDownTimer(
                currentRemainingDurationMillis,
                retryType.waitDurationStepMillis
            ) {
                override fun onTick(millisUntilFinished: Long) {
                    retryBtn.text = String.format(
                        // guaranteed to be available on all devices, has no surprising special cases, and tends to be most efficient due to its frequency of use
                        // (https://developer.android.com/reference/java/util/Locale.html#default_locale)
                        locale = Locale.US,
                        format = "%s (%d)",
                        retryBtnText,
                        // add one so it never displays zero
                        TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished) + 1
                    )
                }

                override fun onFinish() {
                    retryBtn.text = retryBtnText
                    retryBtn.isEnabled = true
                    mCountdownTimer = null
                }
            }.start()
        }

        return dialog
    }

    override fun onDestroyView() {
        destroyTimer()
        super.onDestroyView()
    }

    private fun destroyTimer() {
        mCountdownTimer?.cancel()
        mCountdownTimer = null
    }

    private var mCountdownTimer: CountDownTimer? = null
}