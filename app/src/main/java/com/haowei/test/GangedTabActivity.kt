package com.haowei.test

import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.haowei.test.data.Category
import com.haowei.test.data.Item
import com.haowei.test.data.generateMockData
import com.haowei.test.widget.LinkageRecyclerView
import com.haowei.test.widget.OnCategoryChangeListener

/**
 * 使用自定义组件 [LinkageRecyclerView] 演示 Tab 联动。
 */
class GangedTabActivity : AppCompatActivity() {

    private val tag = "LinkageDemo"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ganged_tab)

        val linkage = findViewById<LinkageRecyclerView>(R.id.linkage)

        // 1. 自定义吸顶 Header（layout + binder 方式）
        linkage.setStickyHeaderLayout(R.layout.demo_sticky_header)
        linkage.setStickyHeaderBinder<Category> { view, group ->
            view.findViewById<TextView>(R.id.sticky_title).text = group.name
            view.findViewById<TextView>(R.id.sticky_count).text = "共 ${group.items.size} 项"
        }

        // 2. 分类变化监听（吸顶切换 + 首次曝光）
        linkage.setOnCategoryChangeListener(object : OnCategoryChangeListener<Category> {
            override fun onCategorySelected(index: Int, group: Category) {
                Log.d(tag, "onCategorySelected -> [$index] ${group.name}")
            }

            override fun onCategoryExposed(index: Int, group: Category) {
                Log.d(tag, "onCategoryExposed  -> [$index] ${group.name}")
            }
        })

        // 3. 设置数据（泛型）
        linkage.setData(
            groupList = generateMockData(),
            groupName = Category::name,
            groupItems = Category::items,
        )

        // 可选：覆盖右侧 item 绑定（默认就是 toString()，这里演示一下）
        linkage.setRightItemBinder<Item> { view, item ->
            view.findViewById<TextView>(R.id.linkage_item_text).text = item.name
        }
    }
}
