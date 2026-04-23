package com.haowei.test.decoration

import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.haowei.test.adapter.RightContentAdapter

class StickyHeaderDecoration : RecyclerView.ItemDecoration() {

    override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        super.onDrawOver(canvas, parent, state)

        val adapter = parent.adapter as? RightContentAdapter ?: return
        val layoutManager = parent.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager ?: return

        val firstVisiblePosition = layoutManager.findFirstVisibleItemPosition()
        if (firstVisiblePosition == RecyclerView.NO_POSITION) return

        // 找到第一个可见的分类标题
        var categoryPosition = -1
        for (i in firstVisiblePosition until adapter.itemCount) {
            if (adapter.getItemViewType(i) == RightContentAdapter.TYPE_CATEGORY) {
                categoryPosition = i
                break
            }
        }

        if (categoryPosition == -1) return

        // 获取分类标题的view
        val headerView = layoutManager.findViewByPosition(categoryPosition) ?: return

        // 找到下一个分类标题
        var nextCategoryPosition = -1
        for (i in categoryPosition + 1 until adapter.itemCount) {
            if (adapter.getItemViewType(i) == RightContentAdapter.TYPE_CATEGORY) {
                nextCategoryPosition = i
                break
            }
        }

        // 计算header的绘制位置
        var headerTop = 0f
        val headerHeight = headerView.height.toFloat()

        if (nextCategoryPosition != -1) {
            val nextHeaderView = layoutManager.findViewByPosition(nextCategoryPosition)
            if (nextHeaderView != null) {
                val nextHeaderTop = nextHeaderView.top.toFloat()
                // 当下一个分类标题进入吸顶区域时，当前header向上移动
                if (nextHeaderTop < headerHeight) {
                    headerTop = nextHeaderTop - headerHeight
                }
            }
        }

        // 绘制header
        canvas.save()
        canvas.translate(0f, headerTop)
        headerView.draw(canvas)
        canvas.restore()
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return

        val adapter = parent.adapter as? RightContentAdapter ?: return

        // 为分类标题添加顶部间距，为吸顶效果预留空间
        if (adapter.getItemViewType(position) == RightContentAdapter.TYPE_CATEGORY) {
            outRect.top = view.height
        }
    }
}