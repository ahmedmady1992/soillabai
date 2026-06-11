package com.example.soillab.data

import kotlinx.serialization.Serializable

/**
 * Professional Engineering User Profile (Expanded for Enterprise)
 */
@Serializable
data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    
    // --- Professional Credentials ---
    val organization: String = "",
    val specialization: String = "", // e.g., Senior Geotechnical Engineer
    val licenseNumber: String = "",
    val phoneNumber: String = "",
    
    // --- Branding & Validation ---
    val signatureUrl: String? = null, // Path to signature image for reports
    val companyLogoUrl: String? = null, // Custom office logo for PDF headers
    val professionalBio: String = "",
    
    // --- Stats (Auto-populated from Firebase) ---
    val totalProjects: Int = 0,
    val totalReports: Int = 0,
    
    // --- Settings & Security ---
    val isCloudSyncEnabled: Boolean = true,
    val lastSyncTimestamp: Long = 0,
    val isAccountVerified: Boolean = false,
    
    // --- Subscription & Monetization ---
    val isProUser: Boolean = true,
    val subscriptionExpiry: Long? = null
)
