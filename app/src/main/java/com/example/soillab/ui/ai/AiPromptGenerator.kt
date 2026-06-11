package com.example.soillab.ui.ai

import com.example.soillab.ui.ai.request.TestAnalysisRequest
import java.util.Locale

object AiPromptGenerator {

    /**
     * Standardized structure instructions for the AI
     */
    private fun getMarkdownStructureDirective(isArabic: Boolean): String {
        return if (isArabic) {
            """
                [توجيه هيكلي صارم: يجب أن تكون الإجابة مقسمة إلى الأقسام التالية فقط]
                ### 1. الملخص التنفيذي (Executive Summary)
                ### 2. التحليل الفني (Technical Analysis)
                ### 3. التوصيات الهندسية (Engineering Recommendations)
            """.trimIndent()
        } else {
            """
                [CRITICAL STRUCTURE DIRECTIVE: Your response MUST be divided into these sections ONLY]
                ### 1. Executive Summary
                ### 2. Technical Analysis
                ### 3. Engineering Recommendations
            """.trimIndent()
        }
    }

    fun generatePrompt(request: TestAnalysisRequest, languageCode: String): String {
        val isArabic = languageCode == "ar"
        val structure = getMarkdownStructureDirective(isArabic)
        
        val body = when (request) {
            is TestAnalysisRequest.SieveAnalysis -> generateSievePrompt(request, isArabic)
            is TestAnalysisRequest.AtterbergLimits -> generateAtterbergPrompt(request, isArabic)
            is TestAnalysisRequest.Proctor -> generateProctorPrompt(request, isArabic)
            is TestAnalysisRequest.CBR -> generateCbrPrompt(request, isArabic)
            is TestAnalysisRequest.FieldDensity -> generateFieldDensityPrompt(request, isArabic)
            is TestAnalysisRequest.ShearStrength -> generateShearPrompt(request, isArabic)
            is TestAnalysisRequest.SpecificGravity -> generateSgPrompt(request, isArabic)
            is TestAnalysisRequest.Hydrometer -> generateHydrometerPrompt(request, isArabic)
            is TestAnalysisRequest.Consolidation -> generateConsolidationPrompt(request, isArabic)
            is TestAnalysisRequest.Permeability -> generatePermeabilityPrompt(request, isArabic)
            is TestAnalysisRequest.AggregateQuality -> generateAggQualityPrompt(request, isArabic)
            is TestAnalysisRequest.AdvancedGeotechnical -> generateAdvancedPrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltMarshall -> generateMarshallPrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltMarshallDesign -> generateMarshallDesignPrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltGmm -> generateGmmPrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltExtraction -> generateExtractionPrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltCore -> generateCorePrompt(request, isArabic)
            is TestAnalysisRequest.DCP -> generateDcpPrompt(request, isArabic)
            is TestAnalysisRequest.RelativeDensity -> generateRelativeDensityPrompt(request, isArabic)
            is TestAnalysisRequest.ResilientModulus -> generateResilientPrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltSprayRate -> generateSprayRatePrompt(request, isArabic)
            is TestAnalysisRequest.ExtractedSieve -> generateExtractedSievePrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltTSR -> generateTsrPrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltSGC -> generateSgcPrompt(request, isArabic)
            is TestAnalysisRequest.AsphaltAggregateBlend -> generateBlendPrompt(request, isArabic)
        }

        return "$structure\n\n$body"
    }

    private fun generateSievePrompt(r: TestAnalysisRequest.SieveAnalysis, isArabic: Boolean): String {
        val rGravel = String.format(Locale.US, "%.1f", r.gravel)
        val rSand = String.format(Locale.US, "%.1f", r.sand)
        val rFines = String.format(Locale.US, "%.1f", r.fines)
        
        val sieveDetails = if (r.sieveData.isNotEmpty()) {
            val header = if (isArabic) "\nتفاصيل المناخل (Gradation):\n" else "\nGradation Details:\n"
            header + r.sieveData.joinToString("\n") { 
                "- ${it.name} (${it.sizeMm}mm): ${String.format(Locale.US, "%.1f", it.percentPassing)}%"
            }
        } else ""

        return if (isArabic) {
            """
                حلل البيانات المخبرية التالية وقدم تقييماً جيوتقنياً دقيقاً:
                1. التصنيف المستنتج (AASHTO): ${r.classification}
                2. المكونات الأساسية: حصى ($rGravel%)، رمل ($rSand%)، نواعم ($rFines%)
                3. المعاملات الهندسية: Cu = ${r.cu?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}, Cc = ${r.cc?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}
                $sieveDetails
            """.trimIndent()
        } else {
            """
                Analyze the following laboratory data and provide a precise geotechnical assessment:
                1. Derived Classification (AASHTO): ${r.classification}
                2. Core Components: Gravel ($rGravel%), Sand ($rSand%), Fines ($rFines%)
                3. Engineering Parameters: Cu = ${r.cu?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}, Cc = ${r.cc?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}
                $sieveDetails
            """.trimIndent()
        }
    }

