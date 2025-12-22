package com.example.queryinlooptest

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.queryinlooptest.data.AppDatabase
import com.example.queryinlooptest.data.DataSeeder
import com.example.queryinlooptest.scenarios.QueryTestScenarios
import com.example.queryinlooptest.tracing.TracingHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.textview.MaterialTextView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    
    private lateinit var database: AppDatabase
    private lateinit var scenarios: QueryTestScenarios
    private lateinit var seeder: DataSeeder
    
    private lateinit var statusText: MaterialTextView
    private lateinit var recyclerView: RecyclerView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        // Initialize database
        database = AppDatabase.getDatabase(applicationContext)
        scenarios = QueryTestScenarios(database.userDao())
        seeder = DataSeeder(database.userDao())
        
        // Initialize Perfetto tracing
        TracingHelper.initialize(applicationContext)
        
        // Setup UI
        setupUI()
        
        // Show instructions
        showInstructions()
    }
    
    private fun setupUI() {
        statusText = findViewById(R.id.statusText)
        recyclerView = findViewById(R.id.testCaseRecyclerView)
        
        val testCases = listOf(
            TestCase("0. Seed Database", "Initialize database with test data") {
                seedDatabase()
            },
            TestCase("1. Basic Query in Loop (BAD)", "N+1 problem - 50 separate queries") {
                scenarios.testBasicQueryInLoop()
            },
            TestCase("2. Nested Query in Loop (BAD)", "Double N+1 - User + Department") {
                scenarios.testNestedQueryInLoop()
            },
            TestCase("3. Complex Query in Loop (BAD)", "Triple nested - User + Orders + Products") {
                scenarios.testComplexQueryInLoop()
            },
            TestCase("4. Aggregation Query in Loop (BAD)", "Count queries in loop") {
                scenarios.testAggregationQueryInLoop()
            },
            TestCase("5. Update Query in Loop (BAD)", "Individual updates") {
                scenarios.testUpdateQueryInLoop()
            },
            TestCase("6. Sync Query in Loop (WORST)", "Blocking queries - will freeze") {
                scenarios.testSyncQueryInLoop()
            },
            TestCase("7. Batch Query (GOOD)", "Single query with WHERE IN") {
                scenarios.testBatchQuery()
            },
            TestCase("8. JOIN Query (GOOD)", "Using SQL JOIN") {
                scenarios.testJoinQuery()
            },
            TestCase("9. Batch Update (GOOD)", "Bulk update operation") {
                scenarios.testBatchUpdate()
            },
            TestCase("10. Batch Insert (GOOD)", "Bulk insert 100 records") {
                scenarios.testBatchInsert()
            },
            TestCase("11. Mixed Patterns", "Compare bad vs good patterns") {
                scenarios.testMixedPatterns()
            },
            TestCase("12. Show DB Stats", "Display current database state") {
                showDatabaseStats()
            }
        )
        
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = TestCaseAdapter(testCases) { testCase ->
            runTestCase(testCase)
        }
    }
    
    private fun runTestCase(testCase: TestCase) {
        lifecycleScope.launch {
            try {
                updateStatus("🔄 Running: ${testCase.name}")
                
                val startTime = System.currentTimeMillis()
                testCase.action()
                val duration = System.currentTimeMillis() - startTime
                
                updateStatus("✅ Completed: ${testCase.name}\nDuration: ${duration}ms")
                Toast.makeText(
                    this@MainActivity,
                    "Test completed in ${duration}ms",
                    Toast.LENGTH_SHORT
                ).show()
                
            } catch (e: Exception) {
                updateStatus("❌ Error: ${e.message}")
                Toast.makeText(
                    this@MainActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                e.printStackTrace()
            }
        }
    }
    
    private fun seedDatabase() {
        lifecycleScope.launch {
            updateStatus("🌱 Seeding database...")
            seeder.seedDatabase()
            val stats = seeder.getDatabaseStats()
            updateStatus("✅ Database seeded!\n\n$stats")
        }
    }
    
    private fun showDatabaseStats() {
        lifecycleScope.launch {
            val stats = seeder.getDatabaseStats()
            updateStatus("📊 Current Database State:\n\n$stats")
        }
    }
    
    private fun updateStatus(message: String) {
        runOnUiThread {
            statusText.text = message
        }
    }
    
    private fun showInstructions() {
        val instructions = """
            📱 Query-in-Loop Test App
            
            🎯 Purpose: Generate Perfetto traces for query pattern analysis
            
            📝 Instructions:
            1. Run 'Seed Database' first
            2. Start Perfetto/Systrace recording:
               adb shell perfetto -o /data/misc/perfetto-traces/trace
            3. Run test cases (1-11)
            4. Stop Perfetto recording
            5. Pull trace: adb pull /data/misc/perfetto-traces/trace
            6. Open in ui.perfetto.dev
            
            🔴 Bad Patterns (1-6): Multiple queries
            🟢 Good Patterns (7-10): Optimized queries
            🟡 Mixed (11): Comparison
            
            Tap any test case to run it.
        """.trimIndent()
        
        updateStatus(instructions)
    }
}

data class TestCase(
    val name: String,
    val description: String,
    val action: suspend () -> Unit
)
