package com.lucianbc.receiptscan.presentation.draft

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.base.BaseActivity
import com.lucianbc.receiptscan.presentation.CategoryFragment
import com.lucianbc.receiptscan.presentation.CurrencyFragment

class DraftReviewActivity
    : BaseActivity<DraftViewModel>(DraftViewModel::class.java) {
    private var canDiscard =
        DEFAULT_CAN_DISCARD

    private val annotationsFragment by lazy { ReceiptImageFragment() }
    private val currenciesFragment by lazy {
        CurrencyFragment(
            viewModel.updateCurrency
        )
    }
    private val categoriesFragment by lazy {
        CategoryFragment(
            viewModel.updateCategory
        )
    }

    @SuppressLint("PrivateResource")
    private val inn = com.google.android.material.R.anim.mtrl_bottom_sheet_slide_in
    @SuppressLint("PrivateResource")
    private val out = com.google.android.material.R.anim.mtrl_bottom_sheet_slide_out

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        safeLoadParams()
        setContentView(R.layout.activity_draft_review)
        observeViewModel()
        setupButtons()
    }

    private fun safeLoadParams() {
        val bundle = intent.extras
        bundle?.getBoolean(CAN_DISCARD)?.let { canDiscard = it }
        bundle?.getLong(DRAFT_ID)?.let { viewModel.init(it) }
    }

    private fun observeViewModel() {
        viewModel.actionEvent.observe(this, Observer { event ->
            when (event) {
                is DraftViewModel.ActionEvent.Finished -> {
                    viewModel.onActionEventHandled()
                    finish()
                }
                is DraftViewModel.ActionEvent.ValidationFailed -> {
                    viewModel.onActionEventHandled()
                    setActionsEnabled(true)
                    Toast.makeText(
                        this,
                        "Please fill in merchant name and total before saving",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is DraftViewModel.ActionEvent.Error -> {
                    viewModel.onActionEventHandled()
                    setActionsEnabled(true)
                    Toast.makeText(
                        this,
                        "Could not complete operation. Please try again.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                null -> Unit
            }
        })
    }

    private fun setActionsEnabled(enabled: Boolean) {
        findViewById<View>(R.id.saveBtn)?.isEnabled = enabled
        findViewById<View>(R.id.deleteBtn)?.isEnabled = enabled
    }

    private fun setupButtons() {
        findViewById<View>(R.id.imageBtn).setOnClickListener(showAnnotationsListener)
        findViewById<View>(R.id.deleteBtn).setOnClickListener(discardListener)
        findViewById<View>(R.id.saveBtn).setOnClickListener(validateListener)

        findViewById<View>(R.id.editCurrencyBtn).setOnClickListener(showCurrencies)

        findViewById<View>(R.id.categoryImage).setOnClickListener(showCategories)
    }

    private val showAnnotationsListener by lazy { View.OnClickListener(
        addFragment(ANNOTATIONS_FRAG_TAG, annotationsFragment)
    ) }

    private val showCurrencies by lazy { View.OnClickListener(
        addFragment(CurrencyFragment.TAG, currenciesFragment)
    ) }

    private val showCategories by lazy { View.OnClickListener(
        addFragment(CategoryFragment.TAG, categoriesFragment)
    ) }

    private fun addFragment(tag: String, frag: Fragment): (View) -> Unit {
        return {
            supportFragmentManager
                .beginTransaction()
                .setCustomAnimations(inn, out, inn, out)
                .add(R.id.draftContainer, frag, tag)
                .addToBackStack(tag)
                .commit()
        }
    }

    private val discardListener = View.OnClickListener {
        discardAndFinish()
    }

    private val validateListener = View.OnClickListener {
        setActionsEnabled(false)
        viewModel.validateDraft()
    }

    override fun onBackPressed() {
        if (canDiscard && supportFragmentManager.backStackEntryCount < 1)
            askAboutDiscard()
        else
            super.onBackPressed()
    }

    private fun askAboutDiscard() =
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.extract_receipt_title))
            .setMessage(getString(R.string.discard_receipt_message))
            .setPositiveButton("Yes") { _, _ -> discardAndFinish() }
            .setNegativeButton("No") { _, _ -> finish() }
            .show()

    private fun discardAndFinish() {
        setActionsEnabled(false)
        viewModel.discardDraft()
    }

    companion object {
        fun navIntent(
            context: Context,
            draftId: Long = DEFAULT_DRAFT_ID,
            canDiscard: Boolean = DEFAULT_CAN_DISCARD
        ) =
            Intent(context, DraftReviewActivity::class.java).apply {
                putExtra(DRAFT_ID, draftId)
                putExtra(CAN_DISCARD, canDiscard)
            }

        private const val DRAFT_ID = "DRAFT_ID"
        private const val CAN_DISCARD = "CAN_DISCARD"
        private const val ANNOTATIONS_FRAG_TAG = "RECEIPT_ANNOTATIONS"

        private const val DEFAULT_DRAFT_ID = -1L
        private const val DEFAULT_CAN_DISCARD = false
    }
}