    private fun generateAtterbergPrompt(r: TestAnalysisRequest.AtterbergLimits, isArabic: Boolean): String {
        return if (isArabic) {
            """
                حلل نتائج حدود أتربرج التالية:
                - حد السيولة (LL): ${r.liquidLimit ?: "N/A"}%
                - حد اللدونة (PL): ${r.plasticLimit ?: "N/A"}%
                - دليل اللدونة (PI): ${r.plasticityIndex ?: "N/A"}%
                - التصنيف المقترح: ${r.classification}
            """.trimIndent()
        } else {
            """
                Analyze the following Atterberg Limits results:
                - Liquid Limit (LL): ${r.liquidLimit ?: "N/A"}%
                - Plastic Limit (PL): ${r.plasticLimit ?: "N/A"}%
                - Plasticity Index (PI): ${r.plasticityIndex ?: "N/A"}%
                - Suggested Classification: ${r.classification}
            """.trimIndent()
        }
    }

    private fun generateProctorPrompt(r: TestAnalysisRequest.Proctor, isArabic: Boolean): String {
        return if (isArabic) {
            """
                حلل نتائج اختبار بروكتور (${r.type}):
                - أقصى كثافة جافة (MDD): ${String.format(Locale.US, "%.3f", r.mdd)} g/cm³
                - محتوى الرطوبة الأمثل (OMC): ${String.format(Locale.US, "%.1f", r.omc)}%
            """.trimIndent()
        } else {
            """
                Analyze the following Proctor Test results (${r.type}):
                - Maximum Dry Density (MDD): ${String.format(Locale.US, "%.3f", r.mdd)} g/cm³
                - Optimum Moisture Content (OMC): ${String.format(Locale.US, "%.1f", r.omc)}%
            """.trimIndent()
        }
    }

    private fun generateCbrPrompt(r: TestAnalysisRequest.CBR, isArabic: Boolean): String {
        val type = if (r.isDesign) (if (isArabic) "تصميمي" else "Design") else (if (isArabic) "نقطة واحدة" else "Single Point")
        return if (isArabic) {
            """
                حلل نتائج اختبار (CBR) التالي:
                - نوع الاختبار: $type
                - قيمة الـ CBR: ${String.format(Locale.US, "%.1f", r.cbrValue)}%
                - نسبة الانتفاخ (Swell): ${r.swell?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}%
                - محتوى الرطوبة: ${r.moisture}%
                - الكثافة الجافة: ${r.density} g/cm³
            """.trimIndent()
        } else {
            """
                Analyze the following CBR test results:
                - Test Type: $type
                - CBR Value: ${String.format(Locale.US, "%.1f", r.cbrValue)}%
                - Swell Percentage: ${r.swell?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}%
                - Moisture Content: ${r.moisture}%
                - Dry Density: ${r.density} g/cm³
            """.trimIndent()
        }
    }

    private fun generateFieldDensityPrompt(r: TestAnalysisRequest.FieldDensity, isArabic: Boolean): String {
        return if (isArabic) {
            """
                حلل نتائج اختبار الكثافة الحقلية:
                - الكثافة الجافة الحقلية: ${String.format(Locale.US, "%.3f", r.dryDensity)} g/cm³
                - محتوى الرطوبة الحقلي: ${String.format(Locale.US, "%.1f", r.moisture)}%
                - نسبة الدمك المحققة: ${r.compactionPercent?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"}%
                - نسبة الدمك المطلوبة: ${r.requiredCompaction}%
            """.trimIndent()
        } else {
            """
                Analyze the following Field Density results:
                - Field Dry Density: ${String.format(Locale.US, "%.3f", r.dryDensity)} g/cm³
                - Field Moisture Content: ${String.format(Locale.US, "%.1f", r.moisture)}%
                - Achieved Compaction: ${r.compactionPercent?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"}%
                - Required Compaction: ${r.requiredCompaction}%
            """.trimIndent()
        }
    }

