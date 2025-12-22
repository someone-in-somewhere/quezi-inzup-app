# Test Scenarios Documentation

## 📋 Tổng Quan

App này bao gồm **12 test scenarios** được thiết kế để minh họa và so sánh các database query patterns khác nhau.

---

## 🔴 BAD PATTERNS - Anti-patterns (Scenarios 1-6)

### Test Case 1: Basic Query in Loop
**Description:** N+1 Problem cơ bản nhất

**Code Pattern:**
```kotlin
for (userId in userIds) {
    val user = dao.getUserById(userId)  // ❌ Query trong loop
}
```

**Characteristics:**
- 50 separate queries
- Duration: ~500-800ms
- Trace pattern: 50 consecutive `Query_User_*` slices
- Counter: QueryCount increments 50 times

**Expected Trace:**
```
BAD_QueryInLoop_Basic
├─ Query_User_1  (10ms)
├─ Query_User_2  (11ms)
├─ Query_User_3  (12ms)
│  ... (47 more)
└─ Query_User_50 (13ms)
```

---

### Test Case 2: Nested Query in Loop
**Description:** Double N+1 - Queries trong queries

**Code Pattern:**
```kotlin
for (userId in userIds) {
    val user = dao.getUserById(userId)           // Query 1
    val department = dao.getDepartmentById(...)  // Query 2
}
```

**Characteristics:**
- 60 queries (30 users × 2 queries)
- Duration: ~800-1200ms
- Nested trace sections
- 2 counters incrementing

**Expected Trace:**
```
BAD_QueryInLoop_Nested
├─ NestedQuery_User_1
│  ├─ Get User (12ms)
│  └─ Get Department (8ms)
├─ NestedQuery_User_2
│  ├─ Get User (11ms)
│  └─ Get Department (7ms)
...
```

---

### Test Case 3: Complex Query in Loop
**Description:** Triple nested - User → Orders → Products

**Code Pattern:**
```kotlin
for (userId in userIds) {
    val user = dao.getUserById(userId)
    val orders = dao.getOrdersByUserId(userId)
    for (order in orders) {
        val product = dao.getProductById(order.productId)
    }
}
```

**Characteristics:**
- 100+ queries
- Duration: ~1500-2000ms
- Multiple nesting levels
- Worst performance

**Expected Trace:**
```
BAD_QueryInLoop_Complex
├─ ComplexQuery_User_1
│  ├─ Get User
│  ├─ Get Orders (returns 5 orders)
│  └─ For each order:
│     ├─ Get Product_1
│     ├─ Get Product_2
│     ... (5 product queries)
...
```

---

### Test Case 4: Aggregation Query in Loop
**Description:** COUNT queries trong loop thay vì GROUP BY

**Code Pattern:**
```kotlin
for (dept in departments) {
    val count = dao.countUsersByDepartment(dept.id)  // ❌
}
```

**Characteristics:**
- 5 queries (1 per department)
- Duration: ~100-200ms
- Could be 1 query with GROUP BY

**Better Alternative:**
```sql
SELECT departmentId, COUNT(*) 
FROM users 
GROUP BY departmentId
```

---

### Test Case 5: Update Query in Loop
**Description:** Update từng record một

**Code Pattern:**
```kotlin
for (user in users) {
    dao.updateUser(user.copy(age = user.age + 1))  // ❌
}
```

**Characteristics:**
- 100 UPDATE queries
- Duration: ~800-1500ms
- Heavy transaction overhead

---

### Test Case 6: Sync Query in Loop (WORST!)
**Description:** Blocking synchronous queries

**Code Pattern:**
```kotlin
for (userId in userIds) {
    val user = dao.getUserByIdSync(userId)  // ❌ Blocks thread
}
```

**Characteristics:**
- 30 blocking queries
- Freezes UI
- Duration: ~600-1000ms
- No coroutine benefits

**Why it's worst:**
- Blocks calling thread
- No concurrent execution
- Worst user experience

---

## 🟢 GOOD PATTERNS - Optimized (Scenarios 7-10)

### Test Case 7: Batch Query
**Description:** Single query với WHERE IN clause

**Code Pattern:**
```kotlin
val users = dao.getUsersByIds(userIds)  // ✅ 1 query
```

**SQL Generated:**
```sql
SELECT * FROM users 
WHERE id IN (1, 2, 3, ..., 50)
```

**Characteristics:**
- 1 query for 50 users
- Duration: ~20-50ms
- **25-40x faster than Test 1**

**Expected Trace:**
```
GOOD_BatchQuery
└─ Single_Batch_Query (25ms)
```

**Comparison:**
```
Test 1 (BAD):  |_|_|_|_|_|_|_|... (50 queries, 600ms)
Test 7 (GOOD): |___________________| (1 query, 25ms)
```

---

### Test Case 8: JOIN Query
**Description:** SQL JOIN thay vì multiple queries

**Code Pattern:**
```kotlin
val users = dao.getUsersByDepartmentName(deptName)  // ✅
```

**SQL Generated:**
```sql
SELECT users.* FROM users 
INNER JOIN departments ON users.departmentId = departments.id 
WHERE departments.name = ?
```

**Characteristics:**
- 5 JOIN queries (1 per department)
- Duration: ~80-150ms
- Better than nested queries

**vs Test Case 2:**
- Test 2: 60 queries (nested)
- Test 8: 5 queries (JOIN)
- **12x fewer queries**

