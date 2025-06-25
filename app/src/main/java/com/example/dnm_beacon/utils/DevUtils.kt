package com.example.dnm_beacon.utils

import android.util.Log
import com.example.dnm_beacon.constants.AppConstants

/**
 * Development utilities for debugging and logging
 */
object DevUtils {

    /**
     * Log a debug message only in development mode
     */
    fun logD(tag: String, message: String) {
        if (AppConstants.isDev) {
            Log.d(tag, message)
        }
    }

    /**
     * Log an info message only in development mode
     */
    fun logI(tag: String, message: String) {
        if (AppConstants.isDev) {
            Log.i(tag, message)
        }
    }

    /**
     * Log a warning message only in development mode
     */
    fun logW(tag: String, message: String) {
        if (AppConstants.isDev) {
            Log.w(tag, message)
        }
    }

    /**
     * Log an error message only in development mode
     */
    fun logE(tag: String, message: String, throwable: Throwable? = null) {
        if (AppConstants.isDev) {
            Log.e(tag, message, throwable)
        }
    }

    /**
     * Print to console only in development mode
     */
    fun println(message: String) {
        if (AppConstants.isDev) {
            kotlin.io.println(message)
        }
    }

    /**
     * Execute a block of code only in development mode
     */
    inline fun devOnly(block: () -> Unit) {
        if (AppConstants.isDev) {
            block()
        }
    }

    /**
     * Execute a block of code only in production mode
     */
    inline fun prodOnly(block: () -> Unit) {
        if (!AppConstants.isDev) {
            block()
        }
    }
}