package com.example.calculator.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.calculator.data.model.HistoryEntry
import com.example.calculator.databinding.ItemHistoryBinding

class HistoryAdapter(
    private val onItemClick: (HistoryEntry) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.Holder>() {
    private val items = mutableListOf<HistoryEntry>()

    fun submitList(newItems: List<HistoryEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding, onItemClick)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    class Holder(
        private val binding: ItemHistoryBinding,
        private val onItemClick: (HistoryEntry) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: HistoryEntry) {
            binding.expressionText.text = item.expression
            binding.resultText.text = item.result
            binding.root.setOnClickListener { onItemClick(item) }
        }
    }
}
