package com.haowei.test.widget

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.annotation.LayoutRes
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.haowei.test.R

/**
 * 左右联动 RecyclerView 组件。
 *
 * 特性：
 *  1. 左侧独立指示器滑块，随右侧滚动进度在相邻 Tab 之间平滑移动；
 *  2. 右侧支持可自定义吸顶 Header（layout + binder 方式 或 [StickyHeaderAdapter] 方式）；
 *     下一个分组标题顶到吸顶区域时，会产生「推挤」位移动画；
 *  3. 提供 [OnCategoryChangeListener]，同时暴露「吸顶切换」与「首次曝光」两种回调。
 *
 * 用法：
 * ```
 * val view = findViewById<LinkageRecyclerView>(R.id.linkage)
 * view.setStickyHeaderLayout(R.layout.demo_sticky_header)
 * view.setStickyHeaderBinder { v, g -> v.findViewById<TextView>(R.id.title).text = (g as Category).name }
 * view.setData(
 *     groups = categories,
 *     groupName = { it.name },
 *     groupItems = { it.items },
 * )
 * ```
 */
class LinkageRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    // ------------------------------------------------------------------------
    // Views
    // ------------------------------------------------------------------------

    private val leftRecyclerView: RecyclerView
    private val rightRecyclerView: RecyclerView
    private val indicatorView: View
    private val stickyContainer: FrameLayout

    // ------------------------------------------------------------------------
    // Configurable
    // ------------------------------------------------------------------------

    private var leftWidthPx: Int = dp(100)
    private var indicatorWidthPx: Int = dp(4)
    private var indicatorColor: Int = 0xFF4CAF50.toInt()

    @LayoutRes
    private var leftTabLayoutId: Int = R.layout.linkage_default_left_tab
    private var leftTabBinder: ((view: View, group: Any?, selected: Boolean) -> Unit)? = null

    @LayoutRes
    private var rightGroupLayoutId: Int = R.layout.linkage_default_right_group
    private var rightGroupBinder: ((view: View, group: Any?) -> Unit)? = null

    @LayoutRes
    private var rightItemLayoutId: Int = R.layout.linkage_default_right_item
    private var rightItemBinder: ((view: View, item: Any?) -> Unit)? = null

    @LayoutRes
    private var stickyHeaderLayoutId: Int = -1
    private var stickyHeaderBinder: ((view: View, group: Any?) -> Unit)? = null
    private var stickyHeaderAdapter: StickyHeaderAdapter<Any?>? = null

    private var listener: OnCategoryChangeListener<Any?>? = null

    // ------------------------------------------------------------------------
    // Data
    // ------------------------------------------------------------------------

    private val groups: MutableList<Any?> = mutableListOf()
    private val groupNames: MutableList<String> = mutableListOf()

    /** 右侧 RecyclerView 的扁平化条目。 */
    private val entries: MutableList<Entry> = mutableListOf()

    /** 每个分组在 [entries] 中的 header 位置。 */
    private var groupStartPositions: IntArray = IntArray(0)

    // ------------------------------------------------------------------------
    // Runtime state
    // ------------------------------------------------------------------------

    /** 当前吸顶显示的分组 index。 */
    private var currentStickyIndex: Int = -1

    /** 已曝光过的分组 index，用于 onCategoryExposed 回调去重。 */
    private val exposedIndices: MutableSet<Int> = mutableSetOf()

    private var stickyView: View? = null

    private val leftAdapter = LeftAdapter()
    private val rightAdapter = RightAdapter()

    init {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        leftRecyclerView = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            setBackgroundColor(0xFFF5F5F5.toInt())
            overScrollMode = OVER_SCROLL_NEVER
            layoutParams = LinearLayout.LayoutParams(leftWidthPx, LinearLayout.LayoutParams.MATCH_PARENT)
            adapter = leftAdapter
        }
        rightRecyclerView = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            setBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            adapter = rightAdapter
        }
        row.addView(leftRecyclerView)
        row.addView(rightRecyclerView)
        addView(row)

        indicatorView = View(context).apply {
            setBackgroundColor(indicatorColor)
            layoutParams = LayoutParams(indicatorWidthPx, dp(24)).apply {
                gravity = Gravity.START or Gravity.TOP
            }
            visibility = View.INVISIBLE
        }
        addView(indicatorView)

        stickyContainer = FrameLayout(context).apply {
            layoutParams = LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT,
            ).apply {
                gravity = Gravity.TOP
                marginStart = leftWidthPx
            }
            elevation = dp(2).toFloat()
            visibility = View.GONE
        }
        addView(stickyContainer)

        // 右侧滚动 -> 更新吸顶、指示器、监听
        rightRecyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                updateSticky()
                notifyExposed()
            }
        })

        // 左侧滚动 -> 跟随更新指示器位置
        leftRecyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                updateIndicator(lastFraction)
            }
        })
    }

    // ------------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------------

    fun setLeftWidthDp(dp: Int) {
        leftWidthPx = dp(dp)
        (leftRecyclerView.layoutParams as LinearLayout.LayoutParams).width = leftWidthPx
        leftRecyclerView.requestLayout()
        (stickyContainer.layoutParams as LayoutParams).marginStart = leftWidthPx
        stickyContainer.requestLayout()
    }

    fun setIndicatorColor(color: Int) {
        indicatorColor = color
        indicatorView.setBackgroundColor(color)
    }

    fun setIndicatorWidthDp(dp: Int) {
        indicatorWidthPx = dp(dp)
        indicatorView.layoutParams = (indicatorView.layoutParams as LayoutParams).apply {
            width = indicatorWidthPx
        }
    }

    fun setLeftTabLayout(@LayoutRes layoutId: Int) {
        leftTabLayoutId = layoutId
        leftAdapter.notifyDataSetChanged()
    }

    @Suppress("UNCHECKED_CAST")
    fun <G> setLeftTabBinder(binder: (view: View, group: G, selected: Boolean) -> Unit) {
        leftTabBinder = binder as (View, Any?, Boolean) -> Unit
        leftAdapter.notifyDataSetChanged()
    }

    fun setRightGroupLayout(@LayoutRes layoutId: Int) {
        rightGroupLayoutId = layoutId
        rightAdapter.notifyDataSetChanged()
    }

    @Suppress("UNCHECKED_CAST")
    fun <G> setRightGroupBinder(binder: (view: View, group: G) -> Unit) {
        rightGroupBinder = binder as (View, Any?) -> Unit
        rightAdapter.notifyDataSetChanged()
    }

    fun setRightItemLayout(@LayoutRes layoutId: Int) {
        rightItemLayoutId = layoutId
        rightAdapter.notifyDataSetChanged()
    }

    @Suppress("UNCHECKED_CAST")
    fun <I> setRightItemBinder(binder: (view: View, item: I) -> Unit) {
        rightItemBinder = binder as (View, Any?) -> Unit
        rightAdapter.notifyDataSetChanged()
    }

    /** 吸顶 Header 方式一：传 layout + binder。 */
    fun setStickyHeaderLayout(@LayoutRes layoutId: Int) {
        stickyHeaderLayoutId = layoutId
        stickyHeaderAdapter = null
        rebuildStickyView()
    }

    @Suppress("UNCHECKED_CAST")
    fun <G> setStickyHeaderBinder(binder: (view: View, group: G) -> Unit) {
        stickyHeaderBinder = binder as (View, Any?) -> Unit
        // 强制重新绑定
        currentStickyIndex = -1
        updateSticky()
    }

    /** 吸顶 Header 方式二：传 adapter。 */
    @Suppress("UNCHECKED_CAST")
    fun <G> setStickyHeaderAdapter(adapter: StickyHeaderAdapter<G>) {
        stickyHeaderAdapter = adapter as StickyHeaderAdapter<Any?>
        stickyHeaderLayoutId = -1
        stickyHeaderBinder = null
        rebuildStickyView()
    }

    @Suppress("UNCHECKED_CAST")
    fun <G> setOnCategoryChangeListener(listener: OnCategoryChangeListener<G>) {
        this.listener = listener as OnCategoryChangeListener<Any?>
    }

    /**
     * 设置数据。
     *
     * @param groupList 分组列表
     * @param groupName 取分组名（左侧默认 Tab 与 右侧默认分组标题使用）
     * @param groupItems 取分组下的条目列表
     */
    fun <G, I> setData(
        groupList: List<G>,
        groupName: (G) -> String,
        groupItems: (G) -> List<I>,
    ) {
        groups.clear()
        groupNames.clear()
        entries.clear()
        val starts = IntArray(groupList.size)
        for ((gIndex, g) in groupList.withIndex()) {
            groups.add(g)
            groupNames.add(groupName(g))
            starts[gIndex] = entries.size
            entries.add(Entry.Header(gIndex, g))
            for (it in groupItems(g)) {
                entries.add(Entry.Content(gIndex, it))
            }
        }
        groupStartPositions = starts
        exposedIndices.clear()
        currentStickyIndex = -1

        leftAdapter.notifyDataSetChanged()
        rightAdapter.notifyDataSetChanged()

        post {
            updateSticky()
            notifyExposed()
        }
    }

    // ------------------------------------------------------------------------
    // Indicator
    // ------------------------------------------------------------------------

    private var lastFraction: Float = 0f

    private fun updateIndicator(fraction: Float) {
        lastFraction = fraction
        if (groups.isEmpty() || currentStickyIndex < 0) {
            indicatorView.visibility = View.INVISIBLE
            return
        }
        val lm = leftRecyclerView.layoutManager as? LinearLayoutManager ?: return
        val curView = lm.findViewByPosition(currentStickyIndex)
        val nextView = lm.findViewByPosition(currentStickyIndex + 1)

        val leftRvTop = leftRecyclerView.top

        val curTop = curView?.let { leftRvTop + it.top } ?: return run {
            indicatorView.visibility = View.INVISIBLE
        }
        val curHeight = curView.height

        val targetTop: Float
        val targetHeight: Int
        if (nextView != null) {
            val nextTop = leftRvTop + nextView.top
            targetTop = curTop + (nextTop - curTop) * fraction.coerceIn(0f, 1f)
            targetHeight = (curHeight + (nextView.height - curHeight) * fraction).toInt()
        } else {
            targetTop = curTop.toFloat()
            targetHeight = curHeight
        }

        val lp = indicatorView.layoutParams as LayoutParams
        if (lp.height != targetHeight) {
            lp.height = targetHeight
            indicatorView.layoutParams = lp
        }
        indicatorView.translationY = targetTop
        indicatorView.visibility = View.VISIBLE
    }

    // ------------------------------------------------------------------------
    // Sticky header + 推挤 + 指示器 fraction 来源
    // ------------------------------------------------------------------------

    private fun updateSticky() {
        if (groups.isEmpty()) {
            stickyContainer.visibility = View.GONE
            return
        }
        val lm = rightRecyclerView.layoutManager as? LinearLayoutManager ?: return
        val firstVisible = lm.findFirstVisibleItemPosition()
        if (firstVisible == RecyclerView.NO_POSITION) return

        // 1. 确定当前吸顶分组：firstVisible 所属分组 OR 上一个 header 分组
        val groupIdxAtFirst = entries.getOrNull(firstVisible)?.groupIndex ?: return

        // 2. 找「下一个分组的 header view」（如果它在右侧 RV 的可见范围内）
        val nextGroupIdx = groupIdxAtFirst + 1
        val nextGroupHeaderPos = groupStartPositions.getOrNull(nextGroupIdx) ?: -1
        val nextHeaderView = if (nextGroupHeaderPos >= 0) {
            lm.findViewByPosition(nextGroupHeaderPos)
        } else null

        ensureStickyView()
        val sticky = stickyView
        if (sticky == null) {
            stickyContainer.visibility = View.GONE
            return
        }
        stickyContainer.visibility = View.VISIBLE

        // 确保吸顶绑定到当前分组
        if (currentStickyIndex != groupIdxAtFirst) {
            val prev = currentStickyIndex
            currentStickyIndex = groupIdxAtFirst
            bindSticky(sticky, groupIdxAtFirst)
            leftAdapter.updateSelected(groupIdxAtFirst)
            // 自动滚动左侧使其可见
            scrollLeftToVisible(groupIdxAtFirst)
            if (prev != groupIdxAtFirst) {
                listener?.onCategorySelected(groupIdxAtFirst, groups[groupIdxAtFirst])
            }
        }

        // 3. 计算推挤 translationY + fraction
        val stickyHeight = stickyContainer.height.takeIf { it > 0 }
            ?: sticky.measuredHeight.takeIf { it > 0 }
            ?: run {
                updateIndicator(0f)
                return
            }

        val fraction: Float
        if (nextHeaderView != null) {
            val nextTop = nextHeaderView.top
            if (nextTop in 0..stickyHeight) {
                // 进入推挤区间
                stickyContainer.translationY = (nextTop - stickyHeight).toFloat()
                fraction = 1f - nextTop.toFloat() / stickyHeight.toFloat()
            } else {
                stickyContainer.translationY = 0f
                fraction = 0f
            }
        } else {
            stickyContainer.translationY = 0f
            fraction = 0f
        }
        updateIndicator(fraction)
    }

    private fun ensureStickyView() {
        if (stickyView != null) return
        rebuildStickyView()
    }

    private fun rebuildStickyView() {
        stickyContainer.removeAllViews()
        val adapter = stickyHeaderAdapter
        val layoutId = stickyHeaderLayoutId
        val view: View? = when {
            adapter != null -> adapter.onCreateStickyView(stickyContainer)
            layoutId != -1 -> LayoutInflater.from(context).inflate(layoutId, stickyContainer, false)
            else -> null
        }
        stickyView = view
        if (view != null) {
            stickyContainer.addView(view)
            // 强制重新绑定
            val idx = currentStickyIndex
            if (idx >= 0 && idx < groups.size) {
                bindSticky(view, idx)
            }
        }
    }

    private fun bindSticky(view: View, groupIndex: Int) {
        val g = groups[groupIndex]
        stickyHeaderAdapter?.onBindStickyView(view, g, groupIndex)
            ?: stickyHeaderBinder?.invoke(view, g)
    }

    private fun scrollLeftToVisible(index: Int) {
        val lm = leftRecyclerView.layoutManager as? LinearLayoutManager ?: return
        val first = lm.findFirstCompletelyVisibleItemPosition()
        val last = lm.findLastCompletelyVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION) return
        if (index < first || index > last) {
            leftRecyclerView.smoothScrollToPosition(index)
        }
    }

    // ------------------------------------------------------------------------
    // Exposure tracking
    // ------------------------------------------------------------------------

    private fun notifyExposed() {
        val lm = rightRecyclerView.layoutManager as? LinearLayoutManager ?: return
        val first = lm.findFirstVisibleItemPosition()
        val last = lm.findLastVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION) return
        val seen = HashSet<Int>()
        for (p in first..last) {
            val gIdx = entries.getOrNull(p)?.groupIndex ?: continue
            if (seen.add(gIdx) && exposedIndices.add(gIdx)) {
                listener?.onCategoryExposed(gIdx, groups[gIdx])
            }
        }
    }

    // ------------------------------------------------------------------------
    // Left click -> scroll right
    // ------------------------------------------------------------------------

    private fun scrollRightToGroup(groupIndex: Int) {
        val targetPos = groupStartPositions.getOrNull(groupIndex) ?: return
        val lm = rightRecyclerView.layoutManager as? LinearLayoutManager ?: return
        // 使用 scrollToPositionWithOffset 保证精准对齐到顶部
        lm.scrollToPositionWithOffset(targetPos, 0)
        // 立即更新吸顶/指示器（下一帧 onScrolled 也会触发）
        post { updateSticky() }
    }

    // ------------------------------------------------------------------------
    // onLayout: 首次布局完成后初始化指示器
    // ------------------------------------------------------------------------

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed) {
            post {
                updateSticky()
                notifyExposed()
            }
        }
    }

    // ------------------------------------------------------------------------
    // Adapters
    // ------------------------------------------------------------------------

    private inner class LeftAdapter : RecyclerView.Adapter<LeftVH>() {

        private var selectedIndex: Int = 0

        fun updateSelected(index: Int) {
            if (selectedIndex == index) return
            val old = selectedIndex
            selectedIndex = index
            notifyItemChanged(old)
            notifyItemChanged(index)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LeftVH {
            val v = LayoutInflater.from(parent.context).inflate(leftTabLayoutId, parent, false)
            return LeftVH(v)
        }

        override fun onBindViewHolder(holder: LeftVH, position: Int) {
            val g = groups[position]
            val selected = position == selectedIndex
            val binder = leftTabBinder
            if (binder != null) {
                binder(holder.itemView, g, selected)
            } else {
                // 默认绑定：依赖默认布局中的 @id/linkage_tab_text + @id/linkage_tab_indicator
                val tv = holder.itemView.findViewById<android.widget.TextView>(R.id.linkage_tab_text)
                tv?.text = groupNames[position]
                tv?.setTextColor(
                    if (selected) indicatorColor else 0xFF666666.toInt()
                )
                holder.itemView.setBackgroundColor(
                    if (selected) Color.WHITE else Color.TRANSPARENT
                )
            }
            holder.itemView.setOnClickListener {
                if (selectedIndex != position) {
                    updateSelected(position)
                }
                scrollRightToGroup(position)
            }
        }

        override fun getItemCount(): Int = groups.size
    }

    private class LeftVH(v: View) : RecyclerView.ViewHolder(v)

    private inner class RightAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        override fun getItemViewType(position: Int): Int = when (entries[position]) {
            is Entry.Header -> TYPE_HEADER
            is Entry.Content -> TYPE_ITEM
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val layoutId = if (viewType == TYPE_HEADER) rightGroupLayoutId else rightItemLayoutId
            val v = LayoutInflater.from(parent.context).inflate(layoutId, parent, false)
            return SimpleVH(v)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val e = entries[position]) {
                is Entry.Header -> {
                    val binder = rightGroupBinder
                    if (binder != null) {
                        binder(holder.itemView, e.group)
                    } else {
                        holder.itemView.findViewById<android.widget.TextView>(R.id.linkage_group_title)
                            ?.text = groupNames[e.groupIndex]
                    }
                }
                is Entry.Content -> {
                    val binder = rightItemBinder
                    if (binder != null) {
                        binder(holder.itemView, e.item)
                    } else {
                        holder.itemView.findViewById<android.widget.TextView>(R.id.linkage_item_text)
                            ?.text = e.item?.toString() ?: ""
                    }
                }
            }
        }

        override fun getItemCount(): Int = entries.size
    }

    private class SimpleVH(v: View) : RecyclerView.ViewHolder(v)

    // ------------------------------------------------------------------------
    // Entry model
    // ------------------------------------------------------------------------

    private sealed class Entry {
        abstract val groupIndex: Int

        data class Header(override val groupIndex: Int, val group: Any?) : Entry()
        data class Content(override val groupIndex: Int, val item: Any?) : Entry()
    }

    // ------------------------------------------------------------------------
    // Util
    // ------------------------------------------------------------------------

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        v.toFloat(),
        resources.displayMetrics,
    ).toInt()

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1
    }
}
