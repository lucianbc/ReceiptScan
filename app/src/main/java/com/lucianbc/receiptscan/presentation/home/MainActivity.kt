package com.lucianbc.receiptscan.presentation.home

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.databinding.ActivityMainBinding
import com.lucianbc.receiptscan.presentation.CategoryFragment
import com.lucianbc.receiptscan.presentation.CurrencyFragment
import com.lucianbc.receiptscan.presentation.Event
import com.lucianbc.receiptscan.presentation.home.exports.form.FormContainerFragment
import com.lucianbc.receiptscan.presentation.scanner.ScannerActivity
import dagger.android.support.DaggerAppCompatActivity
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import javax.inject.Inject

class MainActivity : DaggerAppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    @Inject
    lateinit var eventBus: EventBus

    @SuppressLint("PrivateResource")
    private val inn = com.google.android.material.R.anim.mtrl_bottom_sheet_slide_in
    @SuppressLint("PrivateResource")
    private val out = com.google.android.material.R.anim.mtrl_bottom_sheet_slide_out

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initAdapter(savedInstanceState)
        initButtons()
    }

    private fun initAdapter(savedInstanceState: Bundle?) {
        val page = intent?.extras?.getString(PAGE_KEY)
            ?.let(HomePagerAdapter.Page::valueOf)
            ?: HomePagerAdapter.RECEIPTS

        supportFragmentManager.apply {
            HomePagerAdapter(this).also {
                binding.pager.adapter = it
                if (savedInstanceState == null) {
                    binding.pager.currentItem = page.position
                }
            }
        }
    }

    private fun initButtons() {
        binding.draftsBtn.setOnClickListener { setView(HomePagerAdapter.DRAFTS) }
        binding.exportBtn.setOnClickListener { setView(HomePagerAdapter.EXPORT) }
        binding.receiptsBtn.setOnClickListener { setView(HomePagerAdapter.RECEIPTS) }
        binding.settingsBtn.setOnClickListener { setView(HomePagerAdapter.SETTINGS) }
        binding.scannerButton.setOnClickListener { goToScanner() }
    }

    private fun setView(page: HomePagerAdapter.Page) = binding.pager.setCurrentItem(page.position, false)

    private fun goToScanner() {
        val intent = ScannerActivity.navIntent(this)
        startActivity(intent)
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
    fun onCurrencyTapped(@Suppress("UNUSED_PARAMETER") event: Event.CurrencyTapped) {
        addFragment(CurrencyFragment.TAG) { CurrencyFragment() }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onCategoryTapped(@Suppress("UNUSED_PARAMETER") event: Event.CategoryTapped) {
        addFragment(CategoryFragment.TAG) { CategoryFragment() }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onExportForm(@Suppress("UNUSED_PARAMETER") event: Event.ExportForm) {
        addFragment(FormContainerFragment.TAG) { FormContainerFragment() }
    }

    private fun addFragment(tag: String, factory: () -> Fragment) {
        if (!supportFragmentManager.isStateSaved && supportFragmentManager.findFragmentByTag(tag) == null) {
            supportFragmentManager
                .beginTransaction()
                .setCustomAnimations(inn, out, inn, out)
                .add(R.id.homeFrame, factory(), tag)
                .addToBackStack(tag)
                .commit()
        }
    }

    companion object {
        fun navIntent(context: Context, page: HomePagerAdapter.Page) =
            navIntent(context).apply {
                putExtra(PAGE_KEY, page.toString())
            }

        private fun navIntent(context: Context) = Intent(context, MainActivity::class.java)

        private const val PAGE_KEY = "PAGE"
    }
}
