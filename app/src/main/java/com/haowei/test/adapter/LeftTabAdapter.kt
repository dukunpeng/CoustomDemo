package com.haowei.test.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.haowei.test.R
import com.haowei.test.data.Category

class LeftTabAdapter(
    private val categories: List<Category>,
    private val onTabClick: (Int) -> Unit
) : RecyclerView.Adapter<LeftTabAdapter.ViewHolder>() {

    private var selectedPosition = 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_left_tab, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val category = categories[position]
        holder.categoryName.text = category.name

        // 设置选中状态
        if (position == selectedPosition) {
            holder.indicator.visibility = View.VISIBLE
            holder.itemView.setBackgroundColor(holder.itemView.context.resources.getColor(android.R.color.white))
            holder.categoryName.setTextColor(holder.itemView.context.resources.getColor(R.color.teal_500))
        } else {
            holder.indicator.visibility = View.GONE
            holder.itemView.setBackgroundColor(holder.itemView.context.resources.getColor(android.R.color.transparent))
            holder.categoryName.setTextColor(holder.itemView.context.resources.getColor(android.R.color.darker_gray))
        }

        // 设置点击事件
        holder.itemView.setOnClickListener {
            selectedPosition = position
            notifyDataSetChanged()
            onTabClick(position)
        }
    }

    override fun getItemCount(): Int = categories.size

    fun setSelectedPosition(position: Int) {
        selectedPosition = position
        notifyDataSetChanged()
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val indicator: View = itemView.findViewById(R.id.indicator)
        val categoryName: TextView = itemView.findViewById(R.id.categoryName)
    }
}
