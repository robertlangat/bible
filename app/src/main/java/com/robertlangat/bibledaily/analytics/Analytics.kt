package com.robertlangat.bibledaily.analytics

import android.app.Application
import android.os.Bundle
import android.util.Log
import com.facebook.FacebookSdk
import com.facebook.appevents.AppEventsConstants
import com.facebook.appevents.AppEventsLogger
import com.robertlangat.bibledaily.R

/**
 * Meta (Facebook) App Events, used to measure installs and engagement from Facebook/Instagram ads.
 *
 * Nothing is collected until [enable] runs, which happens only after Google's consent flow allows
 * ads (see AdsController). Events never contain note text, search text or anything typed by the
 * user: only what kind of action happened and which chapter was opened.
 */
object Analytics {
    private const val TAG = "BibleDailyAnalytics"

    @Volatile private var logger: AppEventsLogger? = null

    val enabled: Boolean get() = logger != null

    fun enable(app: Application) {
        if (logger != null) return
        val appId = app.getString(R.string.facebook_app_id)
        val token = app.getString(R.string.facebook_client_token)
        if (appId.isBlank() || token.isBlank()) {
            Log.w(TAG, "Meta App ID or Client Token missing; App Events are off")
            return
        }
        try {
            FacebookSdk.setApplicationId(appId)
            FacebookSdk.setClientToken(token)
            @Suppress("DEPRECATION")
            if (!FacebookSdk.isInitialized()) FacebookSdk.sdkInitialize(app)
            FacebookSdk.setAutoInitEnabled(true)
            FacebookSdk.setAutoLogAppEventsEnabled(true)
            FacebookSdk.setAdvertiserIDCollectionEnabled(true)
            FacebookSdk.fullyInitialize()
            AppEventsLogger.activateApp(app)
            logger = AppEventsLogger.newLogger(app)
            Log.i(TAG, "Meta App Events enabled")
        } catch (e: Exception) {
            Log.w(TAG, "Meta SDK could not start", e)
        }
    }

    private fun log(event: String, params: Bundle? = null) {
        val l = logger ?: return
        try {
            if (params == null) l.logEvent(event) else l.logEvent(event, params)
        } catch (e: Exception) {
            Log.w(TAG, "Could not log $event", e)
        }
    }

    /** A chapter was opened in the reader, for example "John 3". */
    fun chapterOpened(reference: String) = log(
        AppEventsConstants.EVENT_NAME_VIEWED_CONTENT,
        Bundle().apply {
            putString(AppEventsConstants.EVENT_PARAM_CONTENT_TYPE, "chapter")
            putString(AppEventsConstants.EVENT_PARAM_CONTENT_ID, reference)
        },
    )

    /** A search was run. The search text itself is never sent. */
    fun searched(found: Boolean) = log(
        AppEventsConstants.EVENT_NAME_SEARCHED,
        Bundle().apply {
            putString(AppEventsConstants.EVENT_PARAM_CONTENT_TYPE, "bible")
            putInt(AppEventsConstants.EVENT_PARAM_SUCCESS, if (found) 1 else 0)
        },
    )

    fun verseBookmarked() = log("verse_bookmarked")
    fun verseHighlighted() = log("verse_highlighted")
    fun noteSaved() = log("note_saved")
    fun verseShared() = log("verse_shared")
    fun reminderTurnedOn() = log("reminder_turned_on")
}
