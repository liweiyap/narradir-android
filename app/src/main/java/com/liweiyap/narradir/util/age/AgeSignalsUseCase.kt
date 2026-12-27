package com.liweiyap.narradir.util.age

import com.google.android.play.agesignals.model.AgeSignalsErrorCode
import com.google.android.play.agesignals.model.AgeSignalsStatus

enum class AgeSignalsUseCase {
    RELEASE,
    DEBUG_SHARED,
    DEBUG_SHARED_UNDERAGE,
    DEBUG_NOT_SHARED,
    DEBUG_VERIFICATION_REQUIRED,
    DEBUG_API_NOT_AVAILABLE,
    DEBUG_PLAY_STORE_NOT_FOUND,
    DEBUG_NETWORK_ERROR,
    DEBUG_PLAY_SERVICES_NOT_FOUND,
    DEBUG_CANNOT_BIND_TO_SERVICE,
    DEBUG_PLAY_STORE_VERSION_OUTDATED,
    DEBUG_PLAY_SERVICES_VERSION_OUTDATED,
    DEBUG_CLIENT_TRANSIENT_ERROR,
    DEBUG_APP_NOT_OWNED,
    DEBUG_SDK_VERSION_OUTDATED,
    DEBUG_DEVICE_NOT_SUPPORTED,
    DEBUG_INTERNAL_ERROR;

    fun getStatus(): Int {
        return when (this) {
            DEBUG_SHARED, DEBUG_SHARED_UNDERAGE -> AgeSignalsStatus.SHARED
            DEBUG_NOT_SHARED -> AgeSignalsStatus.NOT_SHARED
            DEBUG_VERIFICATION_REQUIRED -> AgeSignalsStatus.VERIFICATION_REQUIRED
            else -> AgeSignalsStatus.SHARED
        }
    }

    fun getExceptionCode(): Int {
        return when (this) {
            DEBUG_API_NOT_AVAILABLE -> AgeSignalsErrorCode.API_NOT_AVAILABLE
            DEBUG_PLAY_STORE_NOT_FOUND -> AgeSignalsErrorCode.PLAY_STORE_NOT_FOUND
            DEBUG_NETWORK_ERROR -> AgeSignalsErrorCode.NETWORK_ERROR
            DEBUG_PLAY_SERVICES_NOT_FOUND -> AgeSignalsErrorCode.PLAY_SERVICES_NOT_FOUND
            DEBUG_CANNOT_BIND_TO_SERVICE -> AgeSignalsErrorCode.CANNOT_BIND_TO_SERVICE
            DEBUG_PLAY_STORE_VERSION_OUTDATED -> AgeSignalsErrorCode.PLAY_STORE_VERSION_OUTDATED
            DEBUG_PLAY_SERVICES_VERSION_OUTDATED -> AgeSignalsErrorCode.PLAY_SERVICES_VERSION_OUTDATED
            DEBUG_CLIENT_TRANSIENT_ERROR -> AgeSignalsErrorCode.CLIENT_TRANSIENT_ERROR
            DEBUG_APP_NOT_OWNED -> AgeSignalsErrorCode.APP_NOT_OWNED
            DEBUG_SDK_VERSION_OUTDATED -> AgeSignalsErrorCode.SDK_VERSION_OUTDATED
            DEBUG_DEVICE_NOT_SUPPORTED -> AgeSignalsErrorCode.DEVICE_NOT_SUPPORTED
            DEBUG_INTERNAL_ERROR -> AgeSignalsErrorCode.INTERNAL_ERROR
            else -> AgeSignalsErrorCode.NO_ERROR
        }
    }

    fun getAgeLower(): Int {
        return if (this == DEBUG_SHARED_UNDERAGE) 12 else 13
    }
}