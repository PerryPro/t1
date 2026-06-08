package com.example.networklatencytest.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.networklatencytest.R
import com.example.networklatencytest.data.Record
import com.example.networklatencytest.databinding.ItemRecordBinding
import com.example.networklatencytest.data.Categories
import java.text.SimpleDateFormat
import java.util.*

class RecordAdapter(
    private val onDeleteClick: ((Record) -> Unit)? = null
) : RecyclerView.Adapter<RecordAdapter.RecordViewHolder>() {

    private var records: List<Record> = emptyList()

    fun submitList(newRecords: List<Record>) {
        records = newRecords
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val binding = ItemRecordBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecordViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        holder.bind(records[position])
    }

    override fun getItemCount(): Int = records.size

    inner class RecordViewHolder(
        private val binding: ItemRecordBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            itemView.setOnLongClickListener {
                val record = records[adapterPosition]
                onDeleteClick?.invoke(record)
                true
            }
        }

        fun bind(record: Record) {
            val category = Categories.items.find { it.id == record.categoryId }
            binding.tvCategoryIcon.text = category?.icon ?: "📦"
            binding.tvCategoryName.text = record.categoryName
            binding.tvAmount.text = "-¥${String.format("%.2f", record.amount)}"
            binding.tvNote.text = if (record.note.isNotEmpty()) record.note else ""
            binding.tvNote.visibility = if (record.note.isNotEmpty()) 
                android.view.View.VISIBLE else android.view.View.GONE

            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            binding.tvTime.text = sdf.format(Date(record.timestamp))
        }
    }
}
