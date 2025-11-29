package com.example.soillab.reports.settings

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "organization_profile")
data class OrganizationProfile(
    @PrimaryKey(autoGenerate = false) val id: Int = 0,
    val clientTitle: String = "",
    val clientName: String = "",
    val clientLogoUri: String? = null,
    val consultantTitle: String = "",
    val consultantName: String = "",
    val consultantLogoUri: String? = null,
    val contractorTitle: String = "",
    val contractorName: String = "",
    val contractorLogoUri: String? = null,
    val reportMainTitle: String = "LABORATORY TEST REPORT",
    val footerTestedByTitle: String = "Tested By",
    val footerCheckedByTitle: String = "Checked By",
    val footerApprovedByTitle: String = "Approved By"
)