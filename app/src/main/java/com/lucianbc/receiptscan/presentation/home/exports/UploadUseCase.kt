package com.lucianbc.receiptscan.presentation.home.exports

import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.gson.Gson
import com.lucianbc.receiptscan.domain.export.*
import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.domain.model.ImagePath
import com.lucianbc.receiptscan.infrastructure.dao.ImagesDao
import com.lucianbc.receiptscan.infrastructure.dao.PreferencesDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import io.reactivex.Completable
import java.util.*

class UploadUseCase @AssistedInject constructor(
    private val repo: ExportRepository,
    private val imagesDao: ImagesDao,
    private val prefs: PreferencesDao,
    private val storage: FirebaseStorage,
    private val firestore: FirebaseFirestore,
    @Assisted private val manifest: Session
) {
    private fun execute(): Completable {
        return when (manifest.content) {
            Session.Content.TextOnly ->
                repo.getTextReceiptsBeteewn(manifest.firstDate, manifest.lastDate)
                    .flatMapCompletable { receipts ->
                        if (receipts.isEmpty()) {
                            Completable.error(ExportException.Cause.EMPTY_RANGE())
                        } else {
                            repo.persist(manifest, Status.UPLOADING)
                                .andThen(
                                    Completable.concat(
                                        receipts.mapIndexed { idx, r -> send(r, idx + 1) }
                                    )
                                )
                                .andThen(sendManifest())
                                .andThen(repo.updateStatus(manifest.id, Status.WAITING_DOWNLOAD))
                        }
                    }
            Session.Content.TextAndImage ->
                repo.getImageReceiptsBetween(manifest.firstDate, manifest.lastDate)
                    .flatMapCompletable { receipts ->
                        if (receipts.isEmpty()) {
                            Completable.error(ExportException.Cause.EMPTY_RANGE())
                        } else {
                            repo.persist(manifest, Status.UPLOADING)
                                .andThen(
                                    Completable.concat(
                                        receipts.mapIndexed { idx, r -> send(r, idx + 1) }
                                    )
                                )
                                .andThen(sendManifest())
                                .andThen(repo.updateStatus(manifest.id, Status.WAITING_DOWNLOAD))
                        }
                    }
        }
    }

    private fun sendManifest(): Completable =
        Completable.fromCallable {
            val task = firestore
                .collection("manifests")
                .add(Manifest(manifest, prefs.notificationToken))
            Tasks.await(task)
        }

    private fun send(value: ImageReceipt, sequenceNumber: Int): Completable {
        val textTask = Completable.fromCallable {
            val reference = baseReference.child("receipt_$sequenceNumber.json")
            val text = serializeImageReceipt(value, gson)
            val task = reference.putBytes(text.toByteArray(Charsets.UTF_8))
            Tasks.await(task)
        }

        val imageTask = Completable.fromCallable {
            val reference = baseReference.child(value.imagePath)
            val uri = imagesDao.accessFile(ImagePath(value.imagePath))
            val task = reference.putFile(uri)
            Tasks.await(task)
        }

        return textTask.andThen(imageTask)
    }

    private fun send(value: TextReceipt, sequenceNumber: Int): Completable {
        return Completable.fromCallable {
            val reference = baseReference.child("receipt_$sequenceNumber.json")
            val text = serializeTextReceipt(value, gson)
            val task = reference.putBytes(text.toByteArray(Charsets.UTF_8))
            Tasks.await(task)
        }
    }

    private val baseReference by lazy { storage.reference.child(manifest.id) }

    private val gson = Gson()

    operator fun invoke() = execute()

    @AssistedFactory
    interface Factory {
        fun create(manifest: Session): UploadUseCase
    }

    internal data class ExportProductDto(
        val name: String,
        val price: Float
    )

    internal data class TextReceiptExportDto(
        val merchantName: String,
        val date: Date,
        val total: Float,
        val currency: String,
        val category: Category,
        val products: List<ExportProductDto>
    )

    internal data class ImageReceiptExportDto(
        val merchantName: String,
        val date: Date,
        val total: Float,
        val currency: String,
        val category: Category,
        val imagePath: String,
        val products: List<ExportProductDto>
    )

    companion object {
        internal fun serializeTextReceipt(value: TextReceipt, gson: Gson = Gson()): String =
            gson.toJson(
                TextReceiptExportDto(
                    merchantName = value.merchantName ?: "",
                    date = value.date,
                    total = value.total,
                    currency = value.currency.currencyCode,
                    category = value.category,
                    products = value.productEntities.map { ExportProductDto(it.name, it.price) }
                )
            )

        internal fun serializeImageReceipt(value: ImageReceipt, gson: Gson = Gson()): String =
            gson.toJson(
                ImageReceiptExportDto(
                    merchantName = value.merchantName ?: "",
                    date = value.date,
                    total = value.total,
                    currency = value.currency.currencyCode,
                    category = value.category,
                    imagePath = value.imagePath,
                    products = value.productEntities.map { ExportProductDto(it.name, it.price) }
                )
            )
    }
}