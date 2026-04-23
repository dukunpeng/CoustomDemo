package com.haowei.test.widget

import android.view.View
import android.view.ViewGroup

/**
 * 可选的吸顶 Header 适配器接口。
 *
 * 与 [LinkageRecyclerView.setStickyHeaderLayout] + [LinkageRecyclerView.setStickyHeaderBinder] 二选一。
 * 提供更灵活的创建/绑定方式，适合需要动态根据分组类型返回不同 Header 的场景。
 */
interface StickyHeaderAdapter<G> {
    fun onCreateStickyView(parent: ViewGroup): View
    fun onBindStickyView(view: View, group: G, groupIndex: Int)
}
