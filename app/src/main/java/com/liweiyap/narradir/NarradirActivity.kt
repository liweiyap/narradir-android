package com.liweiyap.narradir

import android.os.Build
import android.os.Bundle
import androidx.activity.viewModels
import androidx.fragment.app.DialogFragment
import com.liweiyap.narradir.ui.DialogHelper
import com.liweiyap.narradir.ui.FullScreenActivity
import com.liweiyap.narradir.ui.age.ExitDialogFragment
import com.liweiyap.narradir.ui.age.PiratedDialogFragment
import com.liweiyap.narradir.ui.age.RetryCountdownDialogFragment
import com.liweiyap.narradir.ui.age.RetryInfiniteDialogFragment
import com.liweiyap.narradir.ui.age.UpdateDialogFragment
import com.liweiyap.narradir.ui.age.VerificationReqDialogFragment
import com.liweiyap.narradir.util.FeatureSwitch
import com.liweiyap.narradir.util.INarradirControl
import com.liweiyap.narradir.util.NarradirViewModel
import com.liweiyap.narradir.util.age.AgeSignalsManagerWrapper
import com.liweiyap.narradir.util.age.AgeSignalsDialogData
import com.liweiyap.narradir.util.age.AgeSignalsDialogType
import com.liweiyap.narradir.util.age.AgeSignalsStep
import com.liweiyap.narradir.util.audio.ClickSoundGenerator

