package io.github.adamstottdev.webscreensaver

import android.app.Application
import io.github.adamstottdev.updater.AppUpdater
import io.github.adamstottdev.updater.PromptGate
import io.github.adamstottdev.updater.UpdaterConfig

class ScreensaverApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppUpdater.init(
            this,
            UpdaterConfig(
                owner = BuildConfig.UPDATE_OWNER,
                repo = BuildConfig.UPDATE_REPO,
                // Debug builds have their own package name, so releases can't update them.
                autoCheckByDefault = !BuildConfig.DEBUG,
            ),
        )
        // Never put an update message on top of the screensaver.
        AppUpdater.promptGate = PromptGate { !WebDreamService.isRunning }
    }
}
