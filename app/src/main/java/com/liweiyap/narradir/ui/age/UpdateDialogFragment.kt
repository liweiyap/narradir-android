package com.liweiyap.narradir.ui.age

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import com.liweiyap.narradir.R
import com.liweiyap.narradir.ui.NarradirDialogFragmentBase

class UpdateDialogFragment: NarradirDialogFragmentBase(doAutoDismissOnPause = false) {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val legalNote: String = getString(R.string.play_signals_legal_note)

        val dialog = AlertDialog.Builder(requireActivity())
            .setIcon(R.drawable.ic_dialog_warning)
            .setTitle(getString(R.string.sdk_version_outdated_dialog_title))
            .setMessage(getString(R.string.sdk_version_outdated_dialog_msg, legalNote))
            .setPositiveButton(getString(R.string.playstore_link_button_text)) { _, _ ->
                mNarradirControl?.playClickSound()

                // any unexpected cases should have been handled before this dialog is shown, e.g.
                // no play store installed: @see com.liweiyap.narradir.util.age.AgeSignalsUseCase.DEBUG_PLAY_STORE_NOT_FOUND
                // no internet connection (?): @see com.liweiyap.narradir.util.age.AgeSignalsUseCase.DEBUG_NETWORK_ERROR
                navigateToPlayStoreListing()
            }
            .create()
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }
}