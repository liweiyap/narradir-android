package com.liweiyap.narradir.util.age

import android.os.SystemClock
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class AgeSignalsState {
    var mInProgress: Boolean = false
    var mIsResolved: Boolean = false
    val mPendingDialog: LiveData<AgeSignalsDialogData?>
        get() = mPendingDialogLiveData

    var mLastRetryableWithCountdown: AgeSignalsRetryableWithCountdown? = null
    var mLastRetryCount: Int = 0
    var mRetryDeadline: Long = 0L

    var mUseCase: AgeSignalsUseCase = AgeSignalsUseCase.RELEASE
    val mNewUseCase: AgeSignalsUseCase = AgeSignalsUseCase.RELEASE

    private val mPendingDialogLiveData = MutableLiveData<AgeSignalsDialogData?>(null)

    fun setPendingDialog(data: AgeSignalsDialogData) {
        mPendingDialogLiveData.value = data
    }

    fun clearPendingDialog() {
        mPendingDialogLiveData.value = null
    }

    fun canRetry(): Boolean {
        return mRetryDeadline <= SystemClock.elapsedRealtime()
    }

    fun isUseCaseUpdated(): Boolean {
        return (mUseCase == mNewUseCase)
    }

    fun updateUseCase() {
        mUseCase = mNewUseCase
    }
}