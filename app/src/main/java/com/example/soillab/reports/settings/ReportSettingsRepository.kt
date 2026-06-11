package com.example.soillab.reports.settings

import android.content.Context
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportSettingsRepository @Inject constructor(private val context: Context) {
    fun getOrganizationProfile(): OrganizationProfile {
        // For now, return a default profile.
        // Later, this could be loaded from DataStore or another source.
        return OrganizationProfile(
            organizationName = "SOIL MASTER LABORATORY",
            logoPath = null
        )
    }
}
