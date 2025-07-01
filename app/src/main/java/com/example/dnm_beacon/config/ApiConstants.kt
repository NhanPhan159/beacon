package com.example.dnm_beacon.config

import com.example.dnm_beacon.constants.AppConstants

object ApiConstants {
    // Base URLs for different environments/services
//     const val SYNC_BASE_URL = "https://ibeacon-dnmuseum-staging.grayisland-0cfc502c.southeastasia.azurecontainerapps.io"
//     const val API_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYWRtaW4iLCJkZXBsb3ltZW50Ijoic3RhZ2luZyIsImV4cCI6MTc4MDM1MTIzNC4xMDA1OTZ9.zF10iZNVTM53vvW7NtgKuy3cd5cqhKIFJLND_9q_aDk"
//    const val SYNC_BASE_URL = "https://ibeacon-dnmuseum.grayisland-0cfc502c.southeastasia.azurecontainerapps.io"
//    const val API_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYWRtaW4iLCJkZXBsb3ltZW50IjoicHJvZHVjdGlvbiJ9.RZuVoKD-baJvZSs8acBUZianxS2qPY0ea86tL5sq-zA"

    // check if AppConstants.isDev is true, then use the staging URL, otherwise use the production URL
//    const var SYNC_BASE_URL = AppConstants.isDev ?
//        "https://ibeacon-dnmuseum-staging.grayisland-0cfc502c.southeastasia.azurecontainerapps.io" :
//        "https://ibeacon-dnmuseum.grayisland-0cfc502c.southeastasia.azurecontainerapps.io"

    val SYNC_BASE_URL: String = if (AppConstants.isDev) {
        "https://ibeacon-dnmuseum-staging.grayisland-0cfc502c.southeastasia.azurecontainerapps.io"
    } else {
        "https://ibeacon-dnmuseum.grayisland-0cfc502c.southeastasia.azurecontainerapps.io"
    }

    val API_TOKEN: String = if (AppConstants.isDev) {
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYWRtaW4iLCJkZXBsb3ltZW50Ijoic3RhZ2luZyIsImV4cCI6MTc4MDM1MTIzNC4xMDA1OTZ9.zF10iZNVTM53vvW7NtgKuy3cd5cqhKIFJLND_9q_aDk"
    } else {
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYWRtaW4iLCJkZXBsb3ltZW50IjoicHJvZHVjdGlvbiJ9.RZuVoKD-baJvZSs8acBUZianxS2qPY0ea86tL5sq-zA"
    }

    // Chatbot Base URL - you'll need to replace this with your actual chatbot URL
    val CHATBOT_BASE_URL: String = if (AppConstants.isDev) {
        "https://chatbot-dnmuseum.grayisland-0cfc502c.southeastasia.azurecontainerapps.io/" // Replace with actual staging URL
    } else {
        "https://chatbot-dnmuseum.grayisland-0cfc502c.southeastasia.azurecontainerapps.io/" // Replace with actual production URL
    }

    // Chatbot Access Token (replace with your actual token)
    const val CHATBOT_ACCESS_TOKEN: String = "5364D0CE40E947B58B6348DC64BF9277"

    // API Endpoints
    object Endpoints {
        const val SYNC = "/api/sync/pull"
        
        // Assistant endpoints
        const val GET_CLIENT_ID = "/api/getClientId/{accessToken}"
        const val ASK = "/api/ask/{accessToken}"
        const val GET_IMAGES = "/api/getImages/{accessToken}"
        const val GET_SUGGESTIONS = "/api/getSuggestions/{accessToken}"
        const val SEND_VISITED_POINT = "/api/peripherals/{macAddress}/suggestions"
    }
    
    // Request timeouts
    const val CONNECTION_TIMEOUT = 30L // seconds
    const val READ_TIMEOUT = 30L // seconds
    const val WRITE_TIMEOUT = 30L // seconds
} 