package com.example.data

import com.example.model.AppSnapshot
import com.example.model.InstagramFollowTask
import com.example.model.LogEntry
import com.example.model.LogLevel
import com.example.model.SimulatorSettings
import com.example.model.SurfCategory
import com.example.model.SurfSite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SeedData {
    const val PR_SOCIAL_URL = "https://pr.social/"
    const val YOUTUBE_URL = "https://www.youtube.com/"
    const val TIKTOK_URL = "https://www.tiktok.com/"
    const val APP_VERSION = "4.6.2 (26)"

    private val handlePrefixes = listOf(
        "pr_demo", "studio_wave", "brand_lab", "media_hub", "social_spark",
        "tech_pulse", "creator_deck", "ocean_visual", "trend_board", "daily_press"
    )

    fun currentTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale.US)
        return formatter.format(Date())
            .replace("AM", "ص")
            .replace("PM", "م")
    }

    fun generateInstagramTasks(count: Int): List<InstagramFollowTask> {
        val safeCount = count.coerceIn(1, 100)
        return List(safeCount) { idx ->
            val prefix = handlePrefixes[idx % handlePrefixes.size]
            val number = (101 + idx * 7)
            InstagramFollowTask(
                id = "ig-task-${idx + 1}",
                index = idx + 1,
                targetHandle = "@${prefix}_$number",
                rewardUsd = 0.01
            )
        }
    }

    fun defaultSurfSites(): List<SurfSite> = listOf(
        SurfSite(
            id = "site-pr-social",
            title = "PR.Social",
            url = PR_SOCIAL_URL,
            category = SurfCategory.PR_SOCIAL,
            description = "المنصة الأساسية لتسجيل الدخول ومتابعة المهام والأرباح مباشرة داخل التطبيق."
        ),
        SurfSite(
            id = "site-instagram",
            title = "Instagram",
            url = "https://www.instagram.com/",
            category = SurfCategory.INSTAGRAM,
            description = "صفحة إنستغرام الرسمية لتصفح الحسابات ومتابعة الملفات الشخصية يدوياً."
        ),
        SurfSite(
            id = "site-pr-news",
            title = "PR Newswire",
            url = "https://www.prnewswire.com/news-releases/",
            category = SurfCategory.NEWS,
            description = "آخر البيانات الصحفية وأخبار العلاقات العامة والتقنية حول العالم."
        ),
        SurfSite(
            id = "site-techcrunch",
            title = "TechCrunch",
            url = "https://techcrunch.com/",
            category = SurfCategory.NEWS,
            description = "تغطية حديثة للشركات الناشئة واتجاهات منصات التواصل الاجتماعي."
        ),
        SurfSite(
            id = "site-surfline",
            title = "Surfline",
            url = "https://www.surfline.com/",
            category = SurfCategory.NEWS,
            description = "بوابة Surfing العالمية لتقارير الأمواج والطقس البحري المباشر."
        )
    )

    fun defaultLogs(): List<LogEntry> {
        val now = currentTimestamp()
        return listOf(
            LogEntry(
                id = "log-1",
                level = LogLevel.INFO,
                title = "جاهز لتشغيل محاكي إنستغرام",
                detail = "الحد: 50 مهمة اشتراك إنستغرام | الفاصل البشري: 4-5 ث | وضع المحاكاة الآمنة.",
                timestamp = now,
                isTaskLog = false
            ),
            LogEntry(
                id = "log-2",
                level = LogLevel.INFO,
                title = "تم تهيئة موقع PR.Social",
                detail = "يمكنك فتح PR.Social من تبويب المهام أو تبويب Surfing مباشرة.",
                timestamp = now,
                isTaskLog = false
            )
        )
    }

    fun initialSnapshot(): AppSnapshot {
        val settings = SimulatorSettings()
        return AppSnapshot(
            settings = settings,
            connectedAccount = "",
            earningsUsd = 0.0,
            lastSyncLabel = currentTimestamp(),
            totalExecuted = 0,
            totalSuccess = 0,
            totalFailed = 0,
            dailySuccess = 0,
            dailyTotal = 0,
            tasks = generateInstagramTasks(settings.maxTasksPerSession),
            logs = defaultLogs(),
            surfSites = defaultSurfSites(),
            bookmarkedSiteIds = setOf("site-pr-social", "site-instagram"),
            surfVideos = defaultSurfVideos(),
            surfWatchedTotal = 0
        )
    }

    fun defaultSurfVideos(): List<com.example.model.SurfVideoTask> = listOf(
        // YouTube simulated videos
        com.example.model.SurfVideoTask("yt-1", 1, com.example.model.SurfVideoPlatform.YOUTUBE, "مراجعة تقنية سريعة لأحدث التطبيقات", "Quick Tech App Review", "Tech Wave", 8),
        com.example.model.SurfVideoTask("yt-2", 2, com.example.model.SurfVideoPlatform.YOUTUBE, "أفضل نصائح صناعة المحتوى اليومي", "Daily Creator Content Tips", "Creator Lab", 10),
        com.example.model.SurfVideoTask("yt-3", 3, com.example.model.SurfVideoPlatform.YOUTUBE, "جولة في أدوات إدارة العلاقات العامة", "PR Workflow Tools Walkthrough", "Media Desk", 9),
        com.example.model.SurfVideoTask("yt-4", 4, com.example.model.SurfVideoPlatform.YOUTUBE, "كيف تبني حضوراً رقمياً متوازناً", "Building a Balanced Digital Presence", "Social Studio", 12),
        com.example.model.SurfVideoTask("yt-5", 5, com.example.model.SurfVideoPlatform.YOUTUBE, "ملخص أخبار التكنولوجيا هذا الأسبوع", "Weekly Tech Headlines Recap", "Pulse Daily", 7),
        // TikTok simulated videos
        com.example.model.SurfVideoTask("tt-1", 1, com.example.model.SurfVideoPlatform.TIKTOK, "مقطع قصير: فكرة تسويقية في 30 ثانية", "Short: 30s Marketing Hook", "@brandspark", 6),
        com.example.model.SurfVideoTask("tt-2", 2, com.example.model.SurfVideoPlatform.TIKTOK, "تحدي الإبداع الرقمي السريع", "Quick Digital Creativity Clip", "@studiowave", 5),
        com.example.model.SurfVideoTask("tt-3", 3, com.example.model.SurfVideoPlatform.TIKTOK, "حيلة بسيطة لتحسين جودة التصوير", "Simple Framing Tip for Reels", "@visualkit", 7),
        com.example.model.SurfVideoTask("tt-4", 4, com.example.model.SurfVideoPlatform.TIKTOK, "لقطة اليوم من عالم السوشيال ميديا", "Daily Social Media Spotlight", "@trendboard", 6),
        com.example.model.SurfVideoTask("tt-5", 5, com.example.model.SurfVideoPlatform.TIKTOK, "نصيحة سريعة لزيادة التفاعل الطبيعي", "Organic Engagement Micro Tip", "@mediapulse", 8)
    )
}
