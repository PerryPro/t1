package com.example.networklatencytest.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.networklatencytest.R
import com.example.networklatencytest.data.Categories
import com.example.networklatencytest.databinding.FragmentAddRecordBinding
import com.example.networklatencytest.viewmodel.RecordViewModel

class AddRecordFragment : Fragment() {

    private var _binding: FragmentAddRecordBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RecordViewModel by activityViewModels()
    private var selectedCategoryId: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddRecordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupCategories()
        setupSubmitButton()
    }

    private fun setupCategories() {
        val gridLayout = binding.gridCategories
        gridLayout.columnCount = 4

        Categories.items.forEach { category ->
            val itemView = LayoutInflater.from(context)
                .inflate(R.layout.item_category, gridLayout, false)

            val iconView = itemView.findViewById<TextView>(R.id.tvCategoryIcon)
            val nameView = itemView.findViewById<TextView>(R.id.tvCategoryName)

            iconView.text = category.icon
            nameView.text = category.name

            itemView.setOnClickListener {
                selectCategory(category.id)
            }

            // Store category id in tag
            itemView.tag = category.id

            gridLayout.addView(itemView)
        }

        // Select first category by default
        selectCategory(0)
    }

    private fun selectCategory(categoryId: Int) {
        selectedCategoryId = categoryId
        val gridLayout = binding.gridCategories

        for (i in 0 until gridLayout.childCount) {
            val child = gridLayout.getChildAt(i)
            val isSelected = child.tag as Int == categoryId
            child.setBackgroundColor(
                if (isSelected) requireContext().getColor(R.color.purple_200) else 0
            )
        }
    }

    private fun setupSubmitButton() {
        binding.btnSubmit.setOnClickListener {
            val amountText = binding.etAmount.text.toString()
            if (amountText.isEmpty()) {
                Toast.makeText(context, "请输入金额", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amount = amountText.toDoubleOrNull()
            if (amount == null || amount <= 0) {
                Toast.makeText(context, "请输入有效金额", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val note = binding.etNote.text.toString().trim()
            val category = Categories.items.find { it.id == selectedCategoryId }!!

            viewModel.addRecord(amount, selectedCategoryId, category.name, note)

            Toast.makeText(context, "记录已添加", Toast.LENGTH_SHORT).show()
            binding.etAmount.text.clear()
            binding.etNote.text.clear()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
