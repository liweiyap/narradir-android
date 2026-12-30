package com.liweiyap.narradir.ui

import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager

object DialogHelper {
    fun showDialog(
        dialog: DialogFragment?,
        args: Bundle?,
        fragmentManager: FragmentManager?,
        tag: String?,
        canCancel: Boolean = false,
    ) {
        if (dialog == null || fragmentManager == null) {
            return
        }

        dialog.isCancelable = canCancel
        if (args != null) {
            dialog.arguments = args
        }
        dialog.show(fragmentManager, tag)
    }

    fun dismissDialog(
        fragmentManager: FragmentManager?,
        tag: String?,
    ) {
        fragmentManager?.findFragmentByTag(tag)?.let {
            // executes removal transaction immediately, in contrast to dismiss(), which simply schedules
            (it as DialogFragment).dismissNow()
        }
    }
}