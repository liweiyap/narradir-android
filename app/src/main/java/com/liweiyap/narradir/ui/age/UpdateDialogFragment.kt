package com.liweiyap.narradir.ui.age

import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.net.toUri
import com.liweiyap.narradir.R
import com.liweiyap.narradir.ui.NarradirDialogFragmentBase
import com.liweiyap.narradir.util.SafeNavigator

class UpdateDialogFragment: NarradirDialogFragmentBase(doAutoDismissOnPause = false) {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val legalNote: String = getString(R.string.play_signals_legal_note)

        val dialog = AlertDialog.Builder(requireActivity())
            .setIcon(R.drawable.ic_dialog_warning)
            .setTitle(getString(R.string.sdk_version_outdated_dialog_title))
            .setMessage(getString(R.string.sdk_version_outdated_dialog_msg, legalNote))
            .setPositiveButton(getString(R.string.playstore_link_button_text)) { _, _ ->
                mNarradirControl?.playClickSound()
                navigateToPlayStoreListing()
                // dialog auto-dismissed
            }
            .create()
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }

    private fun navigateToPlayStoreListing() {
        val packageName = requireContext().packageName
        val storeListingUri: Uri = "https://play.google.com/store/apps/details?id=$packageName".toUri()

        val appIntent = Intent(Intent.ACTION_VIEW, storeListingUri).apply {
            // skip app chooser and go directly to play store
            setPackage("com.android.vending")
        }

        // any unexpected cases should have been handled before this dialog is shown, e.g.
        // no play store installed: @see com.liweiyap.narradir.util.age.AgeSignalsUseCase.DEBUG_PLAY_STORE_NOT_FOUND
        // no internet connection (?): @see com.liweiyap.narradir.util.age.AgeSignalsUseCase.DEBUG_NETWORK_ERROR
        if (!SafeNavigator.navigateWithResult { startActivity(appIntent) }) {
            val browserIntent = Intent(Intent.ACTION_VIEW, storeListingUri)
            SafeNavigator.navigateWithResult { startActivity(browserIntent) }
        }
    }
}