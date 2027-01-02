package com.absinthe.libchecker.domain.statistics.chart.ui

import android.os.Bundle
import android.view.LayoutInflater
import com.absinthe.libchecker.R
import com.absinthe.libchecker.databinding.ActivityChartBinding
import com.absinthe.libchecker.ui.base.BaseActivity

class ChartActivity : BaseActivity<ActivityChartBinding>() {

  override fun inflateBinding(inflater: LayoutInflater) = ActivityChartBinding.inflate(inflater)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (savedInstanceState == null) {
      supportFragmentManager.beginTransaction()
        .replace(R.id.fragment_container, ChartFragment())
        .commit()
    }
  }
}
