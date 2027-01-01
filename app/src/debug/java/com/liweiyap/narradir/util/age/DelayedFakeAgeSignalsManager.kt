package com.liweiyap.narradir.util.age

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.android.play.agesignals.AgeSignalsAccessRequest
import com.google.android.play.agesignals.AgeSignalsAccessResult
import com.google.android.play.agesignals.AgeSignalsManager
import com.liweiyap.narradir.util.Scheduler

internal class DelayedFakeAgeSignalsManager(
    private val mDelegate: AgeSignalsManager,
    // Artificial delay retains activity through access request, which can be reported by LeakCanary.
    // To get rid of LeakCanary report, e.g. shorten the delay to 2 seconds.
    private val mDelayMillis: Long = 10000L,
): AgeSignalsManager by mDelegate {
    override fun requestAgeSignalsAccess(
        request: AgeSignalsAccessRequest,
    ): Task<AgeSignalsAccessResult> {
        val taskCompletionSource = TaskCompletionSource<AgeSignalsAccessResult>()

        mDelegate.requestAgeSignalsAccess(request)
            .addOnSuccessListener { result ->
                Scheduler.postDelayed(runnable = {
                    taskCompletionSource.setResult(result)
                }, delayMillis = mDelayMillis)
            }
            .addOnFailureListener { exception ->
                Scheduler.postDelayed(runnable = {
                    taskCompletionSource.setException(exception)
                }, delayMillis = mDelayMillis)
            }

        return taskCompletionSource.task
    }
}