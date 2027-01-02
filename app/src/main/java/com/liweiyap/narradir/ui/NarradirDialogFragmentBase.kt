package com.liweiyap.narradir.ui

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AlertDialog
import androidx.core.net.toUri
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.liweiyap.narradir.util.INarradirControl
import com.liweiyap.narradir.util.NarradirViewModel
import com.liweiyap.narradir.util.SafeNavigator
import com.liweiyap.narradir.util.Scheduler

abstract class NarradirDialogFragmentBase: DialogFragment() {
    override fun onAttach(context: Context) {
        super.onAttach(context)

        if (context !is INarradirControl) {
            throw RuntimeException(
                "NarradirDialogFragmentBase::onAttach(): " +
                    "Programming error: Context is not INarradirControl.")
        }

        mNarradirControl = context
    }

    override fun onDetach() {
        super.onDetach()
        mNarradirControl = null
    }

    override fun onStart() {
        super.onStart()
        // DialogFragment.onStart() calls mDialog.show().
        // (see: https://android.googlesource.com/platform/frameworks/base/+/master/core/java/android/app/DialogFragment.java)
        // Thus, at this point, the AlertDialog buttons have already been created.

        (dialog as? AlertDialog)?.let {
            DialogHelper.applyActionButtonTextColors(requireContext(), it)
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)

        // Defer the callback so that FragmentManager can process the dialog's
        // dismissal transaction before attempting to show another dialog.
        // Relevant e.g. for action button presses showing a new dialog.
        Scheduler.post {
            mNarradirControl?.onDialogDismissed()
        }
    }

    protected fun navigateToPlayStoreListing() {
        val packageName: String = requireContext().packageName
        val storeListingUri: Uri = "https://play.google.com/store/apps/details?id=$packageName".toUri()

        val appIntent = Intent(Intent.ACTION_VIEW, storeListingUri).apply {
            // skip app chooser and go directly to play store
            setPackage("com.android.vending")
        }

        if (!SafeNavigator.navigateWithResult { startActivity(appIntent) }) {
            val browserIntent = Intent(Intent.ACTION_VIEW, storeListingUri)
            SafeNavigator.navigateWithResult { startActivity(browserIntent) }
        }
    }

    protected var mNarradirControl: INarradirControl? = null
        private set

    protected val viewModel: NarradirViewModel by activityViewModels()
}