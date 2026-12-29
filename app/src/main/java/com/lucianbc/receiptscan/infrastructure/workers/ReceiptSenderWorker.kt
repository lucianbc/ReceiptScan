package com.lucianbc.receiptscan.infrastructure.workers

import android.content.Context
import androidx.work.*
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.lucianbc.receiptscan.domain.collect.CollectRepository
import com.lucianbc.receiptscan.domain.collect.CollectingOption
import com.lucianbc.receiptscan.domain.collect.Receipt
import com.lucianbc.receiptscan.domain.collect.ReceiptCollector
import com.lucianbc.receiptscan.domain.model.ImagePath
import com.lucianbc.receiptscan.infrastructure.dao.ImagesDao
import com.lucianbc.receiptscan.util.loge
import com.lucianbc.receiptscan.util.logi
import com.squareup.inject.assisted.Assisted
import com.squareup.inject.assisted.AssistedInject
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.ExecutionException
import javax.inject.Inject

class ReceiptSenderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workParams: WorkerParameters,
    private val repository: CollectRepository,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val imagesDao: ImagesDao,
    private val collectingOption: CollectingOption
) : Worker(appContext, workParams) {

    override fun doWork(): Result {
        val id = inputData.getLong(RECEIPT_ID_KEY, ERROR_ID)
        val appId = inputData.getString(APP_ID_KEY)

        if (!collectingOption.enabled) {
            logi("Data collection disabled; skipping receipt $id")
            return Result.success()
        }

        if (id == ERROR_ID) {
            loge("Passed ID was -1")
            return Result.failure()
        }

        if (appId.isNullOrBlank()) {
            loge("AppId was null or blank")
            return Result.failure()
        }

        return try {
            val result = repository.getReceipt(id).blockingGet()
            // Upload image before writing Firestore document so no dangling reference is published
            sendImage(result)
            sendText(result, appId)
            logi("Receipt with id $id was successfully sent")
            Result.success()
        } catch (e: Exception) {
            loge("Error sending the receipt", e)
            if (shouldRetry(e, runAttemptCount)) Result.retry() else Result.failure()
        }
    }

    private fun sendText(value: Receipt, appId: String) =
        firestore
            .collection(COLLECTION)
            .document(documentId(appId, value))
            .set(buildFirestorePayload(value, appId))
            .let { Tasks.await(it) }

    private fun sendImage(value: Receipt) =
        imagesDao
            .accessFile(ImagePath(value.imagePath))
            .let {
                storage
                    .reference
                    .child("$COLLECTION/${value.imagePath}")
                    .putFile(it)
            }.let { Tasks.await(it) }

    class Runner @Inject constructor(
        private val context: Context,
        private val collectingOption: CollectingOption
    ) : ReceiptCollector {
        override fun send(id: Long) {
            if (!collectingOption.enabled) return
            val request = OneTimeWorkRequest
                .Builder(ReceiptSenderWorker::class.java)
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiredNetworkType(NetworkType.UNMETERED)
                        .build()
                )
                .setInputData(
                    Data
                        .Builder()
                        .putLong(RECEIPT_ID_KEY, id)
                        .putString(APP_ID_KEY, collectingOption.appId)
                        .build()
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("collect_receipt_$id", ExistingWorkPolicy.KEEP, request)
        }
    }

    @AssistedInject.Factory
    interface Factory : ChildWorkerFactory {
        override fun create(appContext: Context, workParams: WorkerParameters): ReceiptSenderWorker
    }

    companion object {
        private const val RECEIPT_ID_KEY = "RECEIPT_ID"
        private const val ERROR_ID = -1L
        private const val APP_ID_KEY = "APP_ID"
        private const val COLLECTION = "collected"
        internal const val MAX_RETRY_ATTEMPTS = 3

        internal fun documentId(appId: String, receipt: Receipt): String =
            "${appId}_${receipt.imagePath}".replace("/", "_")

        internal fun buildFirestorePayload(value: Receipt, appId: String): Map<String, Any> =
            hashMapOf(
                "appId" to appId,
                "receipt" to hashMapOf(
                    "merchantName" to value.merchantName,
                    "date" to value.date,
                    "total" to value.total,
                    "currency" to value.currency.currencyCode,
                    "category" to value.category.name,
                    "imagePath" to value.imagePath,
                    "product" to value.product.map { p ->
                        hashMapOf(
                            "name" to p.name,
                            "price" to p.price
                        )
                    },
                    "ocrElements" to value.ocrElements.map { el ->
                        hashMapOf(
                            "text" to el.text,
                            "top" to el.top,
                            "bottom" to el.bottom,
                            "left" to el.left,
                            "right" to el.right
                        )
                    }
                )
            )

        internal fun shouldRetry(error: Exception, runAttemptCount: Int): Boolean {
            if (runAttemptCount >= MAX_RETRY_ATTEMPTS) return false
            val cause = if (error is ExecutionException) error.cause ?: error else error
            return when (cause) {
                is FileNotFoundException,
                is NullPointerException,
                is IllegalArgumentException,
                is NoSuchElementException -> false
                is FirebaseFirestoreException -> when (cause.code) {
                    FirebaseFirestoreException.Code.UNAVAILABLE,
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                    FirebaseFirestoreException.Code.ABORTED,
                    FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED,
                    FirebaseFirestoreException.Code.INTERNAL -> true
                    else -> false
                }
                is StorageException -> cause.isRecoverableException
                is IOException,
                is InterruptedException -> true
                else -> false
            }
        }
    }
}