class NarradirActivity: FullScreenActivity(), INarradirControl {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_narradir)

        mViewModel.mAgeSignalsState.mPendingDialog.observe(this) { dialogData ->
            showAgeSignalsDialog(data = dialogData)
        }

        mClickSoundGenerator = ClickSoundGenerator(this)

        if (FeatureSwitch.ARE_AGE_SIGNALS_ON) {
            mAgeSignalsManagerWrapper = AgeSignalsManagerWrapper(
                applicationContext = mViewModel.getApplication(),
                ageSignalsState = mViewModel.mAgeSignalsState,
                doHidePiratedDialog =  mViewModel.mDoHidePiratedDialog,
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        mClickSoundGenerator?.freeResources()
        mClickSoundGenerator = null

        mAgeSignalsManagerWrapper?.destroy()
        mAgeSignalsManagerWrapper = null
    }

    override fun onResume() {
        super.onResume()

        // Google Play Age Signals API does not provide a mechanism to cancel requests,
        // which e.g. haven't been completed before current Activity is suddenly destroyed.
        // We need to allow the in-flight request to finish after Activity recreation,
        // i.e. consider onResume() in conjunction with config changes. The following can occur:
        // 1. Activity A starts a request.
        // 2. Activity A is destroyed.
        // 3. The original request completes with some pending dialog type.
        // 4. The callback sets mInProgress = false and publishes pending dialog data.
        // 5. Activity B is created and displays the pending dialog.
        // 6. Activity B reaches onResume().
        //
        // test:
        // - exit -> background -> foreground
        // - verification req -> shared
        // - verification req -> background -> shared -> foreground
        // - verification req -> underage
        // - verification req -> background -> not underage -> foreground
        // - verification req -> retry
        // - verification req -> background -> retry -> foreground
        if (mAgeSignalsManagerWrapper != null &&
            // dialog can be dismissed whilst retry countdown timer is still active
            mViewModel.mAgeSignalsState.canRetry() &&
            // prevents a new request whilst a dialog is waiting to be displayed
            mViewModel.mAgeSignalsState.mPendingDialog.value == null &&
            // prevents a new request whilst a dialog is already displayed
            getExistingAgeSignalsDialog() == null
        ) {
            mAgeSignalsManagerWrapper!!.requestAgeSignals(activity = this, isRetryMax = false)
        }
    }

    override fun onResumeFragments() {
        super.onResumeFragments()

        // Retry presenting a pending dialog now that FragmentManager is ready to execute transactions
        // (e.g. after Activity recreation or returning from the background).
        onDialogDismissed()
    }

    override fun getViewModel(): NarradirViewModel {
        return mViewModel
    }

    override fun playClickSound() {
        mClickSoundGenerator?.playClickSound()
    }

    // useful in SecretHitlerCharacterSelectionFragment since popUpToInclusive is TRUE in nav_graph.xml
    // we don't really need it in AvalonCharacterSelectionFragment, but just putting it there too to make sure that app behaviour is consistent throughout
    override fun navigateAwayFromApp() {
        // https://developer.android.com/guide/components/activities/tasks-and-back-stack#back-press-behavior
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            moveTaskToBack(true)
        }
        else {
            finish()
        }
    }

    override fun retryAgeSignals(step: AgeSignalsStep?, isMax: Boolean) {
        // for testing
        val isTestingNewFakeResponse: Boolean = isTestingNewFakeAgeSignalsResponseOnRetry(isMax)
        val isRetryMax = isMax && !isTestingNewFakeResponse

        if (step == AgeSignalsStep.REQUEST_ACCESS) {
            mAgeSignalsManagerWrapper?.requestAgeSignals(activity = this, isRetryMax)
        }
        else if (step == AgeSignalsStep.CHECK_SHARED) {
            mAgeSignalsManagerWrapper?.checkSharedAgeSignals(isRetryMax)
        }
    }

    override fun onAgeSignalsVerificationNavigationFailed() {
        mAgeSignalsManagerWrapper?.handlePlayStoreNavigationFailure()
    }

    override fun onDialogDismissed() {
        // A pending dialog may have been deferred because another dialog was still showing.
        // Try presenting it again after the previous dialog has been dismissed.
        showAgeSignalsDialog(data = mViewModel.mAgeSignalsState.mPendingDialog.value)
    }

    // test:
    // - countdown type -> another countdown type
    // - countdown -> retry without countdown
    // - countdown -> exit
    // - countdown -> success
    private fun isTestingNewFakeAgeSignalsResponseOnRetry(isOldRetryMax: Boolean): Boolean {
        if (!BuildConfig.DEBUG) {
            return false
        }

        if ( !isOldRetryMax ||
             mAgeSignalsManagerWrapper == null ||
             mViewModel.mAgeSignalsState.isUseCaseUpdated() ) {
            return false
        }

        mViewModel.mAgeSignalsState.updateUseCase()
        mAgeSignalsManagerWrapper?.initAgeSignalsManager()
        return true
    }

    private fun showAgeSignalsDialog(data: AgeSignalsDialogData?) {
        if (data == null || !isSafeToShowAgeSignalsDialog()) {
            return
        }

        val dialog = when (data.mType) {
            AgeSignalsDialogType.EXIT -> ExitDialogFragment()
            AgeSignalsDialogType.PIRATED -> PiratedDialogFragment()
            AgeSignalsDialogType.RETRY_COUNTDOWN -> RetryCountdownDialogFragment()
            AgeSignalsDialogType.RETRY_INFINITE -> RetryInfiniteDialogFragment()
            AgeSignalsDialogType.UPDATE -> UpdateDialogFragment()
            AgeSignalsDialogType.VERIFICATION_REQ -> VerificationReqDialogFragment()
        }

        DialogHelper.showDialog(
            dialog,
            data.mArgs,
            supportFragmentManager,
            getString(R.string.age_signals_dialog_tag),
        )

        // Order is important -- DialogFragment.show() _schedules_ the transaction.
        mViewModel.mAgeSignalsState.clearPendingDialog()
    }

    private fun isSafeToShowAgeSignalsDialog(): Boolean {
        // FragmentManager cannot safely execute transactions after state has been saved (throws IllegalStateException).
        return !supportFragmentManager.isStateSaved &&
            // Avoid displaying a duplicate dialog.
            // If pending, keep the dialog so that it can be presented later.
            (getExistingAgeSignalsDialog()?.dialog?.isShowing != true)
    }

    private fun getExistingAgeSignalsDialog(): DialogFragment? {
        return DialogHelper.getExistingDialog(
            fragmentManager = supportFragmentManager,
            tag = getString(R.string.age_signals_dialog_tag),
        )
    }

    private var mClickSoundGenerator: ClickSoundGenerator? = null
    private val mViewModel: NarradirViewModel by viewModels()
    private var mAgeSignalsManagerWrapper: AgeSignalsManagerWrapper? = null
}