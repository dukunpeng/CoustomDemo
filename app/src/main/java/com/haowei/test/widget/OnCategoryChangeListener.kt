package com.haowei.test.widget

/**
 * 分类变化监听。
 *
 * - [onCategorySelected] 当吸顶分类发生切换时回调（同一个分类不会重复回调）。
 * - [onCategoryExposed] 某个分类首次滚入可视区时回调一次，适合埋点 / 首屏曝光统计。
 */
interface OnCategoryChangeListener<G> {
    fun onCategorySelected(index: Int, group: G) {}
    fun onCategoryExposed(index: Int, group: G) {}
}
