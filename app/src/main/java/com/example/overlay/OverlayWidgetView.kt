package com.example.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class OverlayWidgetView(
    context: Context,
    private val windowManager: WindowManager,
    private val layoutParams: WindowManager.LayoutParams,
    private val onScanNow: () -> Unit,
    private val onToggleAutoScan: () -> Unit,
    private val onRequestOcrConsent: () -> Unit,
    private val onNextMission: () -> Unit,
    private val onOpenApp: () -> Unit,
    private val onCloseOverlay: () -> Unit
) : FrameLayout(context) {

    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).toInt()

    private var isExpanded = false
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var hasDragged = false

    // Compact pill views
    private val compactContainer: LinearLayout
    private val compactDot: View
    private val compactHandleText: TextView
    private val compactPointsBadge: TextView

    // Expanded HUD views
    private val expandedContainer: LinearLayout
    private val expandedStatusDot: View
    private val expandedTitleText: TextView
    private val expandedTargetText: TextView
    private val expandedStatusText: TextView
    private val expandedPointsText: TextView
    private val primaryScanButton: TextView
    private val autoScanButton: TextView

    init {
        // Compact Floating Pill
        compactContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = createPillBackground(
                fillColor = Color.parseColor("#EE111622"),
                strokeColor = Color.parseColor("#FF2E63"),
                radiusDp = 26
            )
            elevation = dp(10).toFloat()
        }

        compactDot = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply {
                marginEnd = dp(8)
            }
            background = createCircleDrawable(Color.parseColor("#00E5B8"))
        }

        compactHandleText = TextView(context).apply {
            text = "@tiktok"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
        }

        compactPointsBadge = TextView(context).apply {
            text = "0 pts"
            setTextColor(Color.parseColor("#0A0D14"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(3), dp(8), dp(3))
            background = createPillBackground(
                fillColor = Color.parseColor("#FFB800"),
                strokeColor = Color.TRANSPARENT,
                radiusDp = 12
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(8)
            }
        }

        compactContainer.addView(compactDot)
        compactContainer.addView(compactHandleText)
        compactContainer.addView(compactPointsBadge)

        // Expanded Floating HUD Card
        expandedContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))
            background = createPillBackground(
                fillColor = Color.parseColor("#F5111622"),
                strokeColor = Color.parseColor("#2D3752"),
                radiusDp = 20
            )
            elevation = dp(14).toFloat()
            visibility = View.GONE
            layoutParams = LayoutParams(dp(268), LayoutParams.WRAP_CONTENT)
        }

        // Top header bar
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        expandedStatusDot = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(9), dp(9)).apply {
                marginEnd = dp(7)
            }
            background = createCircleDrawable(Color.parseColor("#00E5B8"))
        }

        expandedTitleText = TextView(context).apply {
            text = "FollowPerk OCR"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        expandedPointsText = TextView(context).apply {
            text = "0 pts"
            setTextColor(Color.parseColor("#FFB800"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(8)
            }
        }

        val collapseBtn = createIconBadge("—", Color.parseColor("#232B40"), Color.parseColor("#CBD5E1")) {
            setExpanded(false)
        }
        val closeBtn = createIconBadge("✕", Color.parseColor("#381926"), Color.parseColor("#FF2E63")) {
            onCloseOverlay()
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).marginStart = dp(6)
        }

        headerRow.addView(expandedStatusDot)
        headerRow.addView(expandedTitleText)
        headerRow.addView(expandedPointsText)
        headerRow.addView(collapseBtn)
        headerRow.addView(closeBtn)

        // Target mission readout
        expandedTargetText = TextView(context).apply {
            text = "Target: @tiktok  •  +150 pts"
            setTextColor(Color.parseColor("#00E5B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(4))
        }

        // Live OCR verdict box
        expandedStatusText = TextView(context).apply {
            text = "Open a TikTok profile to verify follow"
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = createPillBackground(
                fillColor = Color.parseColor("#1A2030"),
                strokeColor = Color.parseColor("#26304A"),
                radiusDp = 12
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(2)
                bottomMargin = dp(10)
            }
        }

        // Primary action row
        val primaryRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        primaryScanButton = createActionChip(
            label = "Scan Now",
            bgColor = Color.parseColor("#FF2E63"),
            textColor = Color.parseColor("#F8FAFC")
        ) {
            onScanNow()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                marginEnd = dp(6)
            }
        }

        autoScanButton = createActionChip(
            label = "Auto-OCR: ON",
            bgColor = Color.parseColor("#1A3533"),
            textColor = Color.parseColor("#00E5B8")
        ) {
            onToggleAutoScan()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f)
        }

        primaryRow.addView(primaryScanButton)
        primaryRow.addView(autoScanButton)

        // Secondary utility row
        val secondaryRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }

        val nextBtn = createActionChip(
            label = "Next Target",
            bgColor = Color.parseColor("#1F273B"),
            textColor = Color.parseColor("#CBD5E1")
        ) {
            onNextMission()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply {
                marginEnd = dp(6)
            }
        }

        val openAppBtn = createActionChip(
            label = "Open App",
            bgColor = Color.parseColor("#1F273B"),
            textColor = Color.parseColor("#CBD5E1")
        ) {
            onOpenApp()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f)
        }

        secondaryRow.addView(nextBtn)
        secondaryRow.addView(openAppBtn)

        expandedContainer.addView(headerRow)
        expandedContainer.addView(expandedTargetText)
        expandedContainer.addView(expandedStatusText)
        expandedContainer.addView(primaryRow)
        expandedContainer.addView(secondaryRow)

        addView(compactContainer)
        addView(expandedContainer)

        attachDragListener(compactContainer)
        attachDragListener(headerRow)
    }

    fun renderState(state: OverlayRuntimeState) {
        compactHandleText.text = "@${state.activeTargetHandle}"
        compactPointsBadge.text = "${state.currentPointsBalance} pts"
        expandedPointsText.text = "${state.currentPointsBalance} pts"
        expandedTargetText.text = "Target: @${state.activeTargetHandle}  •  +${state.activeTargetReward} pts"

        val recentAward = state.lastAwardMessage != null &&
            (System.currentTimeMillis() - state.lastAwardTimestamp) < 5000L

        val indicatorColor = when {
            recentAward -> Color.parseColor("#FFB800")
            state.isScanningNow -> Color.parseColor("#38BDF8")
            state.isScreenCaptureReady && state.isAutoScanActive -> Color.parseColor("#00E5B8")
            state.isScreenCaptureReady -> Color.parseColor("#94A3B8")
            else -> Color.parseColor("#FF2E63")
        }

        compactDot.background = createCircleDrawable(indicatorColor)
        expandedStatusDot.background = createCircleDrawable(indicatorColor)
        compactContainer.background = createPillBackground(
            fillColor = Color.parseColor("#EE111622"),
            strokeColor = if (recentAward) Color.parseColor("#FFB800") else indicatorColor,
            radiusDp = 26
        )

        expandedStatusText.text = when {
            recentAward -> state.lastAwardMessage
            !state.isScreenCaptureReady -> "Tap 'Enable OCR' to read TikTok profiles automatically"
            state.isScanningNow -> "Scanning screen with ML Kit OCR..."
            else -> state.statusHeadline
        }
        expandedStatusText.setTextColor(
            if (recentAward) Color.parseColor("#00E5B8") else Color.parseColor("#CBD5E1")
        )

        if (!state.isScreenCaptureReady) {
            primaryScanButton.text = "Enable OCR"
            primaryScanButton.setOnClickListener { onRequestOcrConsent() }
            autoScanButton.text = "OCR Off"
            autoScanButton.background = createPillBackground(
                fillColor = Color.parseColor("#232B40"),
                strokeColor = Color.TRANSPARENT,
                radiusDp = 12
            )
            autoScanButton.setTextColor(Color.parseColor("#8B99B5"))
        } else {
            primaryScanButton.text = if (state.isScanningNow) "Scanning..." else "Scan Now"
            primaryScanButton.setOnClickListener { onScanNow() }
            autoScanButton.text = if (state.isAutoScanActive) "Auto-OCR: ON" else "Auto-OCR: OFF"
            autoScanButton.background = createPillBackground(
                fillColor = if (state.isAutoScanActive) Color.parseColor("#133B36") else Color.parseColor("#232B40"),
                strokeColor = Color.TRANSPARENT,
                radiusDp = 12
            )
            autoScanButton.setTextColor(
                if (state.isAutoScanActive) Color.parseColor("#00E5B8") else Color.parseColor("#CBD5E1")
            )
        }
    }

    private fun setExpanded(expanded: Boolean) {
        isExpanded = expanded
        compactContainer.visibility = if (expanded) View.GONE else View.VISIBLE
        expandedContainer.visibility = if (expanded) View.VISIBLE else View.GONE
        try {
            windowManager.updateViewLayout(this, layoutParams)
        } catch (_: Exception) {
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragListener(targetView: View) {
        targetView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    hasDragged = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > dp(5) || abs(dy) > dp(5)) {
                        hasDragged = true
                    }
                    layoutParams.x = initialX + dx
                    layoutParams.y = initialY + dy
                    try {
                        windowManager.updateViewLayout(this@OverlayWidgetView, layoutParams)
                    } catch (_: Exception) {
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!hasDragged) {
                        if (targetView === compactContainer) {
                            setExpanded(true)
                        }
                    } else if (!isExpanded) {
                        snapToHorizontalEdge()
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun snapToHorizontalEdge() {
        val screenWidth = context.resources.displayMetrics.widthPixels
        val center = layoutParams.x + width / 2
        layoutParams.x = if (center < screenWidth / 2) dp(12) else (screenWidth - width - dp(12)).coerceAtLeast(dp(12))
        try {
            windowManager.updateViewLayout(this, layoutParams)
        } catch (_: Exception) {
        }
    }

    private fun createActionChip(
        label: String,
        bgColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = createPillBackground(bgColor, Color.TRANSPARENT, 12)
            setOnClickListener { onClick() }
        }
    }

    private fun createIconBadge(
        symbol: String,
        bgColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = symbol
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = createPillBackground(bgColor, Color.TRANSPARENT, 10)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            setOnClickListener { onClick() }
        }
    }

    private fun createPillBackground(fillColor: Int, strokeColor: Int, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fillColor)
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun createCircleDrawable(fillColor: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fillColor)
        }
    }
}
