
package com.aliasan.phonepower

import android.app.Activity
import android.app.AlertDialog
import android.app.ActivityManager
import android.content.Intent
import android.net.Uri
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale

private data class GameAssessment(
    val title: String,
    val detail: String,
    val score: Int?,
    val confidence: Int
)

class MainActivity : Activity() {

    private val navy = Color.rgb(16, 29, 53)
    private val blue = Color.rgb(39, 93, 164)
    private val green = Color.rgb(37, 200, 120)
    private val dark = Color.rgb(35, 45, 60)
    private val muted = Color.rgb(111, 124, 144)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    data class Game(
        val name: String,
        val android: Int? = null,
        val ram: Double? = null,
        val storage: Double? = null,
        val gl: Int? = null,
        val cores: Int? = null,
        val bit64: Boolean = false,
        val extra: String = ""
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val hardware = HardwareScanner.scan(this)
        if (Build.VERSION.SDK_INT >= 21) {
            window.statusBarColor = navy
            window.navigationBarColor = navy
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(242, 245, 249))
            clipToPadding = false
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(22))
            background = rounded(navy, 24)
            if (Build.VERSION.SDK_INT >= 21) elevation = dp(3).toFloat()
        }
        val brand = TextView(this).apply {
            text = "علی آسان\nابزارهای آسان موبایل"
            textSize = 16f
            setTextColor(Color.rgb(174, 197, 226))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        val title = TextView(this).apply {
            text = "توان‌سنج گوشی"
            textSize = 27f
            setTextColor(Color.WHITE)
            setPadding(0, dp(8), 0, dp(4))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val subtitle = TextView(this).apply {
            text = "شناسنامه سخت‌افزار و بررسی سازگاری بازی‌ها"
            textSize = 14f
            setTextColor(Color.rgb(220, 229, 241))
        }
        val tag = TextView(this).apply {
            text = "سریع و آسان"
            textSize = 12f
            setTextColor(navy)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = rounded(green, 30)
        }
        header.addView(brand)
        header.addView(title)
        header.addView(subtitle)
        header.addView(tag, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) })
        root.addView(header, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })

        addText(root, "اطلاعات دستگاه از سیستم خوانده می‌شود. نتیجه سازگاری بازی‌ها تخمینی است و اجرای روان یا FPS مشخصی را تضمین نمی‌کند.")

        addSection(root, "مشخصات عمومی")
        addRow(root, "برند", Build.MANUFACTURER)
        addRow(root, "مدل", Build.MODEL)
        addRow(root, "نام دستگاه", Build.DEVICE)
        addRow(root, "نام محصول", Build.PRODUCT)
        addRow(root, "شناسه سخت‌افزار", Build.HARDWARE)
        addRow(root, "نسخه اندروید", Build.VERSION.RELEASE)
        addRow(root, "سطح API", Build.VERSION.SDK_INT.toString())
        addRow(root, "نسخه بیلد", Build.DISPLAY)

        addSection(root, "پردازنده و حافظه")
        addRow(root, "مدل چیپست / SoC", hardware.socModel.ifBlank { "از API سیستم قابل دریافت نیست" })
        addRow(root, "سازنده چیپست", hardware.socManufacturer.ifBlank { "از API سیستم قابل دریافت نیست" })
        addRow(root, "تعداد هسته‌های قابل استفاده", Runtime.getRuntime().availableProcessors().toString())
        addRow(root, "معماری پردازنده", getAbi())
        addRow(root, "پشتیبانی ۶۴ بیتی", if (is64Bit()) "بله" else "خیر یا نامشخص")
        addRow(root, "حافظه RAM کل", formatGb(hardware.totalRamGb))
        addRow(root, "RAM در دسترس هنگام اسکن", formatGb(hardware.availableRamGb))
        addRow(root, "فضای ذخیره‌سازی آزاد", formatGb(getFreeStorageGb()))

        addSection(root, "صفحه‌نمایش و گرافیک")
        val metrics = resources.displayMetrics
        addRow(root, "وضوح صفحه", "${metrics.widthPixels} × ${metrics.heightPixels}")
        addRow(root, "تراکم صفحه", "${metrics.densityDpi} DPI")
        addRow(root, "اندازه چگالی", String.format(Locale.US, "%.2f", metrics.density))
        addRow(root, "نسخه OpenGL ES", hardware.glVersion.ifBlank { getGlVersion() })
        addRow(root, "سازنده GPU", hardware.gpuVendor.ifBlank { "قابل شناسایی نبود" })
        addRow(root, "مدل / Renderer گرافیک", hardware.gpuRenderer.ifBlank { "قابل شناسایی نبود" })
        addRow(root, "وضعیت حرارتی سیستم", hardware.thermalStatus)

        addSection(root, "باتری و تجهیزات")
        addRow(root, "وضعیت باتری", getBatteryInfo())
        addRow(root, "تعداد دوربین‌ها", getCameraCount())
        addRow(root, "تعداد سنسورها", getSensorCount())
        addRow(root, "نام سنسورها", getSensorNames())
        addRow(root, "Wi-Fi", supported("android.hardware.wifi"))
        addRow(root, "بلوتوث", supported("android.hardware.bluetooth"))
        addRow(root, "شبکه موبایل", supported("android.hardware.telephony"))

        addSection(root, "بررسی سازگاری بازی‌ها")
        addText(root, "این بررسی فقط حداقل‌های منتشرشده توسط سازنده را با اطلاعات قابل خواندن گوشی مقایسه می‌کند. عبور از حداقل‌ها تضمین اجرای روان نیست؛ هرجا اطلاعاتی مثل فرکانس CPU یا مدل دقیق چیپست قابل تأیید نباشد، نتیجه قطعی اعلام نمی‌شود.")
        addVerifiedGameCategory(root)
        addUnverifiedGameCategory(root, "بازی‌های ورزشی و مسابقه‌ای در انتظار اطلاعات رسمی", listOf(
            "Dream League Soccer", "Asphalt Legends", "CarX Street", "Real Racing 3"
        ))

        val footer = TextView(this).apply {
            text = "توان‌سنج گوشی علی آسان  |  آموزش آسان تکنولوژی"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, dp(24), 0, dp(8))
        }
        root.addView(footer)
        scroll.addView(root)
        applyPersianFont(root)
        setContentView(scroll)
        showChannelMembershipDialog()
    }

    private val persianTypeface: Typeface by lazy {
        Typeface.createFromAsset(assets, "Vazirmatn-Regular.ttf")
    }

    private fun applyPersianFont(view: View) {
        if (view is TextView) {
            val style = view.typeface?.style ?: Typeface.NORMAL
            view.typeface = Typeface.create(persianTypeface, style)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                applyPersianFont(view.getChildAt(index))
            }
        }
    }

    private fun showChannelMembershipDialog() {
        AlertDialog.Builder(this)
            .setTitle("همراه علی آسان باشید")
            .setMessage(
                "برای اطلاع از نسخه‌های بعدی، قابلیت‌های جدید و آموزش‌های کاربردی، " +
                    "در کانال رسمی علی آسان عضو شوید."
            )
            .setCancelable(false)
            .setPositiveButton("عضویت در کانال ایتا") { _, _ ->
                try {
                    val channelUri = Uri.parse("https://eitaa.com/AliAsanTech")
                    startActivity(Intent(Intent.ACTION_VIEW, channelUri))
                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        "باز کردن کانال امکان‌پذیر نیست. لطفاً ایتا را بررسی کنید.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .show()
    }

    private fun addSection(root: LinearLayout, text: String) {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, dp(18), 0, dp(10))
        }
        val accent = android.view.View(this).apply {
            background = rounded(green, 8)
        }
        wrap.addView(accent, LinearLayout.LayoutParams(dp(4), dp(23)).apply {
            marginEnd = dp(9)
        })
        val label = TextView(this).apply {
            this.text = text
            textSize = 18f
            setTextColor(navy)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        wrap.addView(label)
        root.addView(wrap)
    }

    private fun addText(root: LinearLayout, text: String) {
        val view = TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(muted)
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(dp(4), dp(6), dp(4), dp(8))
        }
        root.addView(view)
    }

    private fun addRow(root: LinearLayout, label: String, value: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            background = rounded(Color.WHITE, 16)
            if (Build.VERSION.SDK_INT >= 21) elevation = dp(1).toFloat()
        }
        val heading = TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(muted)
        }
        val result = TextView(this).apply {
            text = value
            textSize = 15f
            setTextColor(dark)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(4), 0, 0)
        }
        card.addView(heading)
        card.addView(result)
        root.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8) })
    }

    private fun addVerifiedGameCategory(root: LinearLayout) {
        addSection(root, "بازی‌های دارای اطلاعات رسمی")

        for (requirement in GameCompatibilityEngine.verifiedGames) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(15), dp(14), dp(15), dp(14))
                background = rounded(Color.WHITE, 18)
                if (Build.VERSION.SDK_INT >= 21) elevation = dp(1).toFloat()
            }

            val name = TextView(this).apply {
                text = requirement.name
                textSize = 17f
                setTextColor(navy)
                setTypeface(typeface, Typeface.BOLD)
            }

            val status = TextView(this).apply {
                text = "برای شروع، دکمه تست بازی را بزنید."
                textSize = 14f
                setTextColor(blue)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(12), dp(10), dp(12))
                background = rounded(Color.rgb(232, 241, 253), 13)
            }

            val progress = android.widget.ProgressBar(this).apply {
                isIndeterminate = true
                visibility = View.GONE
            }

            val detail = TextView(this).apply {
                text = ""
                textSize = 13f
                setTextColor(dark)
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(10), 0, dp(8))
                visibility = View.GONE
            }

            val source = TextView(this).apply {
                text = "منبع رسمی: ${requirement.sourceName} | بررسی: ${requirement.verifiedOn}\nبرای مشاهده منبع رسمی لمس کنید"
                textSize = 12f
                setTextColor(blue)
                setPadding(0, dp(7), 0, 0)
                visibility = View.GONE
                isClickable = true
                setOnClickListener {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(requirement.sourceUrl)))
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "باز کردن منبع ممکن نیست", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            val testButton = TextView(this).apply {
                text = "🎮  تست بازی"
                textSize = 15f
                setTextColor(Color.WHITE)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(13), dp(12), dp(13))
                background = rounded(navy, 14)
                isClickable = true
                isFocusable = true
            }

            testButton.setOnClickListener {
                if (!testButton.isEnabled) return@setOnClickListener

                testButton.isEnabled = false
                testButton.alpha = 0.65f
                testButton.text = "در حال بررسی..."
                status.text = "در حال دریافت اطلاعات بازی و خواندن مشخصات گوشی..."
                status.setTextColor(blue)
                status.background = rounded(Color.rgb(232, 241, 253), 13)
                progress.visibility = View.VISIBLE
                detail.visibility = View.GONE
                source.visibility = View.GONE

                Thread {
                    try {
                        val freshHardware = HardwareScanner.scan(this@MainActivity)
                        val abis = if (Build.VERSION.SDK_INT >= 21) {
                            Build.SUPPORTED_ABIS.toList()
                        } else {
                            listOf(Build.CPU_ABI)
                        }
                        val result = GameCompatibilityEngine.assess(
                            requirement = requirement,
                            hardware = freshHardware,
                            freeStorageGb = getFreeStorageGb(),
                            cpuCores = Runtime.getRuntime().availableProcessors(),
                            supportedAbis = abis
                        )

                        runOnUiThread {
                            if (isFinishing || isDestroyed) return@runOnUiThread

                            val isFailure = result.reasons.isNotEmpty()
                            val isComplete = result.unknowns.isEmpty() && !isFailure
                            val statusColor = when {
                                isFailure -> Color.rgb(180, 48, 48)
                                isComplete -> Color.rgb(20, 135, 83)
                                else -> blue
                            }
                            val statusBg = when {
                                isFailure -> Color.rgb(255, 237, 237)
                                isComplete -> Color.rgb(229, 248, 238)
                                else -> Color.rgb(232, 241, 253)
                            }

                            status.text = result.status
                            status.setTextColor(statusColor)
                            status.background = rounded(statusBg, 13)

                            val parts = mutableListOf<String>()
                            if (result.passedChecks.isNotEmpty()) {
                                parts += "موارد تأییدشده: " + result.passedChecks.joinToString("، ")
                            }
                            if (result.reasons.isNotEmpty()) {
                                parts += "موارد تأمین‌نشده: " + result.reasons.joinToString("؛ ")
                            }
                            if (result.unknowns.isNotEmpty()) {
                                parts += "نیازمند بررسی بیشتر: " + result.unknowns.joinToString("؛ ")
                            }
                            detail.text = parts.joinToString("\n\n")
                                .ifBlank { "داده‌ای برای نمایش وجود ندارد." }

                            progress.visibility = View.GONE
                            detail.visibility = View.VISIBLE
                            source.visibility = View.VISIBLE
                            testButton.text = "↻  آزمایش دوباره"
                            testButton.isEnabled = true
                            testButton.alpha = 1f
                        }
                    } catch (_: Exception) {
                        runOnUiThread {
                            if (isFinishing || isDestroyed) return@runOnUiThread
                            progress.visibility = View.GONE
                            status.text = "بررسی کامل نشد؛ دوباره تلاش کنید."
                            status.setTextColor(Color.rgb(180, 48, 48))
                            status.background = rounded(Color.rgb(255, 237, 237), 13)
                            testButton.text = "تلاش دوباره"
                            testButton.isEnabled = true
                            testButton.alpha = 1f
                        }
                    }
                }.start()
            }

            card.addView(name)
            card.addView(status, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(9) })
            card.addView(progress, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(32)
            ).apply { topMargin = dp(8) })
            card.addView(detail)
            card.addView(source)
            card.addView(testButton, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) })
            root.addView(card, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) })
        }
    }

    private fun addUnverifiedGameCategory(
        root: LinearLayout,
        category: String,
        games: List<String>
    ) {
        addSection(root, category)
        for (game in games) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(15), dp(14), dp(15), dp(14))
                background = rounded(Color.WHITE, 17)
                if (Build.VERSION.SDK_INT >= 21) elevation = dp(1).toFloat()
            }
            val name = TextView(this).apply {
                text = game
                textSize = 16f
                setTextColor(navy)
                setTypeface(typeface, Typeface.BOLD)
            }
            val status = TextView(this).apply {
                text = "اطلاعات رسمی کافی برای تشخیص وجود ندارد"
                textSize = 14f
                setTextColor(blue)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(8), 0, dp(4))
            }
            val note = TextView(this).apply {
                text = "تا زمان تأیید نیازمندی نسخه فعلی بازی، برنامه درباره سازگاری این گوشی حدس نمی‌زند."
                textSize = 12f
                setTextColor(muted)
                setLineSpacing(dp(3).toFloat(), 1f)
            }
            card.addView(name)
            card.addView(status)
            card.addView(note)
            root.addView(card, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(9) })
        }
    }

    private fun addGameCategory(root: LinearLayout, category: String, games: List<Game>) {
        addSection(root, category)
        for (game in games) {
            val metrics = buildGameMetrics(game)
            val assessment = assessGame(game, metrics)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(15), dp(15), dp(15), dp(12))
                background = rounded(Color.WHITE, 19)
                if (Build.VERSION.SDK_INT >= 21) elevation = dp(2).toFloat()
            }
            val name = TextView(this).apply {
                text = game.name
                textSize = 17f
                setTextColor(navy)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val resultCaption = TextView(this).apply {
                text = "نتیجه بررسی سازگاری"
                textSize = 12f
                setTextColor(muted)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(12), 0, dp(6))
            }
            val statusColor = when {
                assessment.title.contains("ناسازگاری") -> Color.rgb(190, 55, 55)
                assessment.title.contains("قابل اجرا") && (assessment.score ?: 0) >= 70 ->
                    Color.rgb(20, 135, 83)
                else -> Color.rgb(39, 93, 164)
            }
            val statusBackground = when {
                assessment.title.contains("ناسازگاری") -> Color.rgb(255, 235, 235)
                assessment.title.contains("قابل اجرا") && (assessment.score ?: 0) >= 70 ->
                    Color.rgb(225, 248, 237)
                else -> Color.rgb(232, 241, 253)
            }
            val status = TextView(this).apply {
                text = assessment.title
                textSize = 19f
                setTextColor(statusColor)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(15), dp(12), dp(15))
                minHeight = dp(62)
                background = rounded(statusBackground, 16)
            }
            val requirementCaption = TextView(this).apply {
                text = "نیازمندی‌های ثبت‌شده و وضعیت گوشی"
                textSize = 14f
                setTextColor(navy)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(12), 0, dp(2))
            }
            val detail = TextView(this).apply {
                text = assessment.detail
                textSize = 15f
                setTextColor(dark)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setLineSpacing(dp(4).toFloat(), 1.05f)
                setPadding(0, dp(7), 0, dp(8))
            }
            val confidence = TextView(this).apply {
                text = "تکمیل داده‌های چهار شاخص: ${assessment.confidence}٪"
                textSize = 12f
                setTextColor(muted)
            }
            val score = TextView(this).apply {
                text = if (assessment.score == null) "میانگین توان اجرا: داده کافی نیست"
                    else "میانگین تخمینی توان اجرا: ${assessment.score} از ۱۰۰"
                textSize = 17f
                setTextColor(if ((assessment.score ?: 0) >= 70) Color.rgb(25, 145, 91) else blue)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(5))
            }
            card.addView(name)
            card.addView(resultCaption)
            card.addView(status, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            val requirementBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(13), dp(10), dp(13), dp(10))
                background = rounded(Color.rgb(237, 244, 253), 15)
            }
            requirementBox.addView(requirementCaption)
            requirementBox.addView(detail)
            card.addView(requirementBox, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) })
            card.addView(confidence)
            card.addView(score)
            val chart = GamePowerChartView(this, metrics).apply {
                setPadding(dp(4), dp(5), dp(4), dp(2))
                background = rounded(Color.rgb(247, 249, 252), 13)
            }
            card.addView(chart, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(226)
            ).apply { topMargin = dp(10) })
            root.addView(card, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) })
        }
    }

    private fun buildGameMetrics(game: Game): List<PowerMetric> {
        val ram = getRamGb()
        val cpuCores = Runtime.getRuntime().availableProcessors().toDouble()
        val gl = getGlNumber()?.let { glVersionValue(it) }

        fun ratio(actual: Double?, required: Double?): Int? {
            if (actual == null || required == null || required <= 0.0) return null
            return (actual / required * 100.0).toInt().coerceIn(0, 100)
        }

        // Use a disclosed reference level when a game's minimum is not recorded.
        val ramTarget = game.ram ?: 4.0
        val cpuTarget = game.cores?.toDouble() ?: 4.0
        val gpuTarget = game.gl?.let { it / 10.0 } ?: 3.0
        val architectureScore = if (game.bit64 && !is64Bit()) 0 else 100

        return listOf(
            PowerMetric("RAM", ratio(ram, ramTarget)),
            PowerMetric("CPU", ratio(cpuCores, cpuTarget)),
            PowerMetric("گرافیک", ratio(gl, gpuTarget)),
            PowerMetric("معماری", architectureScore)
        )
    }

    private fun assessGame(
        game: Game,
        metrics: List<PowerMetric>
    ): GameAssessment {
        val failures = mutableListOf<String>()

        if (game.android != null && Build.VERSION.SDK_INT < game.android) {
            failures.add("نسخه اندروید پایین‌تر از حداقل موردنیاز است")
        }

        val ram = getRamGb()
        if (game.ram != null && ram != null && ram < game.ram) {
            failures.add("RAM گوشی از حداقل اعلام‌شده کمتر است")
        }

        val storage = getFreeStorageGb()
        if (game.storage != null && storage != null && storage < game.storage) {
            failures.add("فضای ذخیره‌سازی آزاد کافی نیست")
        }

        val gl = getGlNumber()
        val requiredGl = game.gl?.let { ((it / 10) shl 16) or (it % 10) }
        if (requiredGl != null && gl != null && gl < requiredGl) {
            failures.add("نسخه OpenGL ES پایین‌تر از حداقل موردنیاز است")
        }

        if (game.cores != null &&
            Runtime.getRuntime().availableProcessors() < game.cores
        ) {
            failures.add("تعداد هسته‌های قابل استفاده کمتر از حداقل است")
        }

        if (game.bit64 && !is64Bit()) {
            failures.add("معماری ۶۴ بیتی موردنیاز تأمین نشده است")
        }

        val knownMetrics = metrics.mapNotNull { it.score }
        val score = if (knownMetrics.size == 4) knownMetrics.average().toInt() else null
        val confidence = (knownMetrics.size * 100 / 4).coerceIn(0, 100)

        val title = when {
            failures.isNotEmpty() -> "احتمال ناسازگاری"
            score == null || knownMetrics.size < 2 -> "اطلاعات کافی برای تشخیص وجود ندارد"
            game.extra.isNotBlank() -> "احتمالاً قابل اجرا؛ نیازمند بررسی بیشتر"
            score >= 85 -> "احتمالاً قابل اجرا"
            score >= 60 -> "احتمال اجرا با تنظیمات گرافیکی پایین‌تر"
            else -> "احتمال اجرای ضعیف"
        }

        val detail = when {
            failures.isNotEmpty() -> failures.joinToString("؛ ")
            score == null || knownMetrics.size < 2 ->
                "برای محاسبه میانگین چهار شاخص، بخشی از اطلاعات سخت‌افزار در دسترس نیست."
            game.extra.isNotBlank() ->
                game.extra + "؛ امتیاز گرافیک بر پایه OpenGL است و مدل GPU یا عملکرد واقعی CPU/GPU بنچمارک نشده است."
            score >= 85 ->
                "میانگین چهار شاخص سخت‌افزاری مناسب است؛ این عدد بنچمارک FPS یا تضمین اجرای روان نیست."
            score >= 60 ->
                "این میانگین تخمینی است؛ ممکن است برای اجرای بهتر، تنظیمات گرافیکی پایین‌تر لازم باشد."
            else ->
                "یک یا چند شاخص سخت‌افزاری با سطح مرجع بازی فاصله دارد."
        }

        return GameAssessment(title, detail, score, confidence)
    }

    private fun glVersionValue(packed: Int): Double {
        val major = packed ushr 16
        val minor = packed and 0xffff
        return major + minor / 10.0
    }

    private fun getRamGb(): Double? {
        return try {
            val line = File("/proc/meminfo").readLines()
                .firstOrNull { it.startsWith("MemTotal:") }
                ?: return null

            val kb = line.filter { it.isDigit() }.toLongOrNull()
                ?: return null

            kb / 1024.0 / 1024.0
        } catch (e: Exception) {
            null
        }
    }

    private fun getFreeStorageGb(): Double? {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val bytes = stat.availableBlocks.toLong() * stat.blockSize.toLong()
            bytes / 1024.0 / 1024.0 / 1024.0
        } catch (e: Exception) {
            null
        }
    }

    private fun formatGb(value: Double?): String {
        return if (value == null) {
            "نامشخص"
        } else {
            String.format(Locale.US, "%.2f GB", value)
        }
    }

    private fun getAbi(): String {
        return if (Build.VERSION.SDK_INT >= 21) {
            Build.SUPPORTED_ABIS.joinToString(", ")
        } else {
            Build.CPU_ABI
        }
    }

    private fun is64Bit(): Boolean {
        return if (Build.VERSION.SDK_INT >= 21) {
            Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()
        } else {
            false
        }
    }

    private fun getGlNumber(): Int? {
        return try {
            val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            val version = manager.deviceConfigurationInfo.reqGlEsVersion
            if (version == 0) null else version
        } catch (e: Exception) {
            null
        }
    }

    private fun getGlVersion(): String {
        val version = getGlNumber() ?: return "نامشخص"
        val major = version shr 16
        val minor = version and 0xffff
        return "$major.$minor"
    }

    private fun getBatteryInfo(): String {
        return try {
            val intent = registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            ) ?: return "نامشخص"

            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)

            if (level < 0 || scale <= 0) {
                "نامشخص"
            } else {
                "${level * 100 / scale} درصد"
            }
        } catch (e: Exception) {
            "نامشخص"
        }
    }

    private fun getCameraCount(): String {
        return try {
            if (Build.VERSION.SDK_INT >= 21) {
                val manager = getSystemService(CAMERA_SERVICE) as CameraManager
                manager.cameraIdList.size.toString()
            } else {
                if (packageManager.hasSystemFeature(
                    PackageManager.FEATURE_CAMERA
                )) "حداقل ۱" else "ندارد"
            }
        } catch (e: Exception) {
            "نامشخص"
        }
    }

    private fun getSensorCount(): String {
        return try {
            val manager = getSystemService(SENSOR_SERVICE) as SensorManager
            manager.getSensorList(Sensor.TYPE_ALL).size.toString()
        } catch (e: Exception) {
            "نامشخص"
        }
    }

    private fun getSensorNames(): String {
        return try {
            val manager = getSystemService(SENSOR_SERVICE) as SensorManager
            val names = manager.getSensorList(Sensor.TYPE_ALL)
                .take(10)
                .map { it.name }

            if (names.isEmpty()) "نامشخص"
            else names.joinToString("، ")
        } catch (e: Exception) {
            "نامشخص"
        }
    }

    private fun supported(feature: String): String {
        return if (packageManager.hasSystemFeature(feature)) {
            "پشتیبانی می‌شود"
        } else {
            "شناسایی نشد"
        }
    }
}
