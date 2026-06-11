package com.example.soillab.reports.settings

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Entity(tableName = "organization_profile")
@Serializable
data class OrganizationProfile(
    @PrimaryKey val id: Int = 0,
    val organizationName: String = "Soil Master", // ✅ تم اعتماد هذا الاسم بدلاً من name
    val logoPath: String? = null,
    val clientTitle: String = "Kingdom of Saudi Arabia\nMinistry of Transport",
    val clientName: String = "General Dept. of Quality",
    val clientLogoUri: String? = null,
    val consultantTitle: String = "Engineering Consultant",
    val consultantName: String = "",
    val consultantLogoUri: String? = null,
    val contractorTitle: String = "Contractor / Laboratory",
    val contractorName: String = "",
    val contractorLogoUri: String? = null,
    val reportMainTitle: String = "MRTDM 204",
    // 🟢 تم إضافة الحقل المفقود
    val reportSubTitle: String = "Sieve Analysis of Fine and Coarse Aggregates",
    val footerTestedByTitle: String = "Checked By M.E Contractor",
    val footerCheckedByTitle: String = "Consultant M.I",
    val footerApprovedByTitle: String = "Consultant M.E"
)
