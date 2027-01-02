package com.liweiyap.narradir.util.age

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import com.google.android.play.agesignals.AgeSignalsAccessRequest
import com.google.android.play.agesignals.AgeSignalsAccessResult
import com.google.android.play.agesignals.AgeSignalsException
import com.google.android.play.agesignals.AgeSignalsManager
import com.google.android.play.agesignals.AgeSignalsManagerFactory
import com.google.android.play.agesignals.AgeSignalsRequest
import com.google.android.play.agesignals.AgeSignalsResult
import com.google.android.play.agesignals.model.AgeSignalsErrorCode
import com.google.android.play.agesignals.model.AgeSignalsStatus
import com.google.android.play.agesignals.testing.FakeAgeSignalsManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import com.liweiyap.narradir.R

class AgeSignalsManagerWrapper(
    applicationContext: Context,
    ageSignalsState: AgeSignalsState,
    doHidePiratedDialog: Boolean
) {
    private var mAgeSignalsManager: AgeSignalsManager? = null
    private var mRequest: AgeSignalsRequest? = null

    private var mUseCase: AgeSignalsUseCase = AgeSignalsUseCase.RELEASE
    private val mNewUseCase: AgeSignalsUseCase = AgeSignalsUseCase.RELEASE

    private val mAgeSignalsState: AgeSignalsState = ageSignalsState
    private val mDoHidePiratedDialog: Boolean = doHidePiratedDialog
    private val mContext: Context = applicationContext

    init {
        initAgeSignalsManager()
        mRequest = AgeSignalsRequest.builder().build()
    }

    fun destroy() {
        // If a request is running, we preserve the resources needed by its asynchronous callbacks.
        // The old wrapper instance can finish its work without needing the old Activity.
        if (mAgeSignalsState.mInProgress) {
            return
        }

        mAgeSignalsManager = null
        mRequest = null
    }

    fun initAgeSignalsManager() {
        if (mUseCase == AgeSignalsUseCase.RELEASE) {
            mAgeSignalsManager = AgeSignalsManagerFactory.create(mContext)
        }
        else {
            val fake = FakeAgeSignalsManager()

            val result = AgeSignalsAccessResult.builder()
                .setAgeSignalsStatus(mUseCase.getStatus())
                .build()
            fake.setNextAgeSignalsAccessResult(result)

            val user = AgeSignalsResult.builder()
                .setAgeLower(mUseCase.getAgeLower())
                .build()
            fake.setNextAgeSignalsResult(user)

            val errorCode: Int = mUseCase.getExceptionCode()
            if (errorCode != AgeSignalsErrorCode.NO_ERROR) {
                val error = AgeSignalsException(errorCode)
                fake.setNextRequestAgeSignalsAccessException(error)
                fake.setNextAgeSignalsException(error)
            }

            // for testing: wrap the FakeAgeSignalsManager in a DelayedFakeAgeSignalsManager
            mAgeSignalsManager = fake
        }
    }

    fun isUseCaseUpdated(): Boolean {
        return (mUseCase == mNewUseCase)
    }

    fun updateUseCase() {
        mUseCase = mNewUseCase
    }

    fun requestAgeSignals(activity: FragmentActivity, isRetryMax: Boolean) {
        if (mAgeSignalsManager == null || mAgeSignalsState.mIsResolved || mAgeSignalsState.mInProgress) {
            return
        }

        mAgeSignalsState.mInProgress = true

        // Bug in Age Signals SDK causing memory leak.
        // Age Signals SDK may retain a strong reference to the Activity passed through
        // AgeSignalsAccessRequest.setActivity(), even after the request completes.
        // We see this with AgeSignalsManager, but not with FakeAgeSignalsManager,
        // i.e. with AgeSignalsUseCase.RELEASE, which in development mode ends up with
        // AgeSignalsErrorCode.APP_NOT_OWNED.
        // See: https://issuetracker.google.com/u/1/issues/574997082
        // To reproduce: navigate from app to developer options in device settings,
        // switch from LtR to RtL (Linksläufiges Layout erzwingen), and then navigate back to app.
        // Or simply switch between light and dark mode.
        val accessRequest = AgeSignalsAccessRequest.builder()
            .setActivity(activity)
            .build()

        mAgeSignalsManager!!.requestAgeSignalsAccess(accessRequest)
            .addOnSuccessListener { result ->
                // For eligible users in US states with laws requiring app stores to provide verified
                // age information to developers, the in-app prompt is not triggered.
                // Instead, users will be asked to verify or set up supervision when they visit the Play Store app.
                // Use the value of ageSignalsStatus to determine the verification status:
                //  - If the user has completed age verification or parental supervision is active,
                //    the value of ageSignalsStatus is SHARED.
                //  - If the user has not yet verified their age or set up supervision, the value of
                //    ageSignalsStatus is VERIFICATION_REQUIRED.
                //
                // For users in other regions where age sharing is based on the user's or parent's choice:
                //  - If the user's setting is Ask before sharing, the in-app prompt is shown.
                //    If the user agrees to share their age, the value of ageSignalsStatus is SHARED;
                //    otherwise, NOT_SHARED.
                //  - If the user's setting is Always Share, the in-app prompt is not shown,
                //    and the value of ageSignalsStatus is SHARED.
                //  - If the user's setting is Never Share, the in-app prompt is not shown,
                //    and the value of ageSignalsStatus is NOT_SHARED.
                //  - For supervised users, parents can choose to share the age for their child in Family Link app settings.
                //    If the parents choose to share the age the value of ageSignalsStatus will be SHARED
                //    otherwise it will be NOT_SHARED.
                val status: Int? = result.ageSignalsStatus()
                when (status) {
                    AgeSignalsStatus.SHARED -> {
                        // Call checkAgeSignals()
                        // If the user (or parent) has decided to share the age signals, or is in an eligible auto-share region,
                        // then you receive age signals as part of the API response, and you can decide how to handle the response
                        checkSharedAgeSignals(isRetryMax)
                    }
                    AgeSignalsStatus.NOT_SHARED -> {
                        // Your app won't get age signals in the API response.
                        // (user didn't share age range, parent rejected the request, or not eligible).
                        // Fallback to default behaviour.
                        mAgeSignalsState.mInProgress = false
                        mAgeSignalsState.mIsResolved = true
                    }
                    AgeSignalsStatus.VERIFICATION_REQUIRED -> {
                        // The user's age is unknown and the user is in an applicable jurisdiction or region
                        // where age verification and age signals sharing is mandatory.
                        // To obtain an age signal from Google Play in these regions, ask the user to
                        // visit the Play Store to resolve their status.
                        mAgeSignalsState.mInProgress = false
                        setPendingDialog(type = AgeSignalsDialogType.VERIFICATION_REQ, args = null)
                    }
                    else -> {
                        mAgeSignalsState.mInProgress = false
                        mAgeSignalsState.mIsResolved = true
                    }
                }
            }
            .addOnFailureListener { e ->
                // Handle API/Play Store connection and system errors
                handleFailure(e, AgeSignalsStep.REQUEST_ACCESS, isRetryMax)
            }
    }

    fun checkSharedAgeSignals(isRetryMax: Boolean) {
        if (mRequest == null || mAgeSignalsManager == null) {
            mAgeSignalsState.mInProgress = false
            return
        }

        mAgeSignalsState.mInProgress = true

        mAgeSignalsManager!!
            .checkAgeSignals(mRequest!!)
            .addOnSuccessListener { result ->
                mAgeSignalsState.mInProgress = false
                mAgeSignalsState.mIsResolved = true

                val lower: Int? = result.ageLower()
                // null if ageSignalsStatus is NOT_SHARED or VERIFICATION_REQUIRED,
                // but in the first place, we checkAgeSignals() only if ageSignalsStatus is SHARED.
                if (lower != null && lower < 13) {
                    val args = Bundle()
                    args.putString(
                        mContext.getString(R.string.dialog_title_key),
                        mContext.getString(R.string.underage_dialog_title))
                    args.putString(
                        mContext.getString(R.string.dialog_msg_key),
                        mContext.getString(R.string.underage_dialog_msg))

                    setPendingDialog(type = AgeSignalsDialogType.EXIT, args = args)
                }
            }
            .addOnFailureListener { e ->
                // Handle API/Play Store connection and system errors
                handleFailure(e, AgeSignalsStep.CHECK_SHARED, isRetryMax)
            }
    }

    private fun handleFailure(e: Exception, step: AgeSignalsStep, isRetryMax: Boolean) {
        if (e !is AgeSignalsException) {
            mAgeSignalsState.mInProgress = false
            mAgeSignalsState.mIsResolved = true
            return
        }

        mAgeSignalsState.mInProgress = false

        when (e.errorCode) {
            /* retryable */
            AgeSignalsErrorCode.API_NOT_AVAILABLE,
            AgeSignalsErrorCode.PLAY_STORE_NOT_FOUND,
            AgeSignalsErrorCode.NETWORK_ERROR,
            AgeSignalsErrorCode.PLAY_SERVICES_NOT_FOUND,
            AgeSignalsErrorCode.PLAY_STORE_VERSION_OUTDATED,
            AgeSignalsErrorCode.PLAY_SERVICES_VERSION_OUTDATED -> {
                val args = Bundle()
                args.putString(
                    mContext.getString(R.string.dialog_title_key),
                    getDialogTitleFromAgeSignalsErrorCode(e.errorCode))
                args.putString(
                    mContext.getString(R.string.dialog_msg_key),
                    getDialogMessageFromAgeSignalsErrorCode(e.errorCode))
                args.putSerializable(
                    mContext.getString(R.string.age_signals_step_enum_key),
                    step)

                setPendingDialog(type = AgeSignalsDialogType.RETRY_INFINITE, args = args)

                // if testing:
                // updateUseCase()
                // initAgeSignalsManager()
            }
            AgeSignalsErrorCode.CANNOT_BIND_TO_SERVICE,
            AgeSignalsErrorCode.CLIENT_TRANSIENT_ERROR,
            AgeSignalsErrorCode.INTERNAL_ERROR -> {
                val title: String? = if (isRetryMax)
                    mContext.getString(R.string.max_retries_exceeded_dialog_title)
                else
                    getDialogTitleFromAgeSignalsErrorCode(e.errorCode)

                val message: String? = if (isRetryMax)
                    mContext.getString(R.string.max_retries_exceeded_dialog_msg)
                else
                    getDialogMessageFromAgeSignalsErrorCode(e.errorCode)

                val args = Bundle()
                args.putString(
                    mContext.getString(R.string.dialog_title_key),
                    title)
                args.putString(
                    mContext.getString(R.string.dialog_msg_key),
                    message)

                if (isRetryMax) {
                    mAgeSignalsState.mIsResolved = true
                }
                else {
                    args.putSerializable(
                        mContext.getString(R.string.age_signals_step_enum_key),
                        step)

                    args.putSerializable(
                        mContext.getString(R.string.age_signals_retryable_with_countdown_enum_key),
                        getRetryableWithCountdownFromAgeSignalsErrorCode(e.errorCode)
                    )
                }

                setPendingDialog(type = if (isRetryMax) AgeSignalsDialogType.EXIT else AgeSignalsDialogType.RETRY_COUNTDOWN, args = args)
            }
            /* non-retryable */
            AgeSignalsErrorCode.SDK_VERSION_OUTDATED -> {
                mAgeSignalsState.mIsResolved = true

                AppUpdateManagerFactory.create(mContext).appUpdateInfo
                    // Google Play's Task API is asynchronous
                    .addOnSuccessListener { info ->
                        if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                            setPendingDialog(type = AgeSignalsDialogType.UPDATE, args = null)
                        }
                    }
                    // types of exceptions found here:
                    // https://developer.android.com/reference/com/google/android/play/core/install/model/InstallErrorCode
                    // .addOnFailureListener {}
            }
            AgeSignalsErrorCode.APP_NOT_OWNED -> {
                mAgeSignalsState.mIsResolved = true

                if (!mDoHidePiratedDialog) {
                    setPendingDialog(type = AgeSignalsDialogType.PIRATED, args = null)
                }
            }
            // AgeSignalsErrorCode.DEVICE_NOT_SUPPORTED
            else -> {
                mAgeSignalsState.mIsResolved = true
            }
        }
    }

    fun handlePlayStoreNavigationFailure() {
        mAgeSignalsState.mInProgress = false
        mAgeSignalsState.mIsResolved = true

        val args = Bundle()
        args.putString(
            mContext.getString(R.string.dialog_title_key),
            mContext.getString(R.string.playstore_not_found_dialog_title))
        args.putString(
            mContext.getString(R.string.dialog_msg_key),
            mContext.getString(R.string.playstore_not_found_dialog_msg_short))

        setPendingDialog(type = AgeSignalsDialogType.EXIT, args = args)
    }

    private fun setPendingDialog(type: AgeSignalsDialogType, args: Bundle? = null) {
        mAgeSignalsState.setPendingDialog(AgeSignalsDialogData(mType = type, mArgs = args))
    }

    private fun getDialogTitleFromAgeSignalsErrorCode(errorCode: Int): String? {
        return when (errorCode) {
            AgeSignalsErrorCode.API_NOT_AVAILABLE -> mContext.getString(R.string.api_not_available_dialog_title)
            AgeSignalsErrorCode.PLAY_STORE_NOT_FOUND -> mContext.getString(R.string.playstore_not_found_dialog_title)
            AgeSignalsErrorCode.NETWORK_ERROR -> mContext.getString(R.string.network_error_dialog_title)
            AgeSignalsErrorCode.PLAY_SERVICES_NOT_FOUND -> mContext.getString(R.string.playsvcs_not_found_dialog_title)
            AgeSignalsErrorCode.CANNOT_BIND_TO_SERVICE -> mContext.getString(R.string.cannot_bind_to_svc_dialog_title)
            AgeSignalsErrorCode.PLAY_STORE_VERSION_OUTDATED -> mContext.getString(R.string.playstore_outdated_dialog_title)
            AgeSignalsErrorCode.PLAY_SERVICES_VERSION_OUTDATED -> mContext.getString(R.string.playsvcs_outdated_dialog_title)
            AgeSignalsErrorCode.CLIENT_TRANSIENT_ERROR -> mContext.getString(R.string.client_transient_error_dialog_title)
            AgeSignalsErrorCode.INTERNAL_ERROR -> mContext.getString(R.string.internal_error_dialog_title)
            else -> null
        }
    }

    private fun getDialogMessageFromAgeSignalsErrorCode(errorCode: Int): String? {
        val legalNote: String = mContext.getString(R.string.play_signals_legal_note)
        return when (errorCode) {
            AgeSignalsErrorCode.API_NOT_AVAILABLE -> mContext.getString(R.string.api_not_available_dialog_msg, legalNote)
            AgeSignalsErrorCode.PLAY_STORE_NOT_FOUND -> mContext.getString(R.string.playstore_not_found_dialog_msg, legalNote)
            AgeSignalsErrorCode.NETWORK_ERROR -> mContext.getString(R.string.network_error_dialog_msg, legalNote)
            AgeSignalsErrorCode.PLAY_SERVICES_NOT_FOUND -> mContext.getString(R.string.playsvcs_not_found_dialog_msg, legalNote)
            AgeSignalsErrorCode.CANNOT_BIND_TO_SERVICE -> mContext.getString(R.string.cannot_bind_to_svc_dialog_msg, legalNote)
            AgeSignalsErrorCode.PLAY_STORE_VERSION_OUTDATED -> mContext.getString(R.string.playstore_outdated_dialog_msg, legalNote)
            AgeSignalsErrorCode.PLAY_SERVICES_VERSION_OUTDATED -> mContext.getString(R.string.playsvcs_outdated_dialog_msg, legalNote)
            AgeSignalsErrorCode.CLIENT_TRANSIENT_ERROR -> mContext.getString(R.string.client_transient_error_dialog_msg, legalNote)
            AgeSignalsErrorCode.INTERNAL_ERROR -> mContext.getString(R.string.internal_error_dialog_msg, legalNote)
            else -> null
        }
    }

    private fun getRetryableWithCountdownFromAgeSignalsErrorCode(errorCode: Int): AgeSignalsRetryableWithCountdown? {
        return when (errorCode) {
            AgeSignalsErrorCode.CANNOT_BIND_TO_SERVICE -> AgeSignalsRetryableWithCountdown.CANNOT_BIND_TO_SERVICE
            AgeSignalsErrorCode.CLIENT_TRANSIENT_ERROR -> AgeSignalsRetryableWithCountdown.CLIENT_TRANSIENT_ERROR
            AgeSignalsErrorCode.INTERNAL_ERROR -> AgeSignalsRetryableWithCountdown.INTERNAL_ERROR
            else -> null
        }
    }
}