    private fun generateShearPrompt(r: TestAnalysisRequest.ShearStrength, isArabic: Boolean): String {
        return if (isArabic) {
            """
                حلل نتائج اختبار مقاومة القص (${r.testType}):
                - التماسك (c): ${r.cohesion?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"} kPa
                - زاوية الاحتكاك الداخلي (φ): ${r.frictionAngle?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"}°
                ${r.peakStress?.let { "- أقصى إجهاد (Peak Stress): ${String.format(Locale.US, "%.1f", it)} kPa" } ?: ""}
            """.trimIndent()
        } else {
            """
                Analyze the following Shear Strength results (${r.testType}):
                - Cohesion (c): ${r.cohesion?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"} kPa
                - Friction Angle (φ): ${r.frictionAngle?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"}°
                ${r.peakStress?.let { "- Peak Stress: ${String.format(Locale.US, "%.1f", it)} kPa" } ?: ""}
            """.trimIndent()
        }
    }

    private fun generateSgPrompt(r: TestAnalysisRequest.SpecificGravity, isArabic: Boolean): String {
        val trialsTable = r.trials.joinToString("\n") { 
            "| ${it.massPycnometerWater} | ${it.massPycnometerSoilWater} | ${it.massPycnometerSoil} | ${String.format(Locale.US, "%.1f", it.temperature)} |"
        }
        return if (isArabic) {
            """
                حلل نتائج اختبار الوزن النوعي (ASTM D854):
                - متوسط الوزن النوعي (Gs): ${r.meanGs}
                - الانحراف المعياري: ${r.stdDev}
                بيانات المحاولات:
                $trialsTable
            """.trimIndent()
        } else {
            """
                Analyze the following Specific Gravity (ASTM D854) results:
                - Mean Specific Gravity (Gs): ${r.meanGs}
                - Standard Deviation: ${r.stdDev}
                Trial Data:
                $trialsTable
            """.trimIndent()
        }
    }

    private fun generateHydrometerPrompt(r: TestAnalysisRequest.Hydrometer, isArabic: Boolean): String {
        val pointsTable = r.resultPoints.joinToString("\n") { 
            "| ${it.reading.elapsedTime} | ${String.format(Locale.US, "%.4f", it.particleDiameter)} | ${String.format(Locale.US, "%.1f", it.percentFiner)} |"
        }
        return if (isArabic) {
            """
                حلل بيانات اختبار الهيدروميتر (ASTM D7928):
                - وزن العينة الجاف: ${r.soilWeight} جم
                - الوزن النوعي (Gs): ${r.gs}
                - درجة حرارة الاختبار: ${r.testTemp} °C
                بيانات الترسيب:
                $pointsTable
            """.trimIndent()
        } else {
            """
                Analyze the following Hydrometer Analysis (ASTM D7928) dataset:
                - Dry Soil Weight: ${r.soilWeight} g
                - Specific Gravity (Gs): ${r.gs}
                - Test Temperature: ${r.testTemp} °C
                Sedimentation Sequence:
                $pointsTable
            """.trimIndent()
        }
    }

    private fun generateConsolidationPrompt(r: TestAnalysisRequest.Consolidation, isArabic: Boolean): String {
        return if (isArabic) {
            """
                حلل نتائج اختبار التضاغط (Consolidation Test):
                - معامل الانضغاط (Cc): ${String.format(Locale.US, "%.3f", r.cc)}
                - ضغط ما قبل التصلب (Pc): ${String.format(Locale.US, "%.1f", r.pc)} kPa
                - نسبة الفراغات الابتدائية (e₀): ${String.format(Locale.US, "%.3f", r.initialVoidRatio)}
                ${r.cr?.let { "- معامل إعادة الانضغاط (Cr): ${String.format(Locale.US, "%.3f", it)}" } ?: ""}
            """.trimIndent()
        } else {
            """
                Analyze the following Consolidation Test results:
                - Compression Index (Cc): ${String.format(Locale.US, "%.3f", r.cc)}
                - Preconsolidation Pressure (Pc): ${String.format(Locale.US, "%.1f", r.pc)} kPa
                - Initial Void Ratio (e₀): ${String.format(Locale.US, "%.3f", r.initialVoidRatio)}
                ${r.cr?.let { "- Recompression Index (Cr): ${String.format(Locale.US, "%.3f", it)}" } ?: ""}
            """.trimIndent()
        }
    }

