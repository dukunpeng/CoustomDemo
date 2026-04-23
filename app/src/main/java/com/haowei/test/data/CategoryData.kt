package com.haowei.test.data

// 分类数据模型
data class Category(
    val id: Int,
    val name: String,
    val items: List<Item>
)

// 项目数据模型
data class Item(
    val id: Int,
    val name: String
)

// 模拟数据
fun generateMockData(): List<Category> {
    return listOf(
        Category(
            id = 1,
            name = "电子产品",
            items = List(10) { Item(it + 1, "电子产品 $it") }
        ),
        Category(
            id = 2,
            name = "服装",
            items = List(8) { Item(it + 11, "服装 $it") }
        ),
        Category(
            id = 3,
            name = "食品",
            items = List(12) { Item(it + 19, "食品 $it") }
        ),
        Category(
            id = 4,
            name = "书籍",
            items = List(6) { Item(it + 31, "书籍 $it") }
        ),
        Category(
            id = 5,
            name = "运动",
            items = List(9) { Item(it + 37, "运动 $it") }
        ),
        Category(
            id = 6,
            name = "家居",
            items = List(7) { Item(it + 46, "家居 $it") }
        ),
        Category(
            id = 7,
            name = "美妆",
            items = List(11) { Item(it + 53, "美妆 $it") }
        ),
        Category(
            id = 8,
            name = "玩具",
            items = List(5) { Item(it + 64, "玩具 $it") }
        )
    )
}
