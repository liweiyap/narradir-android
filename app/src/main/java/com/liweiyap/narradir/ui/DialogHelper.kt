package com.liweiyap.narradir.ui

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.liweiyap.narradir.R

object DialogHelper {
    private val ACTION_BUTTONS: IntArray = intArrayOf(
        AlertDialog.BUTTON_POSITIVE,
        AlertDialog.BUTTON_NEGATIVE,
        AlertDialog.BUTTON_NEUTRAL,
    )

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

    fun getExistingDialog(fragmentManager: FragmentManager?, tag: String?): DialogFragment? {
        return fragmentManager?.findFragmentByTag(tag) as? DialogFragment
    }

    /**
     * Quick and dirty way to change button text colour without messing with font, ripple pattern, background colour, etc.
     * (easier than XML)
     */
    fun applyActionButtonTextColors(context: Context?, dialog: AlertDialog?) {
        context?.let {
            val colors = ContextCompat.getColorStateList(context, R.color.dialog_action_button_text_color)

            for (action in ACTION_BUTTONS) {
                dialog?.getButton(action)?.setTextColor(colors)
            }
        }
    }
}