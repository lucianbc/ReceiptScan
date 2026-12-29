package com.lucianbc.receiptscan.presentation

import android.app.NotificationManager
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import com.google.firebase.messaging.FirebaseMessaging
import com.lucianbc.receiptscan.di.DaggerAppComponent
import com.lucianbc.receiptscan.infrastructure.dao.PreferencesDao
import com.lucianbc.receiptscan.util.loge
import dagger.android.AndroidInjector
import dagger.android.DaggerApplication
import io.reactivex.plugins.RxJavaPlugins
import javax.inject.Inject
import com.lucianbc.receiptscan.presentation.home.exports.createNotificationChannel as createExportChannel

class ReceiptScan : DaggerApplication() {
    @Inject
    lateinit var workerFactory: WorkerFactory

    @Inject
    lateinit var preferencesDao: PreferencesDao

    override fun applicationInjector(): AndroidInjector<out DaggerApplication> =
        DaggerAppComponent.builder().create(this)

    override fun onCreate() {
        super.onCreate()
        RxJavaPlugins.setErrorHandler { err ->
            loge("Undeliverable RxJava error", err)
        }
        WorkManager.initialize(
            this,
            Configuration.Builder()
                .setWorkerFactory(workerFactory)
                .build()
        )

        getSystemService(NotificationManager::class.java).let(::createExportChannel)
        refreshFcmTokenIfMissing()
    }

    private fun refreshFcmTokenIfMissing() {
        if (preferencesDao.notificationToken != null) return
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    task.result?.let(preferencesDao::setNotificationToken)
                }
            }
        } catch (t: Throwable) {
            loge("Unable to fetch initial FCM token", t)
        }
    }
}