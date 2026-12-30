package com.liweiyap.narradir.ui.age

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.liweiyap.narradir.R
import com.liweiyap.narradir.ui.NarradirDialogFragmentBase

class PiratedDialogFragment: NarradirDialogFragmentBase() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val body = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_fragment_pirated_layout_body, null)
        mCheckbox = body.findViewById(R.id.dialogCheckbox)

        val checkboxLabel: TextView = body.findViewById(R.id.dialogCheckboxLabel)
        checkboxLabel.setOnClickListener {
            if (mCheckbox != null) {
                mCheckbox!!.isChecked = !mCheckbox!!.isChecked
            }
        }

        val message: TextView = body.findViewById(R.id.dialogMessage)
        val legalNote: String = getString(R.string.play_signals_legal_note)
        message.text = getString(R.string.app_not_owned_dialog_msg, legalNote)

        val dialog = AlertDialog.Builder(requireActivity())
            .setIcon(R.drawable.ic_dialog_warning)
            .setTitle(getString(R.string.app_not_owned_dialog_title))
            .setView(body)
            .setPositiveButton(R.string.positive_button_text) { _, _ ->
                mNarradirControl?.playClickSound()
                updateHideState()
                // dialog auto-dismissed
            }
            .setNeutralButton(getString(R.string.playstore_link_button_text)) { _, _ ->
                mNarradirControl?.playClickSound()

                // any unexpected cases should have been handled before this dialog is shown, e.g.
                // no play store installed: @see com.liweiyap.narradir.util.age.AgeSignalsUseCase.DEBUG_PLAY_STORE_NOT_FOUND
                // no internet connection (?): @see com.liweiyap.narradir.util.age.AgeSignalsUseCase.DEBUG_NETWORK_ERROR
                navigateToPlayStoreListing()
                // dialog auto-dismissed
            }
            .create()
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mCheckbox = null
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        updateHideState()
    }

    private fun updateHideState() {
        if (mCheckbox != null) {
            viewModel?.mDoHidePiratedDialog = mCheckbox!!.isChecked
        }
    }

    private var mCheckbox: CheckBox? = null
}