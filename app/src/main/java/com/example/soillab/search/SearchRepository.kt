package com.example.soillab.search.repo

import com.example.soillab.data.ReportDao
import javax.inject.Inject

// واجهة لتجميع كل البيانات القابلة للبحث
// في الوقت الحالي سنعيد استخدام ReportsRepository لأنه يوفر نفس البيانات
// ولكن من الجيد فصلها إذا تطور منطق البحث (مثلاً البحث في السيرفر)
typealias SearchRepository = com.example.soillab.reports.repo.ReportsRepository