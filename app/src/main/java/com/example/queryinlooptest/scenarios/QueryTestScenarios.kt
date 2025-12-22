package com.example.queryinlooptest.scenarios

import com.example.queryinlooptest.data.*
import com.example.queryinlooptest.tracing.TracingHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class QueryTestScenarios(private val dao: UserDao) {
    
    // ============ BAD PATTERNS - Query in Loop ============
    
    /**
     * Test Case 1: Basic Query in Loop - N+1 Problem
     * Lấy thông tin user theo từng ID một
     */
    suspend fun testBasicQueryInLoop() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("BAD_QueryInLoop_Basic") {
            val userIds = (1L..50L).toList()
            val users = mutableListOf<User>()
            
            var queryCount = 0
            for (userId in userIds) {
                TracingHelper.beginSection("Query_User_$userId")
                val user = dao.getUserById(userId)
                TracingHelper.endSection()
                
                user?.let { users.add(it) }
                queryCount++
                
                TracingHelper.setCounter("QueryCount", queryCount)
            }
            
            println("✗ BAD: Executed $queryCount queries for ${users.size} users")
        }
    }
    
    /**
     * Test Case 2: Nested Query in Loop
     * Lấy user và department của mỗi user trong loop
     */
    suspend fun testNestedQueryInLoop() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("BAD_QueryInLoop_Nested") {
            val userIds = (1L..30L).toList()
            var queryCount = 0
            
            for (userId in userIds) {
                TracingHelper.beginSection("NestedQuery_User_$userId")
                
                // Query 1: Get user
                val user = dao.getUserById(userId)
                queryCount++
                
                // Query 2: Get department for each user
                user?.let {
                    val department = dao.getDepartmentById(it.departmentId)
                    queryCount++
                }
                
                TracingHelper.endSection()
                TracingHelper.setCounter("NestedQueryCount", queryCount)
            }
            
            println("✗ BAD NESTED: Executed $queryCount queries for 30 users")
        }
    }
    
    /**
     * Test Case 3: Query in Loop with Complex Operations
     * Lấy orders của từng user và products trong mỗi order
     */
    suspend fun testComplexQueryInLoop() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("BAD_QueryInLoop_Complex") {
            val userIds = (1L..20L).toList()
            var queryCount = 0
            
            for (userId in userIds) {
                TracingHelper.beginSection("ComplexQuery_User_$userId")
                
                // Query 1: Get user
                val user = dao.getUserById(userId)
                queryCount++
                
                // Query 2: Get orders for user
                val orders = dao.getOrdersByUserId(userId)
                queryCount++
                
                // Query 3-N: Get product for each order
                for (order in orders) {
                    val product = dao.getProductById(order.productId)
                    queryCount++
                }
                
                TracingHelper.endSection()
                TracingHelper.setCounter("ComplexQueryCount", queryCount)
            }
            
            println("✗ BAD COMPLEX: Executed $queryCount queries")
        }
    }
    
    /**
     * Test Case 4: Query in Loop for Aggregation
     * Tính toán thống kê cho từng department
     */
    suspend fun testAggregationQueryInLoop() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("BAD_QueryInLoop_Aggregation") {
            val departments = dao.getAllDepartments()
            var queryCount = 1 // count getAllDepartments
            
            for (dept in departments) {
                TracingHelper.beginSection("AggQuery_Dept_${dept.id}")
                
                val userCount = dao.countUsersByDepartment(dept.id)
                queryCount++
                
                TracingHelper.endSection()
            }
            
            TracingHelper.setCounter("AggQueryCount", queryCount)
            println("✗ BAD AGGREGATION: Executed $queryCount queries for ${departments.size} departments")
        }
    }
    
    /**
     * Test Case 5: Query in Loop with Updates
     * Update từng user một trong loop
     */
    suspend fun testUpdateQueryInLoop() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("BAD_QueryInLoop_Update") {
            val users = dao.getAllUsers()
            var queryCount = 1
            
            for (user in users) {
                TracingHelper.beginSection("Update_User_${user.id}")
                
                val updatedUser = user.copy(age = user.age + 1)
                dao.updateUser(updatedUser)
                queryCount++
                
                TracingHelper.endSection()
                TracingHelper.setCounter("UpdateQueryCount", queryCount)
            }
            
            println("✗ BAD UPDATE: Executed $queryCount update queries")
        }
    }
    
    /**
     * Test Case 6: Synchronous Query in Loop on Main Thread (WORST!)
     * WARNING: This will freeze UI
     */
    suspend fun testSyncQueryInLoop() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("BAD_QueryInLoop_Sync") {
            val userIds = (1L..30L).toList()
            var queryCount = 0
            
            for (userId in userIds) {
                TracingHelper.beginSection("SyncQuery_User_$userId")
                
                // Using synchronous query (blocks thread)
                val user = dao.getUserByIdSync(userId)
                queryCount++
                
                TracingHelper.endSection()
            }
            
            TracingHelper.setCounter("SyncQueryCount", queryCount)
            println("✗ BAD SYNC: Executed $queryCount synchronous queries")
        }
    }
    
    // ============ GOOD PATTERNS - Batch Queries ============
    
    /**
     * Test Case 7: Batch Query (Correct Way)
     * Lấy nhiều users trong 1 query
     */
    suspend fun testBatchQuery() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("GOOD_BatchQuery") {
            val userIds = (1L..50L).toList()
            
            TracingHelper.beginSection("Single_Batch_Query")
            val users = dao.getUsersByIds(userIds)
            TracingHelper.endSection()
            
            TracingHelper.setCounter("BatchQueryCount", 1)
            println("✓ GOOD: Executed 1 batch query for ${users.size} users")
        }
    }
    
    /**
     * Test Case 8: Complex Query with JOIN (Correct Way)
     * Sử dụng JOIN thay vì multiple queries
     */
    suspend fun testJoinQuery() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("GOOD_JoinQuery") {
            val departments = dao.getAllDepartments()
            var queryCount = 1
            
            for (dept in departments) {
                TracingHelper.beginSection("Join_Query_${dept.name}")
                
                // Single query with JOIN instead of multiple queries
                val users = dao.getUsersByDepartmentName(dept.name)
                queryCount++
                
                TracingHelper.endSection()
            }
            
            TracingHelper.setCounter("JoinQueryCount", queryCount)
            println("✓ GOOD JOIN: Executed $queryCount JOIN queries")
        }
    }
    
    /**
     * Test Case 9: Batch Update (Correct Way)
     * Update nhiều records trong 1 transaction
     */
    suspend fun testBatchUpdate() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("GOOD_BatchUpdate") {
            val users = dao.getAllUsers()
            
            TracingHelper.beginSection("Batch_Update")
            val updatedUsers = users.map { it.copy(age = it.age + 1) }
            dao.updateUsers(updatedUsers)
            TracingHelper.endSection()
            
            TracingHelper.setCounter("BatchUpdateCount", 1)
            println("✓ GOOD: Executed 1 batch update for ${users.size} users")
        }
    }
    
    /**
     * Test Case 10: Batch Insert (Correct Way)
     */
    suspend fun testBatchInsert() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("GOOD_BatchInsert") {
            val newUsers = (1..100).map {
                User(
                    name = "BatchUser$it",
                    email = "batch$it@test.com",
                    age = 20 + (it % 50),
                    departmentId = (it % 5).toLong() + 1
                )
            }
            
            TracingHelper.beginSection("Batch_Insert_100")
            dao.insertUsers(newUsers)
            TracingHelper.endSection()
            
            TracingHelper.setCounter("BatchInsertCount", 1)
            println("✓ GOOD: Executed 1 batch insert for 100 users")
        }
    }
    
    /**
     * Test Case 11: Mixed Bad and Good Patterns
     * Để so sánh performance
     */
    suspend fun testMixedPatterns() = withContext(Dispatchers.IO) {
        TracingHelper.traceSection("MIXED_Patterns") {
            // Bad: Query in loop
            TracingHelper.traceSection("Phase1_Bad") {
                for (i in 1L..20L) {
                    dao.getUserById(i)
                }
            }
            
            delay(100) // Small delay to separate in trace
            
            // Good: Batch query
            TracingHelper.traceSection("Phase2_Good") {
                dao.getUsersByIds((1L..20L).toList())
            }
            
            delay(100)
            
            // Bad again: Nested loops
            TracingHelper.traceSection("Phase3_Bad_Nested") {
                val users = dao.getUsersByIds((1L..10L).toList())
                for (user in users) {
                    dao.getOrdersByUserId(user.id)
                }
            }
        }
    }
}
