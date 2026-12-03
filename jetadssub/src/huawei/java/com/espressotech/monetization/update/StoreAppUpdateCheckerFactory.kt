package com.espressotech.monetization.update

internal object StoreAppUpdateCheckerFactory {
    fun create(): AppUpdateChecker = HuaweiAppUpdateChecker()
}
