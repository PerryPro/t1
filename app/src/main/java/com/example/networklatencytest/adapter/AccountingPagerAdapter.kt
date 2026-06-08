package com.example.networklatencytest.adapter

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.networklatencytest.fragment.AddRecordFragment
import com.example.networklatencytest.fragment.RecordsFragment
import com.example.networklatencytest.fragment.StatisticsFragment

class AccountingPagerAdapter(fragmentActivity: FragmentActivity) : FragmentStateAdapter(fragmentActivity) {

    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> RecordsFragment()
            1 -> AddRecordFragment()
            2 -> StatisticsFragment()
            else -> RecordsFragment()
        }
    }
}
