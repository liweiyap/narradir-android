package com.liweiyap.narradir

import android.os.Build
import android.os.Bundle

import com.liweiyap.narradir.ui.FullScreenActivity
import com.liweiyap.narradir.util.INarradirControl
import com.liweiyap.narradir.util.NarradirViewModel
import com.liweiyap.narradir.util.age.AgeSignalsManagerWrapper
import com.liweiyap.narradir.util.age.AgeSignalsStep
import com.liweiyap.narradir.util.audio.ClickSoundGenerator

class NarradirActivity: FullScreenActivity(), INarradirControl {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_narradir)

        mViewModel = NarradirViewModel(this, getSharedPreferences(getString(R.string.shared_preferences_key), MODE_PRIVATE))
        mClickSoundGenerator = ClickSoundGenerator(this)
        mAgeSignalsManagerWrapper = AgeSignalsManagerWrapper(applicationContext, this)
    }

    override fun onDestroy() {
        super.onDestroy()

        mClickSoundGenerator?.freeResources()
        mClickSoundGenerator = null

        mViewModel?.destroy()
        mViewModel = null

        mAgeSignalsManagerWrapper?.destroy()
        mAgeSignalsManagerWrapper = null
    }

    override fun onResume() {
        super.onResume()

        // test:
        // - exit -> background -> foreground
        // - verification req -> shared
        // - verification req -> background -> shared -> foreground
        // - verification req -> underage
        // - verification req -> background -> not underage -> foreground
        // - verification req -> retry
        // - verification req -> background -> retry -> foreground
        if (mAgeSignalsManagerWrapper != null && !mAgeSignalsManagerWrapper!!.isShowingCountdown()) {
            mAgeSignalsManagerWrapper!!.requestAgeSignals(doIgnoreOldDialog = false, isRetryMax = false)
        }
    }

    override fun getViewModel(): NarradirViewModel? {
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
        val doIgnoreOldDialog = true

        // for testing
        val isTestingNewFakeResponse: Boolean = isTestingNewFakeAgeSignalsResponseOnRetry(isMax)
        val isRetryMax = isMax && !isTestingNewFakeResponse

        if (step == AgeSignalsStep.REQUEST_ACCESS) {
            mAgeSignalsManagerWrapper?.requestAgeSignals(doIgnoreOldDialog, isRetryMax)
        }
        else if (step == AgeSignalsStep.CHECK_SHARED) {
            mAgeSignalsManagerWrapper?.checkSharedAgeSignals(doIgnoreOldDialog, isRetryMax)
        }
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
             mAgeSignalsManagerWrapper!!.isUseCaseUpdated() ) {
            return false
        }

        mAgeSignalsManagerWrapper?.updateUseCase()
        mAgeSignalsManagerWrapper?.initAgeSignalsManager()
        return true
    }

    private var mClickSoundGenerator: ClickSoundGenerator? = null
    private var mViewModel: NarradirViewModel? = null
    private var mAgeSignalsManagerWrapper: AgeSignalsManagerWrapper? = null
}