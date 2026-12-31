package com.lucianbc.receiptscan.presentation.scanner

import android.Manifest
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.databinding.FragmentCameraPermissionBinding
import pub.devrel.easypermissions.EasyPermissions

class CameraPermissionFragment : Fragment() {
    private var _binding: FragmentCameraPermissionBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCameraPermissionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.allowCameraBtn.setOnClickListener(requestPermission)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private val requestPermission = View.OnClickListener {
        EasyPermissions.requestPermissions(
            activity!!,
            getString(R.string.request_camera_msg),
            ScannerActivity.CAMERA_PERMISSION_REQUEST,
            Manifest.permission.CAMERA
        )
    }
}
