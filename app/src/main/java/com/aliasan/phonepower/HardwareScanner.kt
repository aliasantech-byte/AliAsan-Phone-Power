package com.aliasan.phonepower

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import java.io.File
import java.util.Locale

data class HardwareSnapshot(
    val socModel: String,
    val socManufacturer: String,
    val gpuVendor: String,
    val gpuRenderer: String,
    val glVersion: String,
    val totalRamGb: Double?,
    val availableRamGb: Double?,
    val thermalStatus: String
)

object HardwareScanner {
    fun scan(activity: Activity): HardwareSnapshot {
        val memory = readMemory(activity)
        val gpu = if (Build.VERSION.SDK_INT >= 17) readGpu() else null
        return HardwareSnapshot(
            socModel = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL.orEmpty() else "",
            socManufacturer = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MANUFACTURER.orEmpty() else "",
            gpuVendor = gpu?.first.orEmpty(),
            gpuRenderer = gpu?.second.orEmpty(),
            glVersion = gpu?.third.orEmpty(),
            totalRamGb = memory.first,
            availableRamGb = memory.second,
            thermalStatus = readThermalStatus(activity)
        )
    }

    private fun readMemory(context: Context): Pair<Double?, Double?> {
        return try {
            if (Build.VERSION.SDK_INT >= 16) {
                val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val info = ActivityManager.MemoryInfo()
                manager.getMemoryInfo(info)
                Pair(info.totalMem / 1073741824.0, info.availMem / 1073741824.0)
            } else {
                val line = File("/proc/meminfo").useLines { lines ->
                    lines.firstOrNull { it.startsWith("MemTotal:") }
                } ?: return Pair(null, null)
                val kb = line.filter { it.isDigit() }.toLongOrNull()
                Pair(kb?.div(1048576.0), null)
            }
        } catch (_: Exception) {
            Pair(null, null)
        }
    }

    private fun readThermalStatus(context: Context): String {
        if (Build.VERSION.SDK_INT < 29) return "در نسخه اندروید پشتیبانی نمی‌شود"
        return try {
            val manager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            when (manager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "عادی"
                PowerManager.THERMAL_STATUS_LIGHT -> "گرمای کم"
                PowerManager.THERMAL_STATUS_MODERATE -> "گرمای متوسط"
                PowerManager.THERMAL_STATUS_SEVERE -> "گرمای زیاد"
                PowerManager.THERMAL_STATUS_CRITICAL -> "گرمای بحرانی"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "وضعیت اضطراری"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "خاموشی حفاظتی"
                else -> "نامشخص"
            }
        } catch (_: Exception) {
            "نامشخص"
        }
    }

    private fun readGpu(): Triple<String, String, String>? {
        var display: EGLDisplay? = null
        var surface: EGLSurface? = null
        var context: android.opengl.EGLContext? = null
        var initialized = false
        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) return null
            val versions = IntArray(2)
            if (!EGL14.eglInitialize(display, versions, 0, versions, 1)) return null
            initialized = true

            val attributes = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            if (!EGL14.eglChooseConfig(display, attributes, 0, configs, 0, 1, count, 0) ||
                count[0] == 0
            ) return null
            val config = configs[0] ?: return null

            context = EGL14.eglCreateContext(
                display, config, EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
            )
            if (context == EGL14.EGL_NO_CONTEXT) return null

            surface = EGL14.eglCreatePbufferSurface(
                display, config,
                intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0
            )
            if (surface == EGL14.EGL_NO_SURFACE) return null
            if (!EGL14.eglMakeCurrent(display, surface, surface, context)) return null

            val vendor = GLES20.glGetString(GLES20.GL_VENDOR).orEmpty()
            val renderer = GLES20.glGetString(GLES20.GL_RENDERER).orEmpty()
            val version = GLES20.glGetString(GLES20.GL_VERSION).orEmpty()
            if (vendor.isBlank() && renderer.isBlank() && version.isBlank()) return null
            return Triple(vendor, renderer, version)
        } catch (_: Exception) {
            return null
        } finally {
            try {
                if (display != null && display != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(
                        display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_CONTEXT
                    )
                    if (surface != null && surface != EGL14.EGL_NO_SURFACE) {
                        EGL14.eglDestroySurface(display, surface)
                    }
                    if (context != null && context != EGL14.EGL_NO_CONTEXT) {
                        EGL14.eglDestroyContext(display, context)
                    }
                    if (initialized) EGL14.eglTerminate(display)
                }
            } catch (_: Exception) {
            }
        }
    }
}
