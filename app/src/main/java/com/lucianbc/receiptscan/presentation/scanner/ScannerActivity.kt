package com.lucianbc.receiptscan.presentation.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import androidx.databinding.DataBindingUtil.setContentView
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.base.BaseActivity
import com.lucianbc.receiptscan.databinding.ActivityScannerBinding
import com.lucianbc.receiptscan.presentation.Event
import com.lucianbc.receiptscan.presentation.draft.DraftReviewActivity
import io.reactivex.Observable
import io.reactivex.schedulers.Schedulers
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import pub.devrel.easypermissions.AfterPermissionGranted
import pub.devrel.easypermissions.AppSettingsDialog
import pub.devrel.easypermissions.EasyPermissions
import javax.inject.Inject

class ScannerActivity :
    BaseActivity<ScannerViewModel>(ScannerViewModel::class.java),
    EasyPermissions.PermissionCallbacks {

    private lateinit var binding: ActivityScannerBinding

    @Inject
    lateinit var eventBus: EventBus

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = setupBinding()
        binding.importImage.setOnClickListener(importImage)
        observe(viewModel)
        if (viewModel.state.value == null) {
            checkCameraPermissions()
        }
    }

    private fun setupBinding(): ActivityScannerBinding {
        val binding = setContentView<ActivityScannerBinding>(this, R.layout.activity_scanner)
        binding.viewModel = viewModel
        binding.lifecycleOwner = this
        return binding
    }

    private fun observe(viewModel: ScannerViewModel) {
        viewModel.state.observe(this, Observer {
            when (it) {
                ScannerViewModel.State.NoPermission -> loadFragment(CameraPermissionFragment())
                ScannerViewModel.State.Allowed -> loadFragment(ViewfinderFragment())
                ScannerViewModel.State.Error -> loadFragment(ErrorFragment())
                ScannerViewModel.State.Processing -> loadFragment(ProcessingFragment())
            }
        })
        viewModel.scannedDraftId.observe(this, Observer { draftId ->
            if (draftId != null) {
                viewModel.onDraftNavigationHandled()
                goToDraftReview(draftId)
            }
        })
    }

    override fun onStart() {
        super.onStart()
        eventBus.register(this)
    }

    override fun onStop() {
        super.onStop()
        eventBus.unregister(this)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onPictureTaken(event: Event.PictureTaken) =
        viewModel.process(event.pictureResult)

    @AfterPermissionGranted(CAMERA_PERMISSION_REQUEST)
    private fun checkCameraPermissions() {
        val perm = Manifest.permission.CAMERA
        if (EasyPermissions.hasPermissions(this, perm))
            viewModel.allowed()
        else
            viewModel.noPermission()
    }

    @AfterPermissionGranted(STORAGE_PERMISSION_REQUEST)
    private fun importWithPermission() {
        val perm = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (EasyPermissions.hasPermissions(this, perm))
            browseGallery()
        else
            EasyPermissions.requestPermissions(
                this,
                getString(R.string.request_storage_msg),
                STORAGE_PERMISSION_REQUEST,
                perm
            )
    }

    private fun browseGallery() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = IMAGE_INTENT_TYPE
        startActivityForResult(intent, GALLERY_REQUEST)
    }

    private fun loadFragment(fragment: Fragment) {
        val current = supportFragmentManager.findFragmentById(R.id.scanner_container)
        if (current != null && current::class == fragment::class) return
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.scanner_container, fragment)
            .commit()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }

    override fun onPermissionsGranted(requestCode: Int, perms: MutableList<String>) {
    }

    override fun onPermissionsDenied(requestCode: Int, perms: MutableList<String>) {
        if (EasyPermissions.somePermissionPermanentlyDenied(this, perms))
            AppSettingsDialog.Builder(this)
                .setRequestCode(requestCode)
                .build()
                .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            CAMERA_PERMISSION_REQUEST -> checkCameraPermissions()
            DRAFT_REVIEW_REQUEST -> checkCameraPermissions()
            GALLERY_REQUEST -> if (resultCode == Activity.RESULT_OK) {
                data?.let { callToScan(it) }
            }
        }
    }

    private fun callToScan(intent: Intent) =
        intent.data?.let { uri ->
            val bitmapObservable = Observable
                .fromCallable { decodeAndOrientBitmap(uri) }
                .subscribeOn(Schedulers.io())
            viewModel.process(bitmapObservable)
        }

    private fun decodeAndOrientBitmap(uri: Uri): Bitmap {
        @Suppress("DEPRECATION")
        val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
        val rotationDegrees = contentResolver.openInputStream(uri)?.use { stream ->
            val orientation = ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            exifOrientationToDegrees(orientation)
        } ?: 0
        if (rotationDegrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) {
            bitmap.recycle()
        }
        return rotated
    }

    private fun goToDraftReview(draftId: Long) {
        val intent = DraftReviewActivity.navIntent(this, draftId, true)
        startActivityForResult(intent, DRAFT_REVIEW_REQUEST)
    }

    private val importImage = View.OnClickListener {
        importWithPermission()
    }

    companion object {
        const val CAMERA_PERMISSION_REQUEST = 100
        const val STORAGE_PERMISSION_REQUEST = 101

        const val GALLERY_REQUEST = 1000
        const val DRAFT_REVIEW_REQUEST = 1001

        const val IMAGE_INTENT_TYPE = "image/*"

        fun navIntent(context: Context): Intent =
            Intent(context, ScannerActivity::class.java)

        internal fun exifOrientationToDegrees(orientation: Int): Int =
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
    }
}