---

### Test Case 9: Batch Update
**Description:** Bulk update operation

**Code Pattern:**
```kotlin
val updatedUsers = users.map { it.copy(age = it.age + 1) }
dao.updateUsers(updatedUsers)  // ✅ Batch update
```

**Characteristics:**
- 1 transaction for 100 updates
- Duration: ~30-80ms
- **10-50x faster than Test 5**

**Implementation:**
```kotlin
@Update
suspend fun updateUsers(users: List<User>)  // Room handles batching
```

---

### Test Case 10: Batch Insert
**Description:** Bulk insert 100 records

**Code Pattern:**
```kotlin
dao.insertUsers(newUsers)  // ✅ Single transaction
```

**Characteristics:**
- 1 transaction for 100 inserts
- Duration: ~40-100ms
- Atomic operation

---

## 🟡 MIXED PATTERNS (Scenario 11)

### Test Case 11: Mixed Patterns
**Description:** Direct comparison of bad vs good

**Flow:**
```
Phase 1 (BAD):  Query in loop for 20 users
  ↓ 100ms gap
Phase 2 (GOOD): Batch query for same 20 users  
  ↓ 100ms gap
Phase 3 (BAD):  Nested loop for orders
```

**Purpose:**
- Side-by-side comparison
- Visual performance difference
- Clear before/after in same trace

**Expected Timeline:**
```
[Phase1_Bad]     [gap]  [Phase2_Good]  [gap]  [Phase3_Bad_Nested]
|_|_|_|_|_|_|    ----   |____________|  ----   |_|_|_|_|_|
  200ms                      30ms                 150ms
```

---

## 📊 UTILITY (Scenarios 0, 12)

### Test Case 0: Seed Database
**Description:** Initialize database with test data

**Data Created:**
- 5 Departments
- 5 Categories  
- 100 Users
- 50 Products
- 200 Orders

**Duration:** ~100-300ms

**Must run first!**

---

### Test Case 12: Show DB Stats
**Description:** Display current database state

**Output:**
```
Database Statistics:
- Users: 100
- Departments: 5
- Products: 50
- Orders: 200
- Categories: 5
```

---

## 📈 Performance Comparison Table

| Test # | Type | Queries | Duration | Pattern |
|--------|------|---------|----------|---------|
| 1 | BAD | 50 | ~600ms | N+1 |
| 2 | BAD | 60 | ~1000ms | Nested N+1 |
| 3 | BAD | 100+ | ~1800ms | Triple Nested |
| 4 | BAD | 5 | ~150ms | Loop Aggregation |
| 5 | BAD | 100 | ~1200ms | Loop Update |
| 6 | WORST | 30 | ~800ms | Sync Loop |
| 7 | GOOD | 1 | ~25ms | Batch |
| 8 | GOOD | 5 | ~100ms | JOIN |
| 9 | GOOD | 1 | ~50ms | Batch Update |
| 10 | GOOD | 1 | ~60ms | Batch Insert |

**Key Ratios:**
- Test 1 vs 7: **24x slower** (BAD)
- Test 2 vs 8: **10x slower** (BAD)
- Test 5 vs 9: **24x slower** (BAD)

---

## 🔍 Detection Signatures

### Query in Loop Signatures:

1. **Pattern in Trace:**
   - Multiple consecutive slices with similar names
   - Names with sequential numbers: `Query_User_1`, `Query_User_2`, ...
   - Regular time gaps between queries

2. **Counter Behavior:**
   - Linear increments (1, 2, 3, ..., 50)
   - Steep slope in counter graph
   - Many increments in short time

3. **Duration Profile:**
   - Many short duration slices (~10-20ms each)
   - Total duration is sum of all slices
   - No single dominant slice

4. **SQL Pattern:**
   ```sql
   SELECT ... WHERE id = ?  -- Repeated 50 times
   ```

### Batch Query Signatures:

1. **Pattern in Trace:**
   - Single thick slice
   - One trace section
   - Clean timeline

2. **Counter Behavior:**
   - Single increment
   - Flat line → vertical jump → flat line

3. **Duration Profile:**
   - One longer slice (~20-50ms)
   - Better total duration
   - Efficient execution

4. **SQL Pattern:**
   ```sql
   SELECT ... WHERE id IN (?, ?, ?, ...)  -- Once
   ```

---

## 💡 Best Practices Demonstrated

### ✅ DO:
1. Use batch queries (WHERE IN)
2. Use JOINs for relationships
3. Use bulk operations for updates/inserts
4. Use transactions appropriately
5. Use async/suspend functions

### ❌ DON'T:
1. Query in loops (N+1)
2. Nested queries in loops
3. Individual updates in loops
4. Synchronous blocking queries
5. Skip transactions for bulk ops

---

## 🎯 Use Cases for Each Test

| Test | Use Case |
|------|----------|
| 1-6 | Negative examples for detection training |
| 7-10 | Positive examples of good patterns |
| 11 | Direct comparison in same trace |
| 0 | Setup for all tests |
| 12 | Verification of database state |

---

## 📝 Notes

- Each test is independent (can run in any order after seeding)
- Tests can be run multiple times
- Results may vary by device performance
- Actual durations depend on:
  - Device CPU/memory
  - Database state
  - Background processes
  - Android version

---

**Recommendation:** Run test sequence 1→7→2→8→3 for best comparison visualization in Perfetto.
