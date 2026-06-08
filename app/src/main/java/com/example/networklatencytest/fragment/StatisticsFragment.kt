package com.example.networklatencytest.fragment

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.networklatencytest.R
import com.example.networklatencytest.data.Categories
import com.example.networklatencytest.databinding.FragmentStatisticsBinding
import com.example.networklatencytest.viewmodel.RecordViewModel
import com.example.networklatencytest.viewmodel.TimeRangeType
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry

class StatisticsFragment : Fragment() {

    private var _binding: FragmentStatisticsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RecordViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatisticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTimeRangeButtons()
        setupPieChart()
        observeData()

        // Refresh data on view creation
        viewModel.refreshTimeRangeRecords()
    }

    private fun setupTimeRangeButtons() {
        binding.btnToday.setOnClickListener { setTimeRange(TimeRangeType.TODAY) }
        binding.btnWeek.setOnClickListener { setTimeRange(TimeRangeType.WEEK) }
        binding.btnMonth.setOnClickListener { setTimeRange(TimeRangeType.MONTH) }
        binding.btnAll.setOnClickListener { setTimeRange(TimeRangeType.ALL) }
    }

    private fun setTimeRange(type: TimeRangeType) {
        viewModel.setTimeRange(type)
        viewModel.refreshTimeRangeRecords()
        updateButtonStyles(type)
    }

    private fun updateButtonStyles(activeType: TimeRangeType) {
        listOf(binding.btnToday, binding.btnWeek, binding.btnMonth, binding.btnAll).forEach { btn ->
            btn.backgroundTintList = null
            btn.setTextColor(
                requireContext().getColor(com.example.networklatencytest.R.color.black)
            )
        }

        val activeBtn = when (activeType) {
            TimeRangeType.TODAY -> binding.btnToday
            TimeRangeType.WEEK -> binding.btnWeek
            TimeRangeType.MONTH -> binding.btnMonth
            TimeRangeType.ALL -> binding.btnAll
        }
        activeBtn.backgroundTintList = android.content.res.ColorStateList.valueOf(
            requireContext().getColor(R.color.purple_500)
        )
        activeBtn.setTextColor(
            requireContext().getColor(R.color.white)
        )
    }

    private fun setupPieChart() {
        binding.pieChart.apply {
            description.isEnabled = false
            setUsePercentValues(true)
            isDrawHoleEnabled = true
            holeRadius = 50f
            transparentCircleRadius = 55f
            setDrawEntryLabels(false)
            legend.isEnabled = false
        }
    }

    private fun observeData() {
        viewModel.totalsByCategoryAndTime.observe(viewLifecycleOwner) { totals ->
            updatePieChart(totals)
            updateCategoryBreakdown(totals)
        }

        viewModel.totalAmountByTime.observe(viewLifecycleOwner) { total ->
            binding.tvTotalAmount.text = "总计: ¥${String.format("%.2f", total ?: 0.0)}"
        }
    }

    private fun updatePieChart(totals: List<com.example.networklatencytest.data.CategoryTotal>) {
        if (totals.isEmpty()) {
            binding.pieChart.clear()
            return
        }

        val entries = totals.map { total ->
            val category = Categories.items.find { it.id == total.categoryId }
            PieEntry(total.total.toFloat(), category?.name ?: "未知")
        }

        val colors = listOf(
            Color.parseColor("#FF6200EE"),
            Color.parseColor("#FF03DAC5"),
            Color.parseColor("#FFF44336"),
            Color.parseColor("#FF4CAF50"),
            Color.parseColor("#FF2196F3"),
            Color.parseColor("#FFFF9800"),
            Color.parseColor("#FF9C27B0")
        )

        val dataSet = PieDataSet(entries, "").apply {
            this.colors = colors
            valueTextSize = 14f
            valueTextColor = Color.WHITE
        }

        binding.pieChart.data = PieData(dataSet)
        binding.pieChart.invalidate()
    }

    private fun updateCategoryBreakdown(totals: List<com.example.networklatencytest.data.CategoryTotal>) {
        val adapter = object : ArrayAdapter<com.example.networklatencytest.data.CategoryTotal>(
            requireContext(),
            android.R.layout.simple_list_item_1,
            totals.sortedByDescending { it.total }
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: LayoutInflater.from(context)
                    .inflate(android.R.layout.simple_list_item_2, parent, false)

                val total = totals.sortedByDescending { it.total }[position]
                val category = Categories.items.find { it.id == total.categoryId }
                val percentage = if (viewModel.totalAmountByTime.value != null && viewModel.totalAmountByTime.value!! > 0) {
                    (total.total / viewModel.totalAmountByTime.value!! * 100).toInt()
                } else 0

                val text1 = view.findViewById<TextView>(android.R.id.text1)
                val text2 = view.findViewById<TextView>(android.R.id.text2)

                text1.text = "${category?.icon} ${category?.name}"
                text2.text = "¥${String.format("%.2f", total.total)} ($percentage%)"

                return view
            }
        }

        binding.lvCategoryBreakdown.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
