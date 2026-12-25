package com.aliasan.phonepower

import android.os.Build
import java.util.Locale

data class GameRequirement(
    val name: String,
    val minimumAndroid: Int? = null,
    val minimumRamGb: Double? = null,
    val minimumStorageGb: Double? = null,
    val minimumCpuCores: Int? = null,
    val minimumCpuClockGhz: Double? = null,
    val requires64BitArm: Boolean = false,
    val minimumSocNote: String? = null,
    val blockedGpuNames: List<String> = emptyList(),
    val excludesPowerVr: Boolean = false,
    val sourceName: String,
    val sourceUrl: String,
    val verifiedOn: String
)

data class GameCompatibilityResult(
    val status: String,
    val reasons: List<String>,
    val unknowns: List<String>,
    val passedChecks: List<String>,
    val sourceName: String,
    val sourceUrl: String,
    val verifiedOn: String
)

object GameCompatibilityEngine {
    val verifiedGames = listOf(
        GameRequirement(
            name = "Free Fire",
            minimumAndroid = 19,
            minimumRamGb = 1.0,
            minimumStorageGb = 1.5,
            minimumCpuCores = 2,
            minimumCpuClockGhz = 1.2,
            sourceName = "Garena Support",
            sourceUrl = "https://support-freefiresg.garena.com/bd/articles/bd_what_are_the_minimum_requirements_to_play_free_fire",
            verifiedOn = "2026-10"
        ),
        GameRequirement(
            name = "eFootball",
            minimumAndroid = 24,
            minimumRamGb = 2.0,
            minimumCpuCores = 4,
            minimumCpuClockGhz = 1.5,
            requires64BitArm = true,
            sourceName = "Konami Official",
            sourceUrl = "https://www.konami.com/efootball/en-us/",
            verifiedOn = "2026-12"
        ),
        GameRequirement(
            name = "Genshin Impact",
            minimumAndroid = 29,
            minimumRamGb = 4.0,
            minimumStorageGb = 40.0,
            requires64BitArm = true,
            minimumSocNote = "حداقل رسمی: Snapdragon 660 یا Helio G88 و بالاتر؛ مقایسه دقیق مدل چیپست هنوز انجام نشده است.",
            excludesPowerVr = true,
            sourceName = "HoYoverse Support",
            sourceUrl = "https://support.hoyoverse.com/hc/en-us/articles/52089402685593-What-are-the-system-requirements-to-play-Genshin-Impact",
            verifiedOn = "2026-11"
        ),
        GameRequirement(
            name = "EA SPORTS FC Mobile",
            minimumAndroid = 7,
            minimumRamGb = 1.7,
            minimumCpuCores = 4,
            minimumCpuClockGhz = 1.5,
            blockedGpuNames = listOf(
                "mali-400 mp", "mali-t720", "mali-t820", "mali-t628", "mali-g52 mc1",
                "adreno 304", "adreno 305", "adreno 306", "adreno 308",
                "adreno 320", "adreno 330", "adreno 405", "adreno 418", "adreno 420",
                "ge8100", "ge8300", "g6110", "g6430"
            ),
            sourceName = "EA Help",
            sourceUrl = "https://help.ea.com/en/articles/ea-sports-fc/fc-mobile/system-requirements/",
            verifiedOn = "2026-08"
        )
    )

    fun assess(
        requirement: GameRequirement,
        hardware: HardwareSnapshot,
        freeStorageGb: Double?,
        cpuCores: Int,
        supportedAbis: List<String>
    ): GameCompatibilityResult {
        val failures = mutableListOf<String>()
        val unknowns = mutableListOf<String>()
        val passed = mutableListOf<String>()

        requirement.minimumAndroid?.let { min ->
            if (Build.VERSION.SDK_INT < min) failures += "اندروید گوشی پایین‌تر از حداقل نسخه $min است"
            else passed += "نسخه اندروید"
        }

        requirement.minimumRamGb?.let { min ->
            val actual = hardware.totalRamGb
            if (actual == null) unknowns += "مقدار RAM کل قابل خواندن نیست"
            else if (actual < min) failures += "RAM کل کمتر از حداقل ${min}GB است"
            else passed += "RAM کل"
        }

        requirement.minimumStorageGb?.let { min ->
            if (freeStorageGb == null) unknowns += "فضای ذخیره‌سازی آزاد قابل خواندن نیست"
            else if (freeStorageGb < min) failures += "فضای آزاد کمتر از حداقل ${min}GB است"
            else passed += "فضای ذخیره‌سازی"
        }

        requirement.minimumCpuCores?.let { min ->
            if (cpuCores < min) failures += "تعداد هسته‌های قابل استفاده کمتر از $min است"
            else passed += "تعداد هسته‌های CPU"
        }

        if (requirement.minimumCpuClockGhz != null) {
            unknowns += "فرکانس واقعی CPU در این نسخه اندازه‌گیری نمی‌شود"
        }

        if (requirement.requires64BitArm) {
            val arm64 = supportedAbis.any { it.equals("arm64-v8a", true) }
            if (!arm64) failures += "معماری ARM 64-bit موردنیاز شناسایی نشد"
            else passed += "معماری ARM 64-bit"
        }

        val gpu = hardware.gpuRenderer.lowercase(Locale.ROOT)
        if (requirement.excludesPowerVr) {
            if (gpu.isBlank()) unknowns += "مدل GPU برای بررسی PowerVR مشخص نیست"
            else if (gpu.contains("powervr")) failures += "GPU از خانواده PowerVR است و در فهرست پشتیبانی‌شده این بازی نیست"
            else passed += "GPU از نوع PowerVR شناسایی نشد"
        }

        if (requirement.blockedGpuNames.isNotEmpty()) {
            if (gpu.isBlank()) {
                unknowns += "مدل GPU برای بررسی فهرست GPUهای ناسازگار مشخص نیست"
            } else {
                val blocked = requirement.blockedGpuNames.firstOrNull { gpu.contains(it) }
                if (blocked != null) failures += "مدل GPU در فهرست GPUهای پشتیبانی‌نشده سازنده قرار دارد"
                else passed += "GPU در فهرست محدودیت‌های اعلام‌شده پیدا نشد"
            }
        }

        if (requirement.minimumSocNote != null) {
            unknowns += "حداقل چیپست نیازمند تطبیق دقیق مدل SoC با فهرست رسمی است"
        }

        val status = when {
            failures.isNotEmpty() -> "حداقل یک شرط رسمی تأمین نمی‌شود"
            unknowns.isNotEmpty() -> "اطلاعات ناکافی؛ نتیجه قطعی نیست"
            else -> "حداقل موارد ثبت‌شده تأمین شده؛ عملکرد تضمین نیست"
        }

        return GameCompatibilityResult(
            status = status,
            reasons = failures,
            unknowns = unknowns,
            passedChecks = passed,
            sourceName = requirement.sourceName,
            sourceUrl = requirement.sourceUrl,
            verifiedOn = requirement.verifiedOn
        )
    }
}
