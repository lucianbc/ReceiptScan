package com.lucianbc.receiptscan.presentation.home

import android.annotation.SuppressLint
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentStatePagerAdapter
import com.lucianbc.receiptscan.presentation.home.drafts.DraftsFragment
import com.lucianbc.receiptscan.presentation.home.exports.ExportFragment
import com.lucianbc.receiptscan.presentation.home.receipts.ReceiptsFragment
import com.lucianbc.receiptscan.presentation.home.settings.SettingsFragment

@SuppressLint("WrongConstant")
class HomePagerAdapter(fm: FragmentManager) :
    FragmentStatePagerAdapter(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {

    override fun getItem(position: Int): Fragment = when (position) {
        Page.EXPORT.position -> ExportFragment()
        Page.DRAFTS.position -> DraftsFragment()
        Page.RECEIPTS.position -> ReceiptsFragment()
        Page.SETTINGS.position -> SettingsFragment()
        else -> throw IndexOutOfBoundsException("Invalid page position: $position")
    }

    override fun getCount(): Int = Page.values().size

    enum class Page(val position: Int) {
        EXPORT(0),
        DRAFTS(1),
        RECEIPTS(2),
        SETTINGS(3)
    }

    companion object {
        val EXPORT = Page.EXPORT
        val DRAFTS = Page.DRAFTS
        val RECEIPTS = Page.RECEIPTS
        val SETTINGS = Page.SETTINGS
    }
}