package com.liweiyap.narradir.util.age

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

    fun setPendingDialog(data: AgeSignalsDialogData) {
        mPendingDialogLiveData.value = data
    }

    fun clearPendingDialog() {
        mPendingDialogLiveData.value = null
    }

    private val mPendingDialogLiveData = MutableLiveData<AgeSignalsDialogData?>(null)
}