package com.liweiyap.narradir

import leakcanary.LeakCanary
import shark.AndroidReferenceMatchers

class DebugNarradirApplication: NarradirApplication() {
    override fun onCreate() {
        super.onCreate()

        LeakCanary.config = LeakCanary.config.copy(
            referenceMatchers = AndroidReferenceMatchers.appDefaults + AndroidReferenceMatchers.instanceFieldLeak(
                className = "com.google.android.play.agesignals.zzi",
                fieldName = "zzc",
                description = "Google Play Age Signals SDK retains a destroyed Activity. " +
                    "See https://issuetracker.google.com/issues/574997082",
            )
        )
    }
}