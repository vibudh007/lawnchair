package app.lawnchair.allapps.colors

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import app.lawnchair.theme.color.tokens.ColorTokens
import com.android.launcher3.BaseActivity
import com.android.launcher3.R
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

    private var state: ColorsDrawerState? = null

    /** Forced hidden by the container, e.g. while searching. */
    private var suppressed = false

    fun setSuppressed(value: Boolean) {
        if (suppressed == value) return
        suppressed = value
        rebuild()
    }
    private val dotSize = dp(28)
    private val dotTouch = dp(44)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(4), dp(8), dp(4))
        contentDescription = context.getString(R.string.colors_drawer_filter_by_color)
        elevation = dp(3).toFloat()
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

    /** Height the app list should leave free at the bottom so its last row is not hidden. */
    fun reservedHeight(): Int = if (visibility == VISIBLE) dotTouch + dp(8) + dp(16) else 0

    private fun rebuild() {
        val s = state
        // A single color is not a useful filter, so hide the bar in that case too.
        val show = !suppressed && s != null && s.isEnabled && s.availableColors.size > 1
        visibility = if (show) VISIBLE else GONE
        if (!show) return

        background = GradientDrawable().apply {
            cornerRadius = (dotTouch + dp(8)) / 2f
            setColor(ColorTokens.SurfaceContainerHighest.resolveColor(context))
        }
        removeAllViews()
        val accent = ColorTokens.ColorAccent.resolveColor(context)
        val ring = ColorTokens.TextColorPrimary.resolveColor(context)
        s!!.availableColors.forEach { bucket ->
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
        background = android.graphics.drawable.InsetDrawable(
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(fill)
                if (selected) setStroke(dp(3), ring) else setStroke(dp(1), ColorUtils.setAlphaComponent(ring, 0x33))
            },
            inset,
        )
        contentDescription = context.getString(bucket.labelRes())
        isSelected = selected
        layoutParams = LayoutParams(dotTouch, dotTouch)
        scaleX = if (selected) 1.15f else 1f
        scaleY = scaleX
        setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            pulse(it)
            onClick()
        }
    }

    private fun pulse(view: View) {
        ValueAnimator.ofFloat(0.85f, 1f).apply {
            duration = 220
            addUpdateListener {
                view.scaleX = it.animatedValue as Float
                view.scaleY = view.scaleX
            }
            start()
        }
    }

    private fun dp(value: Int) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics,
    ).toInt()
}

fun AppColorBucket.labelRes(): Int = when (this) {
    AppColorBucket.RED -> R.string.colors_drawer_color_red
    AppColorBucket.ORANGE -> R.string.colors_drawer_color_orange
    AppColorBucket.YELLOW -> R.string.colors_drawer_color_yellow
    AppColorBucket.GREEN -> R.string.colors_drawer_color_green
    AppColorBucket.BLUE -> R.string.colors_drawer_color_blue
    AppColorBucket.PURPLE -> R.string.colors_drawer_color_purple
    AppColorBucket.NEUTRAL -> R.string.colors_drawer_color_neutral
}