    private fun generatePermeabilityPrompt(r: TestAnalysisRequest.Permeability, isArabic: Boolean): String {
        val df = java.text.DecimalFormat("0.00E0")
        return if (isArabic) {
            """
                حلل نتائج اختبار النفاذية:
                - نوع الاختبار: ${r.testType}
                - معامل النفاذية المحقق (k): ${df.format(r.k)} cm/s
            """.trimIndent()
        } else {
            """
                Analyze the following Permeability Test results:
                - Test Method: ${r.testType}
                - Permeability Coefficient (k): ${df.format(r.k)} cm/s
            """.trimIndent()
        }
    }

    private fun generateAggQualityPrompt(r: TestAnalysisRequest.AggregateQuality, isArabic: Boolean): String {
        return if (isArabic) {
            """
                حلل نتائج اختبار جودة الركام (${r.testName}):
                - القيمة المحققة: ${String.format(Locale.US, "%.1f", r.resultValue)}${r.unit}
                - حالة المطابقة: ${r.isPassing?.let { if (it) "مطابق" else "غير مطابق" } ?: "غير محدد"}
                ${r.additionalContext}
            """.trimIndent()
        } else {
            """
                Analyze the following Aggregate Quality test results (${r.testName}):
                - Result: ${String.format(Locale.US, "%.1f", r.resultValue)}${r.unit}
                - Status: ${r.isPassing?.let { if (it) "PASS" else "FAIL" } ?: "N/A"}
                ${r.additionalContext}
            """.trimIndent()
        }
    }

    private fun generateAdvancedPrompt(r: TestAnalysisRequest.AdvancedGeotechnical, isArabic: Boolean): String {
        val metricsString = r.metrics.entries.joinToString("\n") { "- ${it.key}: ${it.value}" }
        return if (isArabic) {
            """
                حلل البيانات المتقدمة لاختبار (${r.testName}):
                $metricsString
                الهدف المطلوب: ${r.engineeringGoal}
            """.trimIndent()
        } else {
            """
                Analyze the following advanced geotechnical dataset for (${r.testName}):
                $metricsString
                Objective: ${r.engineeringGoal}
            """.trimIndent()
        }
    }

    private fun generateMarshallPrompt(r: TestAnalysisRequest.AsphaltMarshall, isArabic: Boolean): String {
        return if (isArabic) {
            """
                حلل نتائج اختبار مرشال لخلطة (${r.mixType}):
                1. الثبات (Stability): ${String.format(Locale.US, "%.2f", r.stability)} kN
                2. الانسياب (Flow): ${String.format(Locale.US, "%.2f", r.flow)} mm
                3. نسبة الفراغات (VTM): ${String.format(Locale.US, "%.1f", r.vtm)}%
            """.trimIndent()
        } else {
            """
                Analyze the following Marshall Test results for (${r.mixType}):
                1. Stability: ${String.format(Locale.US, "%.2f", r.stability)} kN
                2. Flow: ${String.format(Locale.US, "%.2f", r.flow)} mm
                3. VTM (Air Voids): ${String.format(Locale.US, "%.1f", r.vtm)}%
            """.trimIndent()
        }
    }

