package com.espressotech.monetization.update

import android.app.Activity

internal class NoOpAppUpdateChecker : AppUpdateChecker {
    override fun checkUpdate(activity: Activity) = Unit
}
