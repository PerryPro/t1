package com.example.networklatencytest.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.networklatencytest.adapter.RecordAdapter
import com.example.networklatencytest.data.Record
import com.example.networklatencytest.databinding.FragmentRecordsBinding
import com.example.networklatencytest.viewmodel.RecordViewModel
import com.example.networklatencytest.viewmodel.TimeRangeType
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class RecordsFragment : Fragment() {

    private var _binding: FragmentRecordsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RecordViewModel by activityViewModels()
    private lateinit var adapter: RecordAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecordsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = RecordAdapter { record ->
            showDeleteDialog(record)
        }

        binding.rvRecords.layoutManager = LinearLayoutManager(context)
        binding.rvRecords.adapter = adapter

        setupTimeRangeButtons()
        observeData()
    }

    private fun setupTimeRangeButtons() {
        binding.btnToday.setOnClickListener { setTimeRange(TimeRangeType.TODAY) }
        binding.btnWeek.setOnClickListener { setTimeRange(TimeRangeType.WEEK) }
        binding.btnMonth.setOnClickListener { setTimeRange(TimeRangeType.MONTH) }
        binding.btnAll.setOnClickListener { setTimeRange(TimeRangeType.ALL) }
    }

    private fun setTimeRange(type: TimeRangeType) {
        viewModel.setTimeRange(type)
        updateButtonStyles(type)
    }

    private fun updateButtonStyles(activeType: TimeRangeType) {
        listOf(binding.btnToday, binding.btnWeek, binding.btnMonth, binding.btnAll).forEach { btn ->
            btn.backgroundTintList = null
        }

        val activeBtn = when (activeType) {
            TimeRangeType.TODAY -> binding.btnToday
            TimeRangeType.WEEK -> binding.btnWeek
            TimeRangeType.MONTH -> binding.btnMonth
            TimeRangeType.ALL -> binding.btnAll
        }
        activeBtn.backgroundTintList = android.content.res.ColorStateList.valueOf(
            requireContext().getColor(com.example.networklatencytest.R.color.purple_500)
        )
        activeBtn.setTextColor(
            requireContext().getColor(com.example.networklatencytest.R.color.white)
        )
    }

    private fun observeData() {
        viewModel.recordsByTimeRange.observe(viewLifecycleOwner) { records ->
            adapter.submitList(records)
            binding.tvEmpty.visibility = if (records.isEmpty()) View.VISIBLE else View.GONE
            binding.rvRecords.visibility = if (records.isEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.totalAmountByTime.observe(viewLifecycleOwner) { total ->
            binding.tvTotalAmount.text = "总计: ¥${String.format("%.2f", total ?: 0.0)}"
        }
    }

    private fun showDeleteDialog(record: Record) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("删除记录")
            .setMessage("确定要删除这条记录吗？")
            .setPositiveButton("删除") { _, _ ->
                viewModel.deleteRecord(record)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
