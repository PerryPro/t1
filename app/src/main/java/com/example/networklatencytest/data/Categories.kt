package com.example.networklatencytest.data

object Categories {
    val items = listOf(
        CategoryItem(0, "餐饮", "🍔"),
        CategoryItem(1, "交通", "🚗"),
        CategoryItem(2, "购物", "🛒"),
        CategoryItem(3, "娱乐", "🎮"),
        CategoryItem(4, "住房", "🏠"),
        CategoryItem(5, "医疗", "💊"),
        CategoryItem(6, "其他", "📦")
    )
}

data class CategoryItem(
    val id: Int,
    val name: String,
    val icon: String
)