    private fun generateGmmPrompt(r: TestAnalysisRequest.AsphaltGmm, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل Gmm: القيمة المحققة ${r.gmm}, المستهدفة ${r.targetGmm}"
        } else {
            "Gmm Analysis: Actual ${r.gmm}, Target ${r.targetGmm}"
        }
    }

    private fun generateExtractionPrompt(r: TestAnalysisRequest.AsphaltExtraction, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل استخلاص الأسفلت: النسبة ${r.bitumenPercent}%, المستهدفة ${r.targetBitumen}%"
        } else {
            "Asphalt Extraction Analysis: Actual ${r.bitumenPercent}%, Target ${r.targetBitumen}%"
        }
    }

    private fun generateCorePrompt(r: TestAnalysisRequest.AsphaltCore, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل كثافة القلوب الأسفلتية (Field Compaction):\n- متوسط الدمك: ${r.avgCompaction}%\n- الانحراف المعياري (Variability): ${r.stdDev}%\n- الطبقة: ${r.layer}\nيرجى تقييم جودة الرص والانتظام الإحصائي."
        } else {
            "Asphalt Core Compaction Analysis:\n- Average Compaction: ${r.avgCompaction}%\n- Standard Deviation (Variability): ${r.stdDev}%\n- Layer: ${r.layer}\nPlease evaluate compaction quality and statistical consistency."
        }
    }

    private fun generateDcpPrompt(r: TestAnalysisRequest.DCP, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل نتائج اختبار DCP:\n- العمق الكلي: ${r.totalDepth} مم\n- عدد الطبقات: ${r.layerCount}\nيرجى تقييم قوة الطبقات وتغيراتها."
        } else {
            "DCP Analysis:\n- Total Depth: ${r.totalDepth} mm\n- Number of Layers: ${r.layerCount}\nPlease evaluate layer strength and stiffness variations."
        }
    }

    private fun generateRelativeDensityPrompt(r: TestAnalysisRequest.RelativeDensity, isArabic: Boolean): String {
        return if (isArabic) {
            """
                تحليل نتائج اختبار الكثافة النسبية (Relative Density Test):
                - الكثافة النسبية (Dr): ${String.format(Locale.US, "%.1f", r.relativeDensity)}%
                - الكثافة الجافة: ${String.format(Locale.US, "%.3f", r.dryDensity)} g/cc
                - محتوى الرطوبة: ${String.format(Locale.US, "%.1f", r.moisture)}%
                يرجى تقديم تقييم لدرجة رص التربة الرملية وتطبيقاتها الهندسية.
            """.trimIndent()
        } else {
            """
                Analyze Relative Density (ASTM D4253/D4254) results:
                - Relative Density (Dr): ${String.format(Locale.US, "%.1f", r.relativeDensity)}%
                - Dry Density: ${String.format(Locale.US, "%.3f", r.dryDensity)} g/cc
                - Moisture Content: ${String.format(Locale.US, "%.1f", r.moisture)}%
                Please evaluate the sand compaction degree and its engineering implications.
            """.trimIndent()
        }
    }

    private fun generateResilientPrompt(r: TestAnalysisRequest.ResilientModulus, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل معامل المرونة (Mr) لطبقة (${r.testType}):\n- مدى الإجهاد: ${r.bulkStressRange}\n- مدى المعامل: ${r.modulusRange}\n- النتيجة النهائية: ${String.format(Locale.US, "%.1f", r.finalResult)} MPa\nيرجى تقييم جودة الطبقة تحت الأحمال التكرارية."
        } else {
            "Resilient Modulus (Mr) Analysis for (${r.testType}):\n- Stress Range: ${r.bulkStressRange}\n- Modulus Range: ${r.modulusRange}\n- Result: ${String.format(Locale.US, "%.1f", r.finalResult)} MPa\nPlease evaluate layer performance under repetitive traffic loads."
        }
    }

    private fun generateSprayRatePrompt(r: TestAnalysisRequest.AsphaltSprayRate, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل معدل رش الأسفلت:\n- المعدل الفعلي: ${r.actualRate} L/m²\n- المستهدف: ${r.targetRate} L/m²\n- الانحراف: ${r.deviation}%\nيرجى تقييم كفاية الرش للربط بين الطبقات."
        } else {
            "Asphalt Spray Rate Analysis:\n- Actual: ${r.actualRate} L/m²\n- Target: ${r.targetRate} L/m²\n- Deviation: ${r.deviation}%\nPlease evaluate coverage and bonding sufficiency."
        }
    }

    private fun generateExtractedSievePrompt(r: TestAnalysisRequest.ExtractedSieve, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل تدرج خلطة أسفلتية مستخلصة:\n- نسبة الإسفلت: ${r.bitumenContent}%\n- ملامح التدرج: ${r.passingSieves.joinToString(", ")}\nيرجى مقارنة النتائج بحدود JMF."
        } else {
            "Extracted Asphalt Gradation Analysis:\n- Bitumen Content: ${r.bitumenContent}%\n- Gradation: ${r.passingSieves.joinToString(", ")}\nPlease evaluate compliance with Job Mix Formula (JMF) limits."
        }
    }

    private fun generateTsrPrompt(r: TestAnalysisRequest.AsphaltTSR, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل مقاومة الشد غير المباشر (TSR):\n- نسبة الـ TSR المحققة: ${r.tsrPercent}%\n- مقاومة العينات الجافة: ${r.dryStrength} kPa\n- مقاومة العينات المغمورة: ${r.wetStrength} kPa\nيرجى تقييم مقاومة الخلطة للضرر الرطوبي (Stripping)."
        } else {
            "TSR (Tensile Strength Ratio) Analysis:\n- Achieved TSR: ${r.tsrPercent}%\n- Dry Strength: ${r.dryStrength} kPa\n- Wet Strength: ${r.wetStrength} kPa\nPlease evaluate the mix's moisture-induced damage resistance (Stripping)."
        }
    }

    private fun generateSgcPrompt(r: TestAnalysisRequest.AsphaltSGC, isArabic: Boolean): String {
        return if (isArabic) {
            "تحليل دمك Superpave (SGC):\n- نسبة الفراغات الهوائية (Va): ${r.airVoids}%\n- عدد الدورات (N-Design): ${r.nDesign}\n- قيمة Gmm: ${r.gmm}\nيرجى تقييم جودة الدمك وقابلية التشغيل."
        } else {
            "Superpave SGC Compaction Analysis:\n- Air Voids (Va): ${r.airVoids}%\n- Compaction Revolutions (N-Design): ${r.nDesign}\n- Gmm Value: ${r.gmm}\nPlease evaluate compaction quality and workability."
        }
    }

    private fun generateMarshallDesignPrompt(r: TestAnalysisRequest.AsphaltMarshallDesign, isArabic: Boolean): String {
        return if (isArabic) {
            """
                تحليل تصميم خلطة أسفلتية (Marshall Mix Design):
                - نسبة الأسفلت المثالية (OAC): ${r.oac}%
                - فئة المرور: ${r.trafficCategory}
                - الثبات عند OAC: ${r.maxStability} kN
                - الانسياب عند OAC: ${r.flowAtOac} mm
                - نسبة الفراغات الهوائية (VTM): ${r.vtmAtOac}%
                - نسبة الفراغات في الركام (VMA): ${r.vmaAtOac}%
                يرجى تقييم مدى ملائمة هذه النسب للمواصفات الهندسية وتقديم توصيات للتصنيع.
            """.trimIndent()
        } else {
            """
                Analyze Asphalt Marshall Mix Design:
                - Optimum Asphalt Content (OAC): ${r.oac}%
                - Traffic Category: ${r.trafficCategory}
                - Stability at OAC: ${r.maxStability} kN
                - Flow at OAC: ${r.flowAtOac} mm
                - Air Voids (VTM) at OAC: ${r.vtmAtOac}%
                - Voids in Mineral Aggregate (VMA) at OAC: ${r.vmaAtOac}%
                Please evaluate specification compliance and provide recommendations for plant production.
            """.trimIndent()
        }
    }

    private fun generateBlendPrompt(r: TestAnalysisRequest.AsphaltAggregateBlend, isArabic: Boolean): String {
        return if (isArabic) {
            """
                تحليل دمج الركام (Aggregate Blend):
                - الكثافة الكلية المجمعة (Gsb): ${String.format(Locale.US, "%.3f", r.combinedGsb)}
                - الامتصاص المجمع: ${String.format(Locale.US, "%.2f", r.combinedAbs)}%
                - عدد الصناديق/المقاسات المدمجة: ${r.binCount}
                - إجمالي النسبة المئوية: ${r.totalPercentage}%
                يرجى تقييم جودة الركام المجمع ومدى تأثيرة على تصميم الخلطة الأسفلتية.
            """.trimIndent()
        } else {
            """
                Analyze Combined Aggregate Blend:
                - Combined Bulk Gravity (Gsb): ${String.format(Locale.US, "%.3f", r.combinedGsb)}
                - Combined Absorption: ${String.format(Locale.US, "%.2f", r.combinedAbs)}%
                - Number of Bins/Sizes: ${r.binCount}
                - Total Blend Percentage: ${r.totalPercentage}%
                Please evaluate the combined aggregate quality and its impact on asphalt mix design volumetrics.
            """.trimIndent()
        }
    }
}
