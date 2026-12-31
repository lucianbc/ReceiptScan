package com.lucianbc.receiptscan.presentation.home

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.databinding.ActivityMainBinding
import com.lucianbc.receiptscan.presentation.Event
import com.lucianbc.receiptscan.presentation.CategoryFragment
import com.lucianbc.receiptscan.presentation.CurrencyFragment
import com.lucianbc.receiptscan.presentation.home.exports.form.FormContainerFragment
import com.lucianbc.receiptscan.presentation.scanner.ScannerActivity
import dagger.android.support.DaggerAppCompatActivity
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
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
        initAdapter()
        initButtons()
    }

    private fun initAdapter() {
        val page = intent?.extras?.getString(PAGE_KEY)
                    ?.let(HomePagerAdapter.Page::valueOf)
                    ?: HomePagerAdapter.RECEIPTS

        supportFragmentManager.apply {
            HomePagerAdapter(this).also {
                binding.pager.adapter = it
                binding.pager.currentItem = page.position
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

    @Subscribe
    fun onCurrencyTapped(event: Event.CurrencyTapped) {
        val frag = CurrencyFragment(event.callback)
        addFragment(CurrencyFragment.TAG, frag)
    }

    @Subscribe
    fun onCategoryTapped(event: Event.CategoryTapped) {
        val frag = CategoryFragment(event.callback)
        addFragment(CategoryFragment.TAG, frag)
    }

    @Subscribe
    fun onExportForm(event: Event.ExportForm) {
        val frag = FormContainerFragment(event.callback)
        addFragment(FormContainerFragment.TAG, frag)
    }

    private fun addFragment(tag: String, frag: Fragment) {
        supportFragmentManager
            .beginTransaction()
            .setCustomAnimations(inn, out, inn, out)
            .add(R.id.homeFrame, frag, tag)
            .addToBackStack(tag)
            .commit()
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
