package com.lucianbc.receiptscan.infrastructure.services

import android.app.PendingIntent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.domain.export.ExportUrlValidator
import com.lucianbc.receiptscan.domain.export.FinishedNotification
import com.lucianbc.receiptscan.infrastructure.dao.PreferencesDao
import com.lucianbc.receiptscan.presentation.home.HomePagerAdapter
import com.lucianbc.receiptscan.presentation.home.MainActivity
import com.lucianbc.receiptscan.presentation.home.exports.CHANNEL_ID
import com.lucianbc.receiptscan.presentation.home.exports.ExportUseCaseImpl
import com.lucianbc.receiptscan.util.logd
import com.lucianbc.receiptscan.util.loge
import com.lucianbc.receiptscan.util.logi
import dagger.android.AndroidInjection
import io.reactivex.Completable
import io.reactivex.Single
import io.reactivex.schedulers.Schedulers
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class NotificationService : FirebaseMessagingService() {

    @Inject
    lateinit var preferencesDao: PreferencesDao

    @Inject
    lateinit var exportUseCase: ExportUseCaseImpl

    override fun onCreate() {
        super.onCreate()
        AndroidInjection.inject(this)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        logi("Received export completion message")
        handleMessage(message)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        logd("Generated new FCM token")
        preferencesDao.setNotificationToken(token)
    }

    private fun handleMessage(message: RemoteMessage) {
        try {
            val completed = parseNotificationData(message.data)
                .flatMapCompletable { notification ->
                    exportUseCase.markAsFinished(notification)
                        .andThen(showNotification(notificationIdFor(notification.exportId)))
                }
                .subscribeOn(Schedulers.io())
                .blockingAwait(MESSAGE_TIMEOUT_SECONDS, TimeUnit.SECONDS)

            if (completed) {
                logi("Message successfully handled")
            } else {
                loge("Timed out handling export completion message")
            }
        } catch (t: Throwable) {
            loge("Error handling message", t)
        }
    }

    private fun showNotification(notificationId: Int): Completable {
        val tapIntent = MainActivity.navIntent(this, HomePagerAdapter.EXPORT)
        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Export finished")
            .setContentText("Your files are ready to be downloaded")
            .setSmallIcon(R.drawable.ic_android_black_24dp)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        return Completable.fromCallable {
            with(NotificationManagerCompat.from(this)) {
                notify(notificationId, notification)
            }
        }
    }

    companion object {
        private const val MESSAGE_TIMEOUT_SECONDS = 15L

        internal fun parseNotificationData(data: Map<String, String>): Single<FinishedNotification> =
            Single.fromCallable {
                val exportId = data["requestId"]?.takeIf { it.isNotBlank() }
                    ?: throw IllegalArgumentException("RequestId was null or blank")
                val downloadUrl = data["url"]?.takeIf { ExportUrlValidator.isValidDownloadUrl(it) }
                    ?: throw IllegalArgumentException("Download URL was missing or invalid")
                FinishedNotification(exportId, downloadUrl)
            }

        internal fun notificationIdFor(exportId: String): Int {
            val positive = exportId.hashCode() and 0x7fffffff
            return if (positive <= ExportService.FOREGROUND_NOTIFICATION_ID) {
                positive + ExportService.FOREGROUND_NOTIFICATION_ID + 1
            } else {
                positive
            }
        }
    }
}
