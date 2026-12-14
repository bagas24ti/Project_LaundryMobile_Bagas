package com.example.project_laundry_bagas.home.kamera

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

// Adapter ViewPager2 untuk mengelola 3 tab halaman Kamera & QR
class KameraQrTabsAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> TabCaptureFragment()
            1 -> TabScanFragment()
            2 -> TabQrcodeFragment()
            else -> throw IllegalArgumentException("Tab position tidak valid: $position")
        }
    }
}
