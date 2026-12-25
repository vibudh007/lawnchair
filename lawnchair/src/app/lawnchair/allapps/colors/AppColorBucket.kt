package app.lawnchair.allapps.colors

import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.core.graphics.ColorUtils
import com.android.launcher3.R
import com.android.launcher3.model.data.AppInfo

/**
 * Coarse color groups used by the Colors drawer layout to filter apps by the main color of their icon.
 *
 * The icon color comes from [com.android.launcher3.icons.BitmapInfo.color], which Launcher3 already
 * extracts for every icon, so no extra bitmap work is done here.
 */
enum class AppColorBucket(@ColorInt val swatch: Int, @StringRes val label: Int) {
    RED(0xFFE5484D.toInt(), R.string.colors_drawer_color_red),
    ORANGE(0xFFF07A2B.toInt(), R.string.colors_drawer_color_orange),
    YELLOW(0xFFF2C230.toInt(), R.string.colors_drawer_color_yellow),
    GREEN(0xFF3DAA5C.toInt(), R.string.colors_drawer_color_green),
    BLUE(0xFF3D7FE0.toInt(), R.string.colors_drawer_color_blue),
    PURPLE(0xFF9B5DE5.toInt(), R.string.colors_drawer_color_purple),
    NEUTRAL(0xFF9AA0A6.toInt(), R.string.colors_drawer_color_neutral),
    ;

    /** The swatch nudged towards the theme [accent] so the dots sit comfortably in the palette. */
    @ColorInt
    fun themed(@ColorInt accent: Int): Int = ColorUtils.blendARGB(swatch, accent, 0.18f)

    companion object {
        private const val MIN_SATURATION = 0.22f
        private const val MIN_VALUE = 0.22f

        fun of(@ColorInt color: Int): AppColorBucket {
            if (Color.alpha(color) < 0x40) return NEUTRAL
            val hsv = FloatArray(3)
            Color.colorToHSV(color, hsv)
            val (hue, saturation, value) = hsv
            if (saturation < MIN_SATURATION || value < MIN_VALUE) return NEUTRAL
            return when {
                hue < 15f || hue >= 335f -> RED
                hue < 42f -> ORANGE
                hue < 70f -> YELLOW
                hue < 165f -> GREEN
                hue < 255f -> BLUE
                else -> PURPLE
            }
        }

        fun of(app: AppInfo): AppColorBucket = of(app.bitmap.color)
    }
}
