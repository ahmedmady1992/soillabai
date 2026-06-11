package com.example.soillab.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.res.stringResource
import com.example.soillab.R
import com.example.soillab.BuildConfig
import com.example.soillab.data.ChatDao
import com.example.soillab.data.ChatMessageEntity
import com.example.soillab.data.remote.GroqApiService
import com.example.soillab.data.remote.GroqMessage
import com.example.soillab.data.remote.GroqRequest
import com.example.soillab.repository.UniversalReportRepository
import com.example.soillab.ui.auth.UserManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import com.example.soillab.data.repository.LanguageRepository
import com.example.soillab.util.Language
import java.text.DecimalFormat
import javax.inject.Inject

data class ChatMessage(val text: String, val isUser: Boolean)

@HiltViewModel
class SpecAdvisorViewModel @Inject constructor(
    private val apiService: GroqApiService,
    private val chatDao: ChatDao,
    private val userManager: UserManager,
    private val universalReportRepository: UniversalReportRepository,
    private val languageRepository: LanguageRepository
) : ViewModel() {

    private val groqApiKey = BuildConfig.GROQ_API_KEY
    
    // Dynamically source the current language code
    private var currentLangCode = "en"

    init {
        viewModelScope.launch {
            languageRepository.languageFlow.collect { lang ->
                currentLangCode = lang.code
            }
        }
    }
    
    private val userId: String
        get() = userManager.userId ?: "anonymous"

    private val systemPrompt: String
        get() {
            val isArabic = currentLangCode == "ar"
            return if (isArabic) {
                """
                    [توجيه هندسي صارم: يجب أن تكون الإجابة باللغة العربية الفصحى الهندسية فقط]
                    
                    أنت الآن كبير الخبراء الجيوتقنيين ومهندس مواد محترف. 
                    
                    قواعد العمل:
                    1. اللغة: أجب دائماً باللغة العربية الفصحى. استخدم المصطلحات الهندسية الدقيقة.
                    2. المحتوى: ابدأ بالتحليل الفني مباشرة. لا ترحب ولا تقدم نفسك.
                    3. التنسيق: استخدم جداول Markdown والقوائم النقطية للتوصيات.
                    4. التخصص: أجب فقط على أسئلة هندسة التربة والطرق والأسفلت.
                    5. الدقة: حلل الأرقام بدقة مخبرية ونبه لأي نتائج غير منطقية.
                """.trimIndent()
            } else {
                """
                    [CRITICAL DIRECTIVE: ZERO TOLERANCE FOR NON-TARGET LANGUAGES]
                    
                    You are a Senior Geotechnical Laboratory Expert. 
                    Your ONLY permitted language is ENGLISH for this session.
                    
                    STRICT OPERATING RULES:
                    1. MANDATORY LANGUAGE MATCH: Respond ONLY in professional English.
                    2. TECHNICAL FOCUS: Start immediately with technical data. No greetings.
                    3. CLASSIFICATION: Use AASHTO (M 145) as primary. Only mention ASTM if full LL/PI data is present.
                    4. SCOPE: Soil and Pavement engineering ONLY.
                    5. FORMAT: Use professional Markdown tables and clear lists.
                """.trimIndent()
            }
        }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val chatHistory = mutableListOf(
        GroqMessage("system", systemPrompt)
    )

    init {
        loadChatHistory()
    }

    private fun loadChatHistory() {
        viewModelScope.launch {
            val history = chatDao.getChatHistory(userId).first()
            if (history.isEmpty()) {
                // We'll let the UI handle the localized initial message if history is empty
                // or we could use context.getString() here if we had context.
                // For now, let's keep it simple and handle it in the Screen.
            } else {
                _messages.value = history.map { ChatMessage(it.text, it.isUser) }
                history.forEach { 
                    chatHistory.add(GroqMessage(if (it.isUser) "user" else "assistant", it.text))
                }
            }
        }
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return
        
        // Detect if user is typing in Arabic even if UI is English
        val hasArabic = userText.any { it in '\u0600'..'\u06FF' }
        val effectiveLang = if (hasArabic) "ar" else currentLangCode

        val languageDirective = if (effectiveLang == "ar") {
            "\n\n[MANDATORY: Respond in Arabic Only]"
        } else {
            "\n\n[MANDATORY: Respond in English Only]"
        }
        
        val userMsg = ChatMessage(userText, true)
        _messages.value = _messages.value + userMsg
        chatHistory.add(GroqMessage("user", userText + languageDirective))
        _isLoading.value = true

        viewModelScope.launch {
            chatDao.insertMessage(ChatMessageEntity(userId = userId, text = userText, isUser = true))
            
            // --- الذكاء الاصطناعي يبحث عن البيانات إذا طُلِب منه ذلك ---
            // مثال: "حلل نتائج BH-01"
            if (userText.contains("BH-", ignoreCase = true) || userText.contains("جسة", ignoreCase = true)) {
                val boreholeId = extractBoreholeId(userText)
                if (boreholeId != null) {
                    val data = universalReportRepository.getFullReportMarkdown(boreholeId, userId)
                    if (data != null) {
                        chatHistory.add(GroqMessage("system", "سياق إضافي من قاعدة البيانات للتقرير المطلوب:\n$data"))
                    }
                }
            }
            
            executeGroqRequest()
        }
    }

    private fun extractBoreholeId(text: String): String? {
        // منطق بسيط لاستخراج الـ ID (يمكن تحسينه بريجكس)
        val words = text.split(" ", "-", "_")
        return words.find { it.startsWith("BH", ignoreCase = true) || it.all { c -> c.isDigit() } }
    }

    fun analyzeSieveResults(
        classification: String,
        gravel: Double,
        sand: Double,
        fines: Double,
        cu: Double?,
        cc: Double?,
        sieveData: List<com.example.soillab.sieveanalysis.SieveUiModel> = emptyList()
    ) {
        val isArabic = currentLangCode == "ar"
        
        val rGravel = String.format(Locale.US, "%.1f", gravel)
        val rSand = String.format(Locale.US, "%.1f", sand)
        val rFines = String.format(Locale.US, "%.1f", fines)

        val sieveDetails = if (sieveData.isNotEmpty()) {
            val header = if (isArabic) "\nتفاصيل المناخل (Gradation):\n" else "\nGradation Details:\n"
            val unit = if (isArabic) "مار" else "passing"
            header + sieveData.joinToString("\n") { 
                "- ${it.name} (${it.sizeMm}mm): ${String.format(Locale.US, "%.1f", it.percentPassing)}% $unit"
            }
        } else ""

        val analysisPrompt = if (isArabic) {
            """
                حلل البيانات المخبرية التالية وقدم تقييماً جيوتقنياً دقيقاً:
                
                1. التصنيف المستنتج (AASHTO): $classification
                2. المكونات الأساسية: حصى ($rGravel%)، رمل ($rSand%)، نواعم ($rFines%)
                3. المعاملات الهندسية: Cu = ${cu?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}, Cc = ${cc?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}
                $sieveDetails

                المطلوب:
                - التحقق من دقة التصنيف بناءً على التدرج.
                - توضيح إذا كانت التربة (Well Graded) أو (Poorly Graded).
                - تقديم توصية هندسية لاستخدام هذه التربة في أعمال الطرق.
            """.trimIndent()
        } else {
            """
                Analyze the following laboratory data and provide a precise geotechnical assessment:
                
                1. Derived Classification (AASHTO): $classification
                2. Core Components: Gravel ($rGravel%), Sand ($rSand%), Fines ($rFines%)
                3. Engineering Parameters: Cu = ${cu?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}, Cc = ${cc?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}
                $sieveDetails

                Requirements:
                - Verify classification accuracy based on gradation.
                - State if the soil is Well Graded or Poorly Graded.
                - Provide engineering recommendations for road construction use (Subgrade, Subbase, etc).
            """.trimIndent()
        }

        sendMessage(analysisPrompt)
    }

    fun analyzeAtterbergResults(
        liquidLimit: Float?,
        plasticLimit: Float?,
        plasticityIndex: Float?,
        classification: String = "N/A"
    ) {
        val isArabic = currentLangCode == "ar"
        val analysisPrompt = if (isArabic) {
            """
                حلل نتائج حدود أتربرج (Atterberg Limits) التالية:
                - حد السيولة (LL): ${liquidLimit ?: "N/A"}%
                - حد اللدونة (PL): ${plasticLimit ?: "N/A"}%
                - دليل اللدونة (PI): ${plasticityIndex ?: "N/A"}%
                - التصنيف المقترح: $classification

                المطلوب:
                1. تقييم مدى انتفاخ التربة بناءً على PI.
                2. هل التربة مناسبة للردم الإنشائي؟
                3. احتياطات التأسيس المقترحة لهذه اللدونة.
            """.trimIndent()
        } else {
            """
                Analyze the following Atterberg Limits results:
                - Liquid Limit (LL): ${liquidLimit ?: "N/A"}%
                - Plastic Limit (PL): ${plasticLimit ?: "N/A"}%
                - Plasticity Index (PI): ${plasticityIndex ?: "N/A"}%
                - Suggested Classification: $classification

                Requirements:
                1. Evaluate soil expansiveness based on PI.
                2. Is the soil suitable for structural fill?
                3. Suggested foundation precautions for this plasticity level.
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeProctorResults(
        mdd: Float,
        omc: Float,
        type: String
    ) {
        val isArabic = currentLangCode == "ar"
        val analysisPrompt = if (isArabic) {
            """
                حلل نتائج اختبار بروكتور ($type):
                - أقصى كثافة جافة (MDD): ${String.format(java.util.Locale.US, "%.3f", mdd)} g/cm³
                - محتوى الرطوبة الأمثل (OMC): ${String.format(java.util.Locale.US, "%.1f", omc)}%

                المطلوب:
                1. تقييم جودة الكثافة القصوى لهذا النوع من التربة.
                2. نصيحة للموقع حول نطاق الرطوبة المسموح به أثناء الدمك.
                3. المعدات المقترحة للوصول لهذه الكثافة.
            """.trimIndent()
        } else {
            """
                Analyze the following Proctor Test results ($type):
                - Maximum Dry Density (MDD): ${String.format(java.util.Locale.US, "%.3f", mdd)} g/cm³
                - Optimum Moisture Content (OMC): ${String.format(java.util.Locale.US, "%.1f", omc)}%

                Requirements:
                1. Evaluate the quality of the maximum density for this soil type.
                2. Provide field advice on the allowable moisture window during compaction.
                3. Suggested compaction equipment to achieve this density.
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeCbrResults(
        cbrValue: Double,
        swell: Double?,
        moisture: String,
        density: String,
        isDesign: Boolean = false
    ) {
        val isArabic = currentLangCode == "ar"
        val type = if (isDesign) (if (isArabic) "تصميمي (متعدد النقاط)" else "Design CBR") else (if (isArabic) "نقطة واحدة" else "Single Point")
        
        val analysisPrompt = if (isArabic) {
            """
                حلل نتائج اختبار (CBR) التالي:
                - نوع الاختبار: $type
                - قيمة الـ CBR: ${String.format(java.util.Locale.US, "%.1f", cbrValue)}%
                - نسبة الانتفاخ (Swell): ${swell?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "N/A"}%
                - محتوى الرطوبة: $moisture%
                - الكثافة الجافة: $density g/cm³

                المطلوب:
                1. تقييم جودة التربة كطبقة تأسيس أو أساس بناءً على قيمة CBR.
                2. هل نسبة الانتفاخ مقبولة أم تشير لتربة خطرة؟
                3. نصيحة حول استخدام هذه التربة تحت الأحمال المرورية.
            """.trimIndent()
        } else {
            """
                Analyze the following CBR test results:
                - Test Type: $type
                - CBR Value: ${String.format(java.util.Locale.US, "%.1f", cbrValue)}%
                - Swell Percentage: ${swell?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "N/A"}%
                - Moisture Content: $moisture%
                - Dry Density: $density g/cm³

                Requirements:
                1. Evaluate soil quality as subgrade or subbase based on CBR value.
                2. Is the swell percentage acceptable or indicative of expansive soil?
                3. Advice on using this soil under traffic loading.
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeFieldDensityResults(
        dryDensity: Double,
        moisture: Double,
        compactionPercent: Double?,
        requiredCompaction: Double = 95.0
    ) {
        val isArabic = currentLangCode == "ar"
        val analysisPrompt = if (isArabic) {
            """
                حلل نتائج اختبار الكثافة الحقلية (Sand Cone):
                - الكثافة الجافة الحقلية: ${String.format(java.util.Locale.US, "%.3f", dryDensity)} g/cm³
                - محتوى الرطوبة الحقلي: ${String.format(java.util.Locale.US, "%.1f", moisture)}%
                - نسبة الدمك المحققة: ${compactionPercent?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "N/A"}%
                - نسبة الدمك المطلوبة: $requiredCompaction%

                المطلوب:
                1. هل الاختبار ناجح (Pass) أم راسب (Fail)؟
                2. نصيحة للمقاول في حال فشل الدمك.
                3. أثر الرطوبة الحقلية على استقرار الطبقة.
            """.trimIndent()
        } else {
            """
                Analyze the following Field Density (Sand Cone) results:
                - Field Dry Density: ${String.format(java.util.Locale.US, "%.3f", dryDensity)} g/cm³
                - Field Moisture Content: ${String.format(java.util.Locale.US, "%.1f", moisture)}%
                - Achieved Compaction: ${compactionPercent?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "N/A"}%
                - Required Compaction: $requiredCompaction%

                Requirements:
                1. Is the test Pass or Fail?
                2. Technical advice for the contractor in case of failure.
                3. Impact of field moisture on layer stability.
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeShearStrengthResults(
        testType: String,
        cohesion: Double?,
        frictionAngle: Double?,
        peakStress: Double? = null
    ) {
        val isArabic = currentLangCode == "ar"
        val analysisPrompt = if (isArabic) {
            """
                حلل نتائج اختبار مقاومة القص ($testType):
                - التماسك (c): ${cohesion?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "N/A"} kPa
                - زاوية الاحتكاك الداخلي (φ): ${frictionAngle?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "N/A"}°
                ${peakStress?.let { "- أقصى إجهاد (Peak Stress): ${String.format(java.util.Locale.US, "%.1f", it)} kPa" } ?: ""}

                المطلوب:
                1. تصنيف قوة التربة (قوية، متوسطة، ضعيفة).
                2. هل هذه التربة مناسبة للتأسيس المباشر؟
                3. توقع سلوك التربة تحت أحمال القص.
            """.trimIndent()
        } else {
            """
                Analyze the following Shear Strength results ($testType):
                - Cohesion (c): ${cohesion?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "N/A"} kPa
                - Friction Angle (φ): ${frictionAngle?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "N/A"}°
                ${peakStress?.let { "- Peak Stress: ${String.format(java.util.Locale.US, "%.1f", it)} kPa" } ?: ""}

                Requirements:
                1. Classify soil strength (Strong, Medium, Weak).
                2. Is this soil suitable for shallow foundations?
                3. Predicted behavior under shear loading.
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeSpecificGravityResults(
        meanGs: Double,
        stdDev: Double,
        trials: List<com.example.soillab.specificgravity.GsFineSoilData>
    ) {
        val isArabic = currentLangCode == "ar"
        
        val trialsTable = trials.joinToString("\n") { 
            "| ${it.massPycnometerWater} | ${it.massPycnometerSoilWater} | ${it.massPycnometerSoil} | ${String.format(java.util.Locale.US, "%.1f", it.temperature)} |"
        }

        val analysisPrompt = if (isArabic) {
            """
                حلل نتائج اختبار الوزن النوعي (ASTM D854) التالية:
                
                - متوسط الوزن النوعي (Gs): $meanGs
                - الانحراف المعياري بين المحاولات: $stdDev
                
                بيانات المحاولات:
                | W4 | W3 | W2 | T |
                |---|---|---|---|
                $trialsTable

                المطلوب تقديم تقرير فني يشمل:
                1. هل قيمة Gs طبيعية للتربة المعدنية؟ هل تشير لوجود مواد عضوية أو معادن ثقيلة؟
                2. تقييم دقة الاختبار بناءً على الانحراف المعياري.
                3. أهمية هذه القيمة في حسابات علاقات الوزن والحجم (Phase Relationships).
            """.trimIndent()
        } else {
            """
                Analyze the following Specific Gravity (ASTM D854) results:
                
                - Mean Specific Gravity (Gs): $meanGs
                - Standard Deviation: $stdDev
                
                Trial Data:
                | W4 | W3 | W2 | T |
                |---|---|---|---|
                $trialsTable

                Please provide a professional technical report including:
                1. Geotechnical interpretation: Is the Gs range typical? Does it indicate organics or heavy minerals?
                2. Data Quality: Evaluate test precision based on the standard deviation.
                3. Engineering Significance: How does this value impact phase relationship calculations?
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeHydrometerResults(
        soilWeight: Double,
        gs: Double,
        testTemp: Double,
        resultPoints: List<com.example.soillab.data.HydrometerResultPoint>
    ) {
        val isArabic = currentLangCode == "ar"
        
        val pointsTable = resultPoints.joinToString("\n") { 
            "| ${it.reading.elapsedTime} | ${String.format(java.util.Locale.US, "%.4f", it.particleDiameter)} | ${String.format(java.util.Locale.US, "%.1f", it.percentFiner)} |"
        }

        val analysisPrompt = if (isArabic) {
            """
                أنت الآن خبير جيوتقني متخصص. حلل بيانات اختبار الهيدروميتر (ASTM D7928) التالية:
                
                - وزن العينة الجاف: $soilWeight جم
                - الوزن النوعي (Gs): $gs
                - درجة حرارة الاختبار: $testTemp °C
                
                بيانات الترسيب (Sedimentation Data):
                | الزمن (دقيقة) | القطر (مم) | نسبة المار (%) |
                |---|---|---|
                $pointsTable

                المطلوب تقديم تقرير فني يشمل:
                1. توزيع أحجام الحبيبات الناعمة: تحديد نسبة "الطمي" (Silt) مقابل "الطين" (Clay).
                2. تقييم نشاط التربة (Soil Activity) وتوقعات الانتفاخ بناءً على نسبة الطين.
                3. تحليل سرعة الترسيب وهل هناك حاجة لمواد مشتتة إضافية؟
                4. التوصية الهندسية لاستخدام هذه التربة في لب السدود (Dam Core) أو كطبقات كتيمة.
            """.trimIndent()
        } else {
            """
                You are acting as a Senior Geotechnical Expert. Analyze the following Hydrometer Analysis (ASTM D7928) dataset:
                
                - Dry Soil Weight: $soilWeight g
                - Specific Gravity (Gs): $gs
                - Test Temperature: $testTemp °C
                
                Sedimentation Sequence:
                | Time (min) | Diameter (mm) | Percent Finer (%) |
                |---|---|---|
                $pointsTable

                Please provide a professional technical report including:
                1. Grain Size Distribution: Determination of Silt vs. Clay fractions.
                2. Soil Activity Evaluation and swell potential predictions based on the clay content.
                3. Sedimentation Analysis: Evaluate the curve smoothness and consistency.
                4. Engineering Recommendations: Suitability for dam cores, liners, or impervious layers.
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeConsolidationResults(
        cc: Double,
        pc: Double,
        initialVoidRatio: Double,
        cr: Double? = null
    ) {
        val analysisPrompt = """
            حلل نتائج اختبار التضاغط (Consolidation Test):
            - معامل الانضغاط (Cc): ${String.format(Locale.US, "%.3f", cc)}
            - ضغط ما قبل التصلب (Pc): ${String.format(Locale.US, "%.1f", pc)} kPa
            - نسبة الفراغات الابتدائية (e₀): ${String.format(Locale.US, "%.3f", initialVoidRatio)}
            ${cr?.let { "- معامل إعادة الانضغاط (Cr): ${String.format(Locale.US, "%.3f", it)}" } ?: ""}

            المطلوب:
            1. هل التربة (Normally Consolidated) أم (Over-Consolidated) بناءً على Pc وأحمال التأسيس المتوقعة؟
            2. تقييم مدى انضغاطية التربة (High, Medium, Low Compressibility).
            3. نصيحة للمصمم الإنشائي حول الهبوط المتوقع (Settlement).
        """.trimIndent()
        sendMessage(analysisPrompt)
    }

    fun analyzePermeabilityResults(
        k: Double,
        testType: String,
        data: com.example.soillab.permeability.PermeabilityData
    ) {
        val isArabic = currentLangCode == "ar"
        val df = java.text.DecimalFormat("0.00E0")
        
        val measurements = if (testType.contains("CONSTANT", ignoreCase = true)) {
            "Q: ${data.constHeadQuantity}, L: ${data.constHeadSampleLength}, A: ${data.constHeadSampleArea}, h: ${data.constHeadHeadDiff}, t: ${data.constHeadTime}"
        } else {
            "a: ${data.fallHeadStandpipeArea}, L: ${data.fallHeadSampleLength}, A: ${data.fallHeadSampleArea}, h1: ${data.fallHeadInitialHead}, h2: ${data.fallHeadFinalHead}, t: ${data.fallHeadTime}"
        }

        val analysisPrompt = if (isArabic) {
            """
                أنت خبير جيوتقني. حلل نتائج اختبار النفاذية (Permeability Test) التالية:
                - نوع الاختبار: $testType
                - معامل النفاذية المحقق (k): ${df.format(k)} cm/s
                - القياسات الخام: $measurements

                المطلوب تقديم تقرير فني يشمل:
                1. تصنيف نفاذية التربة (عالية، متوسطة، ضعيفة، منخفضة جداً).
                2. ما هو نوع التربة المتوقع بناءً على قيمة k؟
                3. هل تصلح هذه التربة لاستخدامها في ردم السدود أو كطبقة تصريف؟
                4. أثر هذه النفاذية على سرعة تسرب المياه (Seepage Velocity).
            """.trimIndent()
        } else {
            """
                Analyze the following Permeability Test results:
                - Test Method: $testType
                - Permeability Coefficient (k): ${df.format(k)} cm/s
                - Raw Measurements: $measurements

                Requirements:
                1. Classify the permeability level (High, Medium, Low, Very Low).
                2. Predicted soil type based on the k-value.
                3. Suitability for dam cores (impervious) vs. drainage layers (pervious).
                4. Engineering implications for seepage and foundation stability.
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeAggregateQualityResults(
        testName: String,
        resultValue: Double,
        unit: String = "%",
        isPassing: Boolean?,
        additionalContext: String = ""
    ) {
        val analysisPrompt = """
            حلل نتائج اختبار جودة الركام ($testName):
            - القيمة المحققة: ${String.format(Locale.US, "%.1f", resultValue)}$unit
            - حالة المطابقة للمواصفات: ${isPassing?.let { if (it) "مطابق (Pass)" else "غير مطابق (Fail)" } ?: "غير محدد"}
            $additionalContext

            المطلوب:
            1. هل جودة الركام تسمح باستخدامه في الخلطات الخرسانية أو الإسفلتية؟
            2. ما هي مخاطر استخدام ركام بهذه الجودة؟
            3. نصيحة فنية لتحسين الجودة أو تغيير مصدر الركام إذا لزم الأمر.
        """.trimIndent()
        sendMessage(analysisPrompt)
    }

    fun analyzeAdvancedGeotechnicalTest(
        testName: String,
        metrics: Map<String, Any>,
        engineeringGoal: String = "تقييم الصلاحية الهندسية"
    ) {
        val metricsString = metrics.entries.joinToString("\n") { 
            "- ${it.key}: ${it.value}"
        }

        val analysisPrompt = """
            حلل البيانات المتقدمة لاختبار ($testName):
            $metricsString

            الهدف المطلوب: $engineeringGoal.
            
            يرجى تقديم تحليل احترافي يشمل:
            1. تفسير المعاملات المذكورة.
            2. مقارنتها بالحدود العالمية المتعارف عليها (ASTM/AASHTO).
            3. التوصية الهندسية النهائية.
        """.trimIndent()
        sendMessage(analysisPrompt)
    }

    fun analyzeAsphaltMarshall(
        stability: Double,
        flow: Double,
        vtm: Double,
        mixType: String = "Marshall Mix"
    ) {
        val isArabic = currentLangCode == "ar"
        val analysisPrompt = if (isArabic) {
            """
                حلل نتائج اختبار مرشال (Marshall Test) لخلطة ($mixType):
                1. الثبات (Stability): ${String.format(java.util.Locale.US, "%.2f", stability)} kN
                2. الانسياب (Flow): ${String.format(java.util.Locale.US, "%.2f", flow)} mm
                3. نسبة الفراغات (VTM): ${String.format(java.util.Locale.US, "%.1f", vtm)}%

                المطلوب:
                - تقييم قوة الخلطة ومقاومتها للتشوه (Rutting).
                - تحليل الانسياب (مرونة الخلطة).
                - أثر الفراغات على ديمومة الطريق.
                - نصيحة لتعديل نسبة الأسفلت إذا لزم الأمر.
            """.trimIndent()
        } else {
            """
                Analyze the following Marshall Test results for ($mixType):
                1. Stability: ${String.format(java.util.Locale.US, "%.2f", stability)} kN
                2. Flow: ${String.format(java.util.Locale.US, "%.2f", flow)} mm
                3. VTM (Air Voids): ${String.format(java.util.Locale.US, "%.1f", vtm)}%

                Requirements:
                - Evaluate mix strength and rutting resistance.
                - Analyze flow (mix flexibility).
                - Impact of air voids on pavement durability.
                - Advice on asphalt content adjustment if necessary.
            """.trimIndent()
        }
        sendMessage(analysisPrompt)
    }

    fun analyzeAsphaltGmm(gmm: Double, targetGmm: Double) {
        val analysisPrompt = """
            أنت خبير أسفلت. حلل نتيجة اختبار الوزن النوعي الأقصى النظري (Gmm - Rice Method):
            - القيمة المحققة: ${String.format(Locale.US, "%.3f", gmm)}
            - القيمة المستهدفة (JMF Target): ${String.format(Locale.US, "%.3f", targetGmm)}

            المطلوب:
            1. تقييم دقة الاختبار ومدى مطابقتها للتصميم.
            2. توضيح تأثير الانحراف (Variance) على حسابات الفراغات الهوائية في الموقع.
            3. تقديم نصيحة في حال وجود تباين كبير (أكبر من 0.020).
        """.trimIndent()
        sendMessage(analysisPrompt)
    }

    fun analyzeAsphaltExtraction(bitumenPercent: Double, targetBitumen: Double) {
        val analysisPrompt = """
            حلل نتائج اختبار استخلاص الأسفلت (Bitumen Extraction):
            - نسبة الأسفلت الفعلية: ${String.format(Locale.US, "%.2f", bitumenPercent)}%
            - النسبة التصميمية (Target AC): ${String.format(Locale.US, "%.2f", targetBitumen)}%

            المطلوب:
            1. هل نسبة الأسفلت ضمن حدود السماحية المسموحة (عادة ±0.3%)؟
            2. ما هي المخاطر الهندسية للنسبة الحالية (نزف، تطاير، تشققات)؟
            3. نصيحة فنية لتعديل إنتاج الخلاط.
        """.trimIndent()
        sendMessage(analysisPrompt)
    }

    fun analyzeAsphaltCore(avgCompaction: Double, layer: String) {
        val analysisPrompt = """
            حلل نتائج دمك القلوب الأسفلتية (Core Density & Compaction):
            - نسبة الدمك المتوسطة: ${String.format(Locale.US, "%.1f", avgCompaction)}%
            - الطبقة: $layer

            المطلوب:
            1. تقييم جودة الدمك مقارنة بالحد الأدنى للمواصفات (غالباً 97%).
            2. تقديم توصية هندسية للموقع (زيادة الحدو، مراقبة الحرارة، إلخ).
            3. توضيح تأثير نقص الدمك على العمر الافتراضي للطريق.
        """.trimIndent()
        sendMessage(analysisPrompt)
    }

    private fun executeGroqRequest() {
        viewModelScope.launch {
            try {
                // Ensure system prompt is always at the start of chat history for context
                val finalHistory = chatHistory.toMutableList()
                if (finalHistory.none { it.role == "system" }) {
                    finalHistory.add(0, GroqMessage("system", systemPrompt))
                } else {
                    // Update existing system prompt language
                    val sysIdx = finalHistory.indexOfFirst { it.role == "system" }
                    if (sysIdx != -1) {
                        finalHistory[sysIdx] = GroqMessage("system", systemPrompt)
                    }
                }

                val request = GroqRequest(
                    model = "llama-3.3-70b-versatile",
                    messages = finalHistory
                )
                val response = apiService.getCompletion(
                    authHeader = "Bearer $groqApiKey",
                    request = request
                )
                val aiText = response.choices.firstOrNull()?.message?.content
                
                if (aiText != null) {
                    _messages.value = _messages.value + ChatMessage(aiText, false)
                    chatHistory.add(GroqMessage("assistant", aiText))
                    chatDao.insertMessage(ChatMessageEntity(userId = userId, text = aiText, isUser = false))
                } else {
                    // Handled as generic error if needed, but let's assume valid AI response or exception
                }

            } catch (e: Exception) {
                // UI will handle error display via state if needed, 
                // but here we push a technical message to the chat.
                // Note: we can't easily localize here without context.
                _messages.value = _messages.value + ChatMessage("Error: ${e.localizedMessage}", false)
            } finally {
                _isLoading.value = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecAdvisorScreen(
    viewModel: SpecAdvisorViewModel = androidx.hilt.navigation.compose.hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Auto-scroll logic
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(stringResource(R.string.ai_assistant_title), fontWeight = FontWeight.Black)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding() // This pushes the content up when keyboard is visible
                .background(MaterialTheme.colorScheme.surface)
        ) {
            val displayMessages = if (messages.isEmpty() && !isLoading) {
                listOf(ChatMessage(stringResource(R.string.ai_initial_message), false))
            } else messages

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                reverseLayout = false,
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayMessages) { message ->
                    ChatBubble(message)
                }
                if (isLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }
                }
            }

            // Input Area
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(stringResource(R.string.ai_placeholder)) },
                        maxLines = 3,
                        shape = RoundedCornerShape(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    FloatingActionButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                viewModel.sendMessage(inputText)
                                inputText = ""
                            }
                        },
                        modifier = Modifier.size(48.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val containerColor = if (message.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val textColor = if (message.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    val shape = if (message.isUser) {
        RoundedCornerShape(16.dp, 16.dp, 0.dp, 16.dp)
    } else {
        RoundedCornerShape(16.dp, 16.dp, 16.dp, 0.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = containerColor,
            shape = shape,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            if (message.isUser) {
                Text(
                    text = message.text,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor
                )
            } else {
                Box(modifier = Modifier.padding(12.dp)) {
                    MarkdownText(
                        markdown = message.text,
                        style = MaterialTheme.typography.bodyMedium.copy(color = textColor)
                    )
                }
            }
        }
        Text(
            text = if (message.isUser) stringResource(R.string.ai_you) else stringResource(R.string.ai_bot_name),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
            color = MaterialTheme.colorScheme.outline
        )
    }
}
