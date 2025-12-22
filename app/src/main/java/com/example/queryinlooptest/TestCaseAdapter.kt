package com.example.queryinlooptest

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

class TestCaseAdapter(
    private val testCases: List<TestCase>,
    private val onTestCaseClick: (TestCase) -> Unit
) : RecyclerView.Adapter<TestCaseAdapter.TestCaseViewHolder>() {
    
    inner class TestCaseViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardView: MaterialCardView = view.findViewById(R.id.cardView)
        val titleText: TextView = view.findViewById(R.id.titleText)
        val descriptionText: TextView = view.findViewById(R.id.descriptionText)
        
        fun bind(testCase: TestCase) {
            titleText.text = testCase.name
            descriptionText.text = testCase.description
            
            cardView.setOnClickListener {
                onTestCaseClick(testCase)
            }
            
            // Color coding
            when {
                testCase.name.contains("BAD") || testCase.name.contains("WORST") -> {
                    cardView.setCardBackgroundColor(0xFFFFEBEE.toInt()) // Light red
                }
                testCase.name.contains("GOOD") -> {
                    cardView.setCardBackgroundColor(0xFFE8F5E9.toInt()) // Light green
                }
                testCase.name.contains("Mixed") -> {
                    cardView.setCardBackgroundColor(0xFFFFF9C4.toInt()) // Light yellow
                }
                else -> {
                    cardView.setCardBackgroundColor(0xFFFFFFFF.toInt()) // White
                }
            }
        }
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TestCaseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_test_case, parent, false)
        return TestCaseViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: TestCaseViewHolder, position: Int) {
        holder.bind(testCases[position])
    }
    
    override fun getItemCount() = testCases.size
}
