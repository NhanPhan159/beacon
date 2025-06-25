package com.example.dnm_beacon.constants

import com.example.dnm_beacon.BuildConfig

/**
 * Application constants
 */
object AppConstants {
    /**
     * Indicates if the app is running in development mode
     * This is automatically set based on the build type:
     * - true for debug builds
     * - false for release builds
     */
    val isDev: Boolean = BuildConfig.isDev

    /**
     * Application version name
     */
    val appVersion: String = BuildConfig.VERSION_NAME

    /**
     * Application version code
     */
    val appVersionCode: Int = BuildConfig.VERSION_CODE

    /**
     * Application package name
     */
    val packageName: String = BuildConfig.APPLICATION_ID
}