package com.liweiyap.narradir.util

import android.app.Application
import android.content.Context
import android.content.SharedPreferences

import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel

import com.liweiyap.narradir.R
import com.liweiyap.narradir.avalon.AvalonCharacterName
import com.liweiyap.narradir.secrethitler.SecretHitlerCharacterName
import com.liweiyap.narradir.util.age.AgeSignalsRetryableWithCountdown
import com.liweiyap.narradir.util.age.AgeSignalsState

class NarradirViewModel(application: Application): AndroidViewModel(application) {
    private val mApplication: Application = getApplication()

    private val mSharedPref: SharedPreferences =
        mApplication.getSharedPreferences(
            mApplication.getString(R.string.shared_preferences_key),
            Context.MODE_PRIVATE,
        )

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

    val mAgeSignalsState = AgeSignalsState()
    var mLastAgeSignalsRetryableWithCountdown: AgeSignalsRetryableWithCountdown? = null
    var mLastAgeSignalsRetryCount: Int = 0
    var mDoHidePiratedDialog: Boolean = false

    init {
        mPauseDurationInMilliSecs = mSharedPref.getLong(mApplication.getString(R.string.pause_duration_key), mPauseDurationInMilliSecs)
        mBackgroundSoundVolume = mSharedPref.getFloat(mApplication.getString(R.string.background_volume_key), mBackgroundSoundVolume)
        mNarrationVolume = mSharedPref.getFloat(mApplication.getString(R.string.narration_volume_key), mNarrationVolume)
        mBackgroundSoundName = mSharedPref.getString(mApplication.getString(R.string.background_sound_name_key), mApplication.getString(R.string.backgroundsound_none))!!
        mDoHideBackgroundSoundHint = mSharedPref.getBoolean(mApplication.getString(R.string.do_hide_background_sound_hint_key), mDoHideBackgroundSoundHint)
        mAvalonExpectedGoodTotal = mSharedPref.getInt(mApplication.getString(R.string.good_player_number_avalon_key), mAvalonExpectedGoodTotal)
        mAvalonExpectedEvilTotal = mSharedPref.getInt(mApplication.getString(R.string.evil_player_number_avalon_key), mAvalonExpectedEvilTotal)
        mIsMerlinChecked = mSharedPref.getBoolean(mApplication.getString(R.string.is_merlin_checked_key), mIsMerlinChecked)
        mIsPercivalChecked = mSharedPref.getBoolean(mApplication.getString(R.string.is_percival_checked_key), mIsPercivalChecked)
        mIsMorganaChecked = mSharedPref.getBoolean(mApplication.getString(R.string.is_morgana_checked_key), mIsMorganaChecked)
        mIsMordredChecked = mSharedPref.getBoolean(mApplication.getString(R.string.is_mordred_checked_key), mIsMordredChecked)
        mIsOberonChecked = mSharedPref.getBoolean(mApplication.getString(R.string.is_oberon_checked_key), mIsOberonChecked)
        mSecretHitlerExpectedGoodTotal = mSharedPref.getInt(mApplication.getString(R.string.good_player_number_secrethitler_key), mSecretHitlerExpectedGoodTotal)
        mSecretHitlerExpectedEvilTotal = mSharedPref.getInt(mApplication.getString(R.string.evil_player_number_secrethitler_key), mSecretHitlerExpectedEvilTotal)
        mDoHidePiratedDialog = mSharedPref.getBoolean(mApplication.getString(R.string.do_hide_pirated_dialog_key), mDoHidePiratedDialog)
    }

    fun savePreferences() {
        mSharedPref.edit {
            remove(mApplication.getString(R.string.background_sound_key))  // this line may be removed in future
            putLong(mApplication.getString(R.string.pause_duration_key), mPauseDurationInMilliSecs)
            putString(mApplication.getString(R.string.background_sound_name_key), mBackgroundSoundName)
            putFloat(mApplication.getString(R.string.background_volume_key), mBackgroundSoundVolume)
            putFloat(mApplication.getString(R.string.narration_volume_key), mNarrationVolume)
            putBoolean(mApplication.getString(R.string.do_hide_background_sound_hint_key), mDoHideBackgroundSoundHint)
            putInt(mApplication.getString(R.string.good_player_number_avalon_key), mAvalonExpectedGoodTotal)
            putInt(mApplication.getString(R.string.evil_player_number_avalon_key), mAvalonExpectedEvilTotal)
            putBoolean(mApplication.getString(R.string.is_merlin_checked_key), mIsMerlinChecked)
            putBoolean(mApplication.getString(R.string.is_percival_checked_key), mIsPercivalChecked)
            putBoolean(mApplication.getString(R.string.is_morgana_checked_key), mIsMorganaChecked)
            putBoolean(mApplication.getString(R.string.is_mordred_checked_key), mIsMordredChecked)
            putBoolean(mApplication.getString(R.string.is_oberon_checked_key), mIsOberonChecked)
            putInt(mApplication.getString(R.string.good_player_number_secrethitler_key), mSecretHitlerExpectedGoodTotal)
            putInt(mApplication.getString(R.string.evil_player_number_secrethitler_key), mSecretHitlerExpectedEvilTotal)
            putBoolean(mApplication.getString(R.string.do_hide_pirated_dialog_key), mDoHidePiratedDialog)
        }
    }

    val isAvalonLastSelected: Boolean
        get() = (loadLastSelectedGame() == GAMEID_AVALON)

    val isSecretHitlerLastSelected: Boolean
        get() = (loadLastSelectedGame() == GAMEID_SECRETHITLER)

    fun loadLastSelectedGame(): Int {
        return mSharedPref.getInt(mApplication.getString(R.string.last_selected_game_key), GAMEID_AVALON)
    }

    fun saveAvalonLastSelected() {
        saveLastSelectedGame(gameId = GAMEID_AVALON)
    }

    fun saveSecretHitlerLastSelected() {
        saveLastSelectedGame(gameId = GAMEID_SECRETHITLER)
    }

    fun saveLastSelectedGame(gameId: Int) {
        mSharedPref.edit {
            putInt(mApplication.getString(R.string.last_selected_game_key), gameId)
        }
    }

    companion object {
        const val GAMEID_AVALON: Int = 0
        const val GAMEID_SECRETHITLER: Int = 1
    }
}