package com.example.queryinlooptest.data

import androidx.room.*

@Dao
interface UserDao {
    // ============ SINGLE QUERIES (for loop patterns) ============
    
    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getUserById(userId: Long): User?
    
    @Query("SELECT * FROM users WHERE id = :userId")
    fun getUserByIdSync(userId: Long): User?
    
    @Query("SELECT * FROM departments WHERE id = :deptId")
    suspend fun getDepartmentById(deptId: Long): Department?
    
    @Query("SELECT * FROM products WHERE id = :productId")
    suspend fun getProductById(productId: Long): Product?
    
    @Query("SELECT * FROM orders WHERE userId = :userId")
    suspend fun getOrdersByUserId(userId: Long): List<Order>
    
    @Query("SELECT * FROM products WHERE categoryId = :categoryId")
    suspend fun getProductsByCategoryId(categoryId: Long): List<Product>
    
    // ============ BATCH QUERIES (correct patterns) ============
    
    @Query("SELECT * FROM users WHERE id IN (:userIds)")
    suspend fun getUsersByIds(userIds: List<Long>): List<User>
    
    @Query("SELECT * FROM departments WHERE id IN (:deptIds)")
    suspend fun getDepartmentsByIds(deptIds: List<Long>): List<Department>
    
    @Query("SELECT * FROM products WHERE id IN (:productIds)")
    suspend fun getProductsByIds(productIds: List<Long>): List<Product>
    
    @Query("SELECT * FROM categories WHERE id IN (:categoryIds)")
    suspend fun getCategoriesByIds(categoryIds: List<Long>): List<Category>
    
    // ============ COMPLEX QUERIES ============
    
    @Query("""
        SELECT users.* FROM users 
        INNER JOIN departments ON users.departmentId = departments.id 
        WHERE departments.name = :deptName
    """)
    suspend fun getUsersByDepartmentName(deptName: String): List<User>
    
    @Query("""
        SELECT products.* FROM products
        INNER JOIN categories ON products.categoryId = categories.id
        WHERE categories.name = :categoryName
    """)
    suspend fun getProductsByCategoryName(categoryName: String): List<Product>
    
    // ============ AGGREGATE QUERIES ============
    
    @Query("SELECT COUNT(*) FROM users WHERE departmentId = :deptId")
    suspend fun countUsersByDepartment(deptId: Long): Int
    
    @Query("SELECT SUM(totalPrice) FROM orders WHERE userId = :userId")
    suspend fun getTotalSpentByUser(userId: Long): Double?
    
    // ============ ALL DATA QUERIES ============
    
    @Query("SELECT * FROM users")
    suspend fun getAllUsers(): List<User>
    
    @Query("SELECT * FROM departments")
    suspend fun getAllDepartments(): List<Department>
    
    @Query("SELECT * FROM products")
    suspend fun getAllProducts(): List<Product>
    
    @Query("SELECT * FROM orders")
    suspend fun getAllOrders(): List<Order>
    
    @Query("SELECT * FROM categories")
    suspend fun getAllCategories(): List<Category>
    
    // ============ INSERT OPERATIONS ============
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<User>): List<Long>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDepartment(department: Department): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDepartments(departments: List<Department>): List<Long>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>): List<Long>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: Order): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(orders: List<Order>): List<Long>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<Category>): List<Long>
    
    // ============ DELETE OPERATIONS ============
    
    @Query("DELETE FROM users")
    suspend fun deleteAllUsers()
    
    @Query("DELETE FROM departments")
    suspend fun deleteAllDepartments()
    
    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()
    
    @Query("DELETE FROM orders")
    suspend fun deleteAllOrders()
    
    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()
    
    // ============ UPDATE OPERATIONS ============
    
    @Update
    suspend fun updateUser(user: User)
    
    @Update
    suspend fun updateUsers(users: List<User>)
}
