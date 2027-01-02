package com.megabyte11.hypersuck

import android.app.Application
import android.os.Build
import com.megabyte11.hypersuck.core.backup.SnapshotManager
import com.megabyte11.hypersuck.core.debug.DebugLogger
import com.megabyte11.hypersuck.core.i18n.LanguageManager
import com.megabyte11.hypersuck.core.shizuku.ShizukuPackageManager
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.data.repository.ApkInstallerRepository
import com.megabyte11.hypersuck.data.repository.AppContainmentRepository
import com.megabyte11.hypersuck.data.repository.BatteryTrackerRepository
import com.megabyte11.hypersuck.data.repository.DebloatRepository
import com.megabyte11.hypersuck.data.repository.GamingStorageRepository
import com.megabyte11.hypersuck.data.repository.MaterialYouRepository
import com.megabyte11.hypersuck.data.repository.OptimizationRepository
import com.megabyte11.hypersuck.data.repository.RobloxExtrasRepository
import com.megabyte11.hypersuck.data.repository.SystemTelemetryRepository
import org.lsposed.hiddenapibypass.HiddenApiBypass

class HyperSuckApp : Application() {
    lateinit var shizukuClient: ShizukuShellClient
        private set
    lateinit var shizukuPackageManager: ShizukuPackageManager
        private set
    lateinit var snapshotManager: SnapshotManager
        private set
    lateinit var telemetryRepository: SystemTelemetryRepository
        private set
    lateinit var optimizationRepository: OptimizationRepository
        private set
    lateinit var debloatRepository: DebloatRepository
        private set
    lateinit var containmentRepository: AppContainmentRepository
        private set
    lateinit var gamingStorageRepository: GamingStorageRepository
        private set
    lateinit var robloxExtrasRepository: RobloxExtrasRepository
        private set
    lateinit var batteryTrackerRepository: BatteryTrackerRepository
        private set
    lateinit var apkInstallerRepository: ApkInstallerRepository
        private set
    lateinit var materialYouRepository: MaterialYouRepository
        private set
    lateinit var languageManager: LanguageManager
        private set

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { HiddenApiBypass.addHiddenApiExemptions("") }
        }
        DebugLogger.init(this)
        languageManager = LanguageManager(this)
        shizukuClient = ShizukuShellClient(this)
        shizukuPackageManager = ShizukuPackageManager(this)
        snapshotManager = SnapshotManager(this)
        telemetryRepository = SystemTelemetryRepository(this, shizukuClient)
        optimizationRepository = OptimizationRepository(shizukuClient, snapshotManager)
        debloatRepository = DebloatRepository(this, shizukuClient, shizukuPackageManager, snapshotManager)
        containmentRepository = AppContainmentRepository(this, shizukuClient)
        gamingStorageRepository = GamingStorageRepository(this, shizukuClient)
        robloxExtrasRepository = RobloxExtrasRepository(this, shizukuClient)
        batteryTrackerRepository = BatteryTrackerRepository(this, shizukuClient)
        apkInstallerRepository = ApkInstallerRepository(this, shizukuClient)
        materialYouRepository = MaterialYouRepository(shizukuClient, snapshotManager)
    }
}
