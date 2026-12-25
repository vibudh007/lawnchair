package app.lawnchair.allapps.colors

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import app.lawnchair.theme.color.tokens.ColorTokens
import com.android.launcher3.BaseActivity
import com.android.launcher3.R
import com.android.launcher3.Utilities
import com.android.launcher3.views.ActivityContext

/**
 * Floating pill at the bottom of the app drawer with one dot per icon color present in the
 * current tab. Tapping a dot filters the list to that color; tapping it again clears the filter.
 * Only shown when the Colors drawer layout is active.
 */
class ColorsFilterBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs),
    ColorsDrawerState.Listener {

    private val dotSize = dp(28)
    private val dotTouch = dp(44)
    private var state: ColorsDrawerState? = null

    /** Forced hidden by the container, e.g. while searching. */
    private var suppressed = false

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(4), dp(8), dp(4))
        contentDescription = context.getString(R.string.colors_drawer_filter_by_color)
        elevation = dp(3).toFloat()
        background = GradientDrawable().apply {
            cornerRadius = (dotTouch + paddingTop + paddingBottom) / 2f
            setColor(ColorTokens.SurfaceContainerHighest.resolveColor(context))
        }
    }

    fun setSuppressed(value: Boolean) {
        if (suppressed == value) return
        suppressed = value
        rebuild()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val activity: ActivityContext = ActivityContext.lookupContext<BaseActivity>(context)
        state = activity.appsView?.colorsDrawerState?.also { it.addListener(this) }
        rebuild()
    }

    override fun onDetachedFromWindow() {
        state?.removeListener(this)
        state = null
        super.onDetachedFromWindow()
    }

    override fun onColorsDrawerStateChanged() = rebuild()

    /**
     * Height the app list should leave free at the bottom so its last row is not hidden: the bar
     * and a gap above it. Read from the state rather than [getVisibility], since the list may
     * update before the bar does.
     */
    fun reservedHeight(): Int = if (state?.showsColorBar == true) dotTouch + paddingTop + paddingBottom + dp(16) else 0

    private fun rebuild() {
        val s = state?.takeIf { !suppressed && it.showsColorBar }
        visibility = if (s != null) VISIBLE else GONE
        if (s == null) return

        removeAllViews()
        val accent = ColorTokens.ColorAccent.resolveColor(context)
        val ring = ColorTokens.TextColorPrimary.resolveColor(context)
        s.availableColors.forEach { bucket ->
            addView(makeDot(bucket, bucket == s.selectedColor, accent, ring) { s.toggleColor(bucket) })
        }
    }

    private fun makeDot(
        bucket: AppColorBucket,
        selected: Boolean,
        accent: Int,
        ring: Int,
        onClick: () -> Unit,
    ): View = View(context).apply {
        val fill = bucket.themed(accent)
        val inset = (dotTouch - dotSize) / 2
        background = InsetDrawable(
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(fill)
                if (selected) setStroke(dp(3), ring) else setStroke(dp(1), ColorUtils.setAlphaComponent(ring, 0x33))
            },
            inset,
        )
        contentDescription = context.getString(bucket.label)
        isSelected = selected
        layoutParams = LayoutParams(dotTouch, dotTouch)
        scaleX = if (selected) 1.15f else 1f
        scaleY = scaleX
        setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onClick()
        }
    }

    private fun dp(value: Int) = Utilities.dpToPx(value.toFloat(), context)
}
