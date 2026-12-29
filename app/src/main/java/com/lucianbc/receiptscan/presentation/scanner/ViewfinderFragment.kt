package com.lucianbc.receiptscan.presentation.scanner

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Observer
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.base.BaseFragment
import com.lucianbc.receiptscan.databinding.FragmentViewfinderBinding
import com.lucianbc.receiptscan.presentation.Event
import com.otaliastudios.cameraview.CameraListener
import com.otaliastudios.cameraview.PictureResult
import com.otaliastudios.cameraview.controls.Flash
import com.otaliastudios.cameraview.frame.FrameProcessor
import org.greenrobot.eventbus.EventBus
import javax.inject.Inject

class ViewfinderFragment :
    BaseFragment<ViewfinderViewModel>(ViewfinderViewModel::class.java) {

    private var _binding: FragmentViewfinderBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var eventBus: EventBus

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        initViewModel()
        _binding = setupBinding(inflater, container)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.viewFinder.setLifecycleOwner(viewLifecycleOwner)
        binding.viewFinder.addFrameProcessor(frameProcessor)
        binding.viewFinder.addCameraListener(cameraListener)
        observe(viewModel)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentViewfinderBinding {
        val binding = DataBindingUtil.inflate<FragmentViewfinderBinding>(
            inflater,
            R.layout.fragment_viewfinder,
            container,
            false
        )

        binding.viewModel = viewModel
        binding.lifecycleOwner = viewLifecycleOwner
        return binding
    }

    private fun observe(viewModel: ViewfinderViewModel) {
        viewModel.flash.observe(viewLifecycleOwner, Observer {
            when (it) {
                true -> binding.viewFinder.flash = Flash.TORCH
                false -> binding.viewFinder.flash = Flash.OFF
            }
        })
        viewModel.ocrElements.observe(viewLifecycleOwner, Observer {
            binding.ocrOverlay.submitOcrElements(it)
        })
    }

    private val frameProcessor = FrameProcessor {
        _binding?.ocrOverlay?.setImageSourceInfo(it.size.width, it.size.height, it.rotationToUser)
        viewModel.processFrame(it)
    }

    private val cameraListener = object : CameraListener() {
        override fun onPictureTaken(result: PictureResult) {
            eventBus.post(Event.PictureTaken(result))
        }
    }
}
