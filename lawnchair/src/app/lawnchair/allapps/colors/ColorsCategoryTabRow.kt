package app.lawnchair.allapps.colors

import com.android.launcher3.anim.AlphaUpdateListener
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import app.lawnchair.font.FontManager
import app.lawnchair.theme.color.tokens.ColorTokens
import com.android.launcher3.BaseActivity
import com.android.launcher3.R
import com.android.launcher3.allapps.FloatingHeaderRow
import com.android.launcher3.allapps.FloatingHeaderView
import com.android.launcher3.views.ActivityContext

/**
 * Horizontally scrolling row of category tabs ("All", then one per category) shown in the
 * all-apps header when the Colors drawer layout is active. A trailing button turns the selected
 * category into a home-screen folder.
 */
class ColorsCategoryTabRow @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs),
    FloatingHeaderRow,
    ColorsDrawerState.Listener {

    private val scroller = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
    }
    private val tabs = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val addFolderButton = ImageButton(context).apply {
        setImageResource(R.drawable.ic_create_new_folder_colors)
        contentDescription = context.getString(R.string.colors_drawer_add_category_to_home)
        background = null
        setOnClickListener { onAddFolderClicked() }
    }

    private var state: ColorsDrawerState? = null
    private var parentHeader: FloatingHeaderView? = null
    private val rowHeight = dp(48)
    private val chipHeight = dp(36)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        scroller.addView(tabs, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, rowHeight))
        addView(scroller, LayoutParams(0, rowHeight, 1f))
        addView(addFolderButton, LayoutParams(rowHeight, rowHeight))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val activity: ActivityContext = ActivityContext.lookupContext<BaseActivity>(context)
        val appsView = activity.appsView
        state = appsView?.colorsDrawerState?.also { it.addListener(this) }
        rebuild()
    }

    override fun onDetachedFromWindow() {
        state?.removeListener(this)
        state = null
        super.onDetachedFromWindow()
    }

    override fun onColorsDrawerStateChanged() {
        val before = visibility
        rebuild()
        if (before != visibility) parentHeader?.requestLayout()
    }

    private fun rebuild() {
        val s = state
        visibility = if (s?.isEnabled == true && s.categories.isNotEmpty()) VISIBLE else GONE
        if (s == null || visibility == GONE) return

        tabs.removeAllViews()
        tabs.addView(makeTab(context.getString(R.string.colors_drawer_all_tab), s.selectedCategoryId == null) { s.selectCategory(null) })
        s.categories.forEach { category ->
            tabs.addView(makeTab(category.label, category.id == s.selectedCategoryId) { s.selectCategory(category.id) })
        }
        addFolderButton.visibility = if (s.selectedCategory() != null) VISIBLE else GONE
        addFolderButton.setColorFilter(ColorTokens.TextColorPrimary.resolveColor(context))

        // Keep the selected tab in view.
        val selectedIndex = s.categories.indexOfFirst { it.id == s.selectedCategoryId } + 1
        tabs.post { tabs.getChildAt(selectedIndex)?.let { scroller.smoothScrollTo(it.left - dp(16), 0) } }
    }

    private fun makeTab(label: String, selected: Boolean, onClick: () -> Unit): TextView {
        val accent = ColorTokens.ColorAccent.resolveColor(context)
        val onSurface = ColorTokens.TextColorPrimary.resolveColor(context)
        return TextView(context).apply {
            text = label
            isSelected = selected
            gravity = Gravity.CENTER
            maxLines = 1
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            FontManager.INSTANCE.get(context).setCustomFont(this, R.id.font_body_medium)
            setPadding(dp(16), 0, dp(16), 0)
            setTextColor(if (selected) accent else onSurface)
            background = GradientDrawable().apply {
                cornerRadius = chipHeight / 2f
                setColor(if (selected) ColorUtils.setAlphaComponent(accent, 0x2E) else 0)
                if (!selected) setStroke(dp(1), ColorUtils.setAlphaComponent(onSurface, 0x26))
            }
            layoutParams = LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, chipHeight).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            }
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
        }
    }

    private fun onAddFolderClicked() {
        val s = state ?: return
        val category = s.selectedCategory() ?: return
        ColorsFolderCreator.addCategoryFolderToHome(context, category)
    }

    // --- FloatingHeaderRow ---

    override fun setup(parent: FloatingHeaderView, allRows: Array<FloatingHeaderRow>, tabsHidden: Boolean) {
        parentHeader = parent
    }

    override fun getExpectedHeight(): Int = if (visibility != GONE) rowHeight else 0

    override fun shouldDraw(): Boolean = visibility != GONE

    override fun hasVisibleContent(): Boolean = visibility != GONE

    override fun setVerticalScroll(scroll: Int, isScrolledOut: Boolean) {
        // Scroll away with the list like the suggestions row (and return on scroll-up), so app
        // icons never slide underneath the pills. The color bar stays pinned for filtering.
        if (!isScrolledOut) {
            translationY = scroll.toFloat()
        }
        alpha = if (isScrolledOut) 0f else 1f
        if (visibility != GONE) {
            AlphaUpdateListener.updateVisibility(this)
        }
    }

    override fun getTypeClass(): Class<out FloatingHeaderRow> = ColorsCategoryTabRow::class.java

    override fun getFocusedChild(): View? = tabs.getChildAt(0)

    private fun dp(value: Int) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics,
    ).toInt()
}
