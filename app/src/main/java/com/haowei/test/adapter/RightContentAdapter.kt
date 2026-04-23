package com.haowei.test.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.haowei.test.R
import com.haowei.test.data.Category
import com.haowei.test.data.Item

class RightContentAdapter(
    private val categories: List<Category>
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
         const val TYPE_CATEGORY = 0
         const val TYPE_ITEM = 1
    }

    override fun getItemViewType(position: Int): Int {
        // 计算当前位置对应的类型
        var currentPosition = 0
        for (category in categories) {
            // 分类标题
            if (currentPosition == position) {
                return TYPE_CATEGORY
            }
            currentPosition++

            // 分类下的项目
            for (item in category.items) {
                if (currentPosition == position) {
                    return TYPE_ITEM
                }
                currentPosition++
            }
        }
        return TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_CATEGORY) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_right_category, parent, false)
            CategoryViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_right_item, parent, false)
            ItemViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        // 计算当前位置对应的分类和项目
        var currentPosition = 0
        for (category in categories) {
            // 分类标题
            if (currentPosition == position) {
                (holder as CategoryViewHolder).bind(category)
                return
            }
            currentPosition++

            // 分类下的项目
            for (item in category.items) {
                if (currentPosition == position) {
                    (holder as ItemViewHolder).bind(item)
                    return
                }
                currentPosition++
            }
        }
    }

    override fun getItemCount(): Int {
        var count = 0
        for (category in categories) {
            count += 1 // 分类标题
            count += category.items.size // 分类下的项目
        }
        return count
    }

    class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val categoryTitle: TextView = itemView.findViewById(R.id.categoryTitle)

        fun bind(category: Category) {
            categoryTitle.text = category.name
        }
    }

    class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val itemName: TextView = itemView.findViewById(R.id.itemName)

        fun bind(item: Item) {
            itemName.text = item.name
        }
    }
}
