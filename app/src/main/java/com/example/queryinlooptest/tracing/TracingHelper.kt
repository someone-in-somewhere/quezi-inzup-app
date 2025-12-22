package com.example.queryinlooptest.tracing

import android.content.Context
import androidx.tracing.Trace
import androidx.tracing.trace
import androidx.tracing.perfetto.PerfettoSdkTrace
import androidx.tracing.perfetto.jni.PerfettoNative

object TracingHelper {
    private var isInitialized = false
    
    fun initialize(context: Context) {
        if (!isInitialized) {
            try {
                PerfettoSdkTrace.enable(context)
                isInitialized = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    inline fun <T> traceSection(sectionName: String, block: () -> T): T {
        return trace(sectionName) {
            block()
        }
    }
    
    fun beginSection(name: String) {
        Trace.beginSection(name)
    }
    
    fun endSection() {
        Trace.endSection()
    }
    
    // Trace async operations
    fun beginAsyncSection(name: String, cookie: Int) {
        Trace.beginAsyncSection(name, cookie)
    }
    
    fun endAsyncSection(name: String, cookie: Int) {
        Trace.endAsyncSection(name, cookie)
    }
    
    // Set counter for tracking query counts
    fun setCounter(name: String, value: Int) {
        Trace.setCounter(name, value.toLong())
    }
}
