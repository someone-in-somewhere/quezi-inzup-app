package com.example.queryinlooptest.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DataSeeder(private val dao: UserDao) {
    
    suspend fun seedDatabase() = withContext(Dispatchers.IO) {
        // Clear existing data
        dao.deleteAllOrders()
        dao.deleteAllUsers()
        dao.deleteAllProducts()
        dao.deleteAllCategories()
        dao.deleteAllDepartments()
        
        // Seed Departments
        val departments = listOf(
            Department(1, "Engineering", 1000000.0),
            Department(2, "Marketing", 500000.0),
            Department(3, "Sales", 750000.0),
            Department(4, "HR", 300000.0),
            Department(5, "Finance", 800000.0)
        )
        dao.insertDepartments(departments)
        
        // Seed Categories
        val categories = listOf(
            Category(1, "Electronics"),
            Category(2, "Books"),
            Category(3, "Clothing"),
            Category(4, "Food"),
            Category(5, "Toys")
        )
        dao.insertCategories(categories)
        
        // Seed Users (100 users)
        val users = (1..100).map { i ->
            User(
                id = i.toLong(),
                name = "User $i",
                email = "user$i@test.com",
                age = 20 + (i % 50),
                departmentId = (i % 5).toLong() + 1
            )
        }
        dao.insertUsers(users)
        
        // Seed Products (50 products)
        val products = (1..50).map { i ->
            Product(
                id = i.toLong(),
                name = "Product $i",
                price = 10.0 + (i * 5.0),
                categoryId = (i % 5).toLong() + 1
            )
        }
        dao.insertProducts(products)
        
        // Seed Orders (200 orders)
        val orders = (1..200).map { i ->
            val userId = (i % 100).toLong() + 1
            val productId = (i % 50).toLong() + 1
            val quantity = (i % 5) + 1
            val product = products.find { it.id == productId }
            
            Order(
                id = i.toLong(),
                userId = userId,
                productId = productId,
                quantity = quantity,
                totalPrice = (product?.price ?: 0.0) * quantity
            )
        }
        dao.insertOrders(orders)
        
        println("✓ Database seeded successfully!")
        println("  - ${departments.size} departments")
        println("  - ${categories.size} categories")
        println("  - ${users.size} users")
        println("  - ${products.size} products")
        println("  - ${orders.size} orders")
    }
    
    suspend fun getDatabaseStats(): String = withContext(Dispatchers.IO) {
        val userCount = dao.getAllUsers().size
        val deptCount = dao.getAllDepartments().size
        val productCount = dao.getAllProducts().size
        val orderCount = dao.getAllOrders().size
        val categoryCount = dao.getAllCategories().size
        
        """
        Database Statistics:
        - Users: $userCount
        - Departments: $deptCount
        - Products: $productCount
        - Orders: $orderCount
        - Categories: $categoryCount
        """.trimIndent()
    }
}
