package com.liweiyap.narradir.util

object FeatureSwitch {
    /**
     * TODO: Switch ON when Age Signals SDK no longer leaks memory during Activity recreation (only applicable to AgeSignalsUseCase.RELEASE)
     * @see com.liweiyap.narradir.DebugNarradirApplication
     * @see com.liweiyap.narradir.util.age.AgeSignalsUseCase.RELEASE
     */
    const val ARE_AGE_SIGNALS_ON: Boolean = false
}