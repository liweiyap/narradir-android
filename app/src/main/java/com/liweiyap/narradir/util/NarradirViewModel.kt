package com.liweiyap.narradir.util

import android.content.Context
import android.content.SharedPreferences

import androidx.core.content.edit

import com.liweiyap.narradir.R
import com.liweiyap.narradir.avalon.AvalonCharacterName
import com.liweiyap.narradir.secrethitler.SecretHitlerCharacterName
import com.liweiyap.narradir.util.age.AgeSignalsRetryableWithCountdown

class NarradirViewModel(context: Context, sharedPref: SharedPreferences) {
    var mPauseDurationInMilliSecs: Long = 5000L
    var mBackgroundSoundVolume: Float = 1F
    var mNarrationVolume: Float = 1F
    var mBackgroundSoundName: String
    var mDoHideBackgroundSoundHint: Boolean = false

    var mAvalonExpectedGoodTotal: Int = AvalonCharacterName.getDefaultNumberOfGoodCharacters()
    var mAvalonExpectedEvilTotal: Int = AvalonCharacterName.getDefaultNumberOfEvilCharacters()
    var mIsMerlinChecked: Boolean = true
    var mIsPercivalChecked: Boolean = false
    var mIsMorganaChecked: Boolean = false
    var mIsMordredChecked: Boolean = false
    var mIsOberonChecked: Boolean = false

    var mSecretHitlerExpectedGoodTotal: Int = SecretHitlerCharacterName.getDefaultNumberOfGoodCharacters()
    var mSecretHitlerExpectedEvilTotal: Int = SecretHitlerCharacterName.getDefaultNumberOfEvilCharacters()

    private var mContext: Context?
    private var mSharedPref: SharedPreferences?

    var mLastAgeSignalsRetryableWithCountdown: AgeSignalsRetryableWithCountdown? = null
    var mLastAgeSignalsRetryCount: Int = 0
    var mDoHidePiratedDialog: Boolean = false

    init {
        mContext = context
        mSharedPref = sharedPref
        mPauseDurationInMilliSecs = sharedPref.getLong(context.getString(R.string.pause_duration_key), mPauseDurationInMilliSecs)
        mBackgroundSoundVolume = sharedPref.getFloat(context.getString(R.string.background_volume_key), mBackgroundSoundVolume)
        mNarrationVolume = sharedPref.getFloat(context.getString(R.string.narration_volume_key), mNarrationVolume)
        mBackgroundSoundName = sharedPref.getString(context.getString(R.string.background_sound_name_key), context.getString(R.string.backgroundsound_none))!!
        mDoHideBackgroundSoundHint = sharedPref.getBoolean(context.getString(R.string.do_hide_background_sound_hint_key), mDoHideBackgroundSoundHint)
        mAvalonExpectedGoodTotal = sharedPref.getInt(context.getString(R.string.good_player_number_avalon_key), mAvalonExpectedGoodTotal)
        mAvalonExpectedEvilTotal = sharedPref.getInt(context.getString(R.string.evil_player_number_avalon_key), mAvalonExpectedEvilTotal)
        mIsMerlinChecked = sharedPref.getBoolean(context.getString(R.string.is_merlin_checked_key), mIsMerlinChecked)
        mIsPercivalChecked = sharedPref.getBoolean(context.getString(R.string.is_percival_checked_key), mIsPercivalChecked)
        mIsMorganaChecked = sharedPref.getBoolean(context.getString(R.string.is_morgana_checked_key), mIsMorganaChecked)
        mIsMordredChecked = sharedPref.getBoolean(context.getString(R.string.is_mordred_checked_key), mIsMordredChecked)
        mIsOberonChecked = sharedPref.getBoolean(context.getString(R.string.is_oberon_checked_key), mIsOberonChecked)
        mSecretHitlerExpectedGoodTotal = sharedPref.getInt(context.getString(R.string.good_player_number_secrethitler_key), mSecretHitlerExpectedGoodTotal)
        mSecretHitlerExpectedEvilTotal = sharedPref.getInt(context.getString(R.string.evil_player_number_secrethitler_key), mSecretHitlerExpectedEvilTotal)
        mDoHidePiratedDialog = sharedPref.getBoolean(context.getString(R.string.do_hide_pirated_dialog_key), mDoHidePiratedDialog)
    }

    @Synchronized
    fun destroy() {
        mContext = null
        mSharedPref = null
    }

    fun savePreferences() {
        if (mContext == null || mSharedPref == null) {
            return
        }

        mSharedPref!!.edit {
            remove(mContext!!.getString(R.string.background_sound_key))  // this line may be removed in future
            putLong(mContext!!.getString(R.string.pause_duration_key), mPauseDurationInMilliSecs)
            putString(mContext!!.getString(R.string.background_sound_name_key), mBackgroundSoundName)
            putFloat(mContext!!.getString(R.string.background_volume_key), mBackgroundSoundVolume)
            putFloat(mContext!!.getString(R.string.narration_volume_key), mNarrationVolume)
            putBoolean(mContext!!.getString(R.string.do_hide_background_sound_hint_key), mDoHideBackgroundSoundHint)
            putInt(mContext!!.getString(R.string.good_player_number_avalon_key), mAvalonExpectedGoodTotal)
            putInt(mContext!!.getString(R.string.evil_player_number_avalon_key), mAvalonExpectedEvilTotal)
            putBoolean(mContext!!.getString(R.string.is_merlin_checked_key), mIsMerlinChecked)
            putBoolean(mContext!!.getString(R.string.is_percival_checked_key), mIsPercivalChecked)
            putBoolean(mContext!!.getString(R.string.is_morgana_checked_key), mIsMorganaChecked)
            putBoolean(mContext!!.getString(R.string.is_mordred_checked_key), mIsMordredChecked)
            putBoolean(mContext!!.getString(R.string.is_oberon_checked_key), mIsOberonChecked)
            putInt(mContext!!.getString(R.string.good_player_number_secrethitler_key), mSecretHitlerExpectedGoodTotal)
            putInt(mContext!!.getString(R.string.evil_player_number_secrethitler_key), mSecretHitlerExpectedEvilTotal)
            putBoolean(mContext!!.getString(R.string.do_hide_pirated_dialog_key), mDoHidePiratedDialog)
        }
    }

    val isAvalonLastSelected: Boolean
        get() = (loadLastSelectedGame() == GAMEID_AVALON)

    val isSecretHitlerLastSelected: Boolean
        get() = (loadLastSelectedGame() == GAMEID_SECRETHITLER)

    fun loadLastSelectedGame(): Int {
        return if ((mContext == null) || (mSharedPref == null))
            GAMEID_AVALON
        else
            mSharedPref!!.getInt(mContext!!.getString(R.string.last_selected_game_key), GAMEID_AVALON)
    }

    fun saveAvalonLastSelected() {
        saveLastSelectedGame(gameId = GAMEID_AVALON)
    }

    fun saveSecretHitlerLastSelected() {
        saveLastSelectedGame(gameId = GAMEID_SECRETHITLER)
    }

    fun saveLastSelectedGame(gameId: Int) {
        if (mContext == null || mSharedPref == null) {
            return
        }

        mSharedPref!!.edit {
            putInt(mContext!!.getString(R.string.last_selected_game_key), gameId)
        }
    }

    companion object {
        const val GAMEID_AVALON: Int = 0
        const val GAMEID_SECRETHITLER: Int = 1
    }
}