package com.focusguard.app.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.focusguard.app.MainActivity
import com.focusguard.app.domain.TimeFormatters
import com.focusguard.app.util.PermissionHelper

/**
 * Displays the calm, full-screen No-Scroll Countdown overlay over restricted recreational apps
 * using SYSTEM_ALERT_WINDOW (NO Accessibility Service used in v1.0).
 *
 * Always shows an Emergency Unlock button that opens FocusGuard's one-confirm Emergency Unlock screen.
 * Never covers dialer, emergency calls, messaging, Settings, launcher, or FocusGuard itself.
 */
class BreakOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var overlayView: View? = null
    private var timerTextView: TextView? = null
    private var taskTextView: TextView? = null

    val isShowing: Boolean
        get() = overlayView != null

    fun showOrUpdate(remainingMillis: Long, pendingTaskTitle: String?) {
        if (!PermissionHelper.hasOverlayPermission(context)) {
            hide()
            return
        }
        mainHandler.post {
            val formatted = TimeFormatters.formatCountdownMmSs(remainingMillis)
            val taskText = pendingTaskTitle?.takeIf { it.isNotBlank() }
                ?: "Step away from the screen for a few calm minutes."

            if (overlayView == null) {
                val created = buildOverlayView(formatted, taskText)
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                    PixelFormat.OPAQUE
                ).apply {
                    gravity = Gravity.CENTER
                }

                runCatching {
                    windowManager.addView(created, params)
                    overlayView = created
                }
            } else {
                timerTextView?.text = formatted
                taskTextView?.text = taskText
            }
        }
    }

    fun hide() {
        mainHandler.post {
            val view = overlayView ?: return@post
            runCatching { windowManager.removeViewImmediate(view) }
            overlayView = null
            timerTextView = null
            taskTextView = null
        }
    }

    private fun buildOverlayView(initialTime: String, initialTask: String): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#FAF8FF"))
            setPadding(dp(24), dp(56), dp(24), dp(36))
        }

        // Top purple badge matching UI-09 No-Scroll Countdown
        val badge = TextView(context).apply {
            text = "On Break · Restricted"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = roundedRect("#712AE2", 999f)
        }
        val badgeRow = LinearLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            gravity = Gravity.START
            addView(badge)
        }
        root.addView(badgeRow)

        root.addView(spacer(0, 1f))

        // Circular timer container
        val circle = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val size = dp(210)
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
                setStroke(dp(12), Color.parseColor("#712AE2"))
            }
        }

        val timeLeftLabel = TextView(context).apply {
            text = "Time left"
            setTextColor(Color.parseColor("#434655"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
        }
        val countdown = TextView(context).apply {
            text = initialTime
            setTextColor(Color.parseColor("#191B23"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 40f)
            typeface = Typeface.create("monospace", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        timerTextView = countdown
        circle.addView(timeLeftLabel)
        circle.addView(countdown)
        root.addView(circle)

        root.addView(fixedSpace(28))

        val headline = TextView(context).apply {
            text = "No scrolling for now"
            setTextColor(Color.parseColor("#191B23"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(headline)

        root.addView(fixedSpace(8))

        val subtitle = TextView(context).apply {
            text = "Your chosen recreational apps are paused until the timer ends. Phone calls still work normally."
            setTextColor(Color.parseColor("#434655"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), 0)
        }
        root.addView(subtitle)

        root.addView(fixedSpace(24))

        // Responsibility card
        val taskCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#F3F3FE"))
                setStroke(dp(1), Color.parseColor("#C3C6D7"))
            }
        }
        val taskLabel = TextView(context).apply {
            text = "Pending responsibility"
            setTextColor(Color.parseColor("#712AE2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val taskBody = TextView(context).apply {
            text = initialTask
            setTextColor(Color.parseColor("#191B23"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, dp(6), 0, 0)
        }
        taskTextView = taskBody
        taskCard.addView(taskLabel)
        taskCard.addView(taskBody)
        root.addView(taskCard)

        root.addView(spacer(0, 1f))

        // Always-visible Emergency Unlock button (48dp+ touch target - NFR-11, FR-48)
        val unlockBtn = TextView(context).apply {
            text = "Emergency Unlock"
            setTextColor(Color.parseColor("#191B23"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            minHeight = dp(52)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(Color.parseColor("#EDEDF9"))
                setStroke(dp(1), Color.parseColor("#C3C6D7"))
            }
            setOnClickListener {
                // Immediately hide overlay and open FocusGuard Emergency Unlock screen (<2s response - NFR-04).
                hide()
                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(
                        NotificationHelper.EXTRA_NAV_ROUTE,
                        NotificationHelper.ROUTE_EMERGENCY_UNLOCK
                    )
                }
                context.startActivity(intent)
            }
        }
        root.addView(unlockBtn)

        root.addView(fixedSpace(8))

        val footnote = TextView(context).apply {
            text = "Available anytime during a restricted break"
            setTextColor(Color.parseColor("#434655"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
        }
        root.addView(footnote)

        return root
    }

    private fun roundedRect(colorHex: String, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp.toInt()).toFloat()
            setColor(Color.parseColor(colorHex))
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }

    private fun fixedSpace(heightDp: Int): View {
        return View(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(heightDp)
            )
        }
    }

    private fun spacer(heightDp: Int, weight: Float): View {
        return View(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(heightDp),
                weight
            )
        }
    }
}
