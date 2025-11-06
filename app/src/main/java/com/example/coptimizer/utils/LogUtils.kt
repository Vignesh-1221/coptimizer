package com.example.coptimizer.utils

import android.util.Log
import com.example.coptimizer.BuildConfig

object LogUtils {
    
    private const val DEFAULT_TAG = "Coptimizer"
    
    @JvmStatic
    fun d(tag: String = DEFAULT_TAG, message: String) {
        if (BuildConfig.DEBUG_LOGGING) {
            Log.d(tag, message)
        }
    }
    
    @JvmStatic
    fun v(tag: String = DEFAULT_TAG, message: String) {
        if (BuildConfig.DEBUG_LOGGING) {
            Log.v(tag, message)
        }
    }
    
    @JvmStatic
    fun i(tag: String = DEFAULT_TAG, message: String) {
        Log.i(tag, message)
    }
    
    @JvmStatic
    fun w(tag: String = DEFAULT_TAG, message: String) {
        Log.w(tag, message)
    }
    
    @JvmStatic
    fun e(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
    }
    
    @JvmStatic
    fun wtf(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        Log.wtf(tag, message, throwable)
    }
}
