package com.espressotech.monetization.update

import android.app.Activity

/** Store-specific update check used when the app is distributed through an app store. */
interface AppUpdateChecker {
    fun checkUpdate(activity: Activity)
}
