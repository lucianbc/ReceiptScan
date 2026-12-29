package com.lucianbc.receiptscan.presentation.home.exports.form

import android.annotation.SuppressLint
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentStatePagerAdapter

@SuppressLint("WrongConstant")
class OptionsAdapter(fm: FragmentManager) :
    FragmentStatePagerAdapter(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {

    override fun getItem(position: Int): Fragment = when (position) {
        0 -> ContentFragment()
        1 -> DateRangeFragment()
        else -> throw IndexOutOfBoundsException("Invalid export option position: $position")
    }

    override fun getCount(): Int = 2
}