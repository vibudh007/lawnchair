package app.lawnchair.allapps.colors

/**
 * An all-apps header row, such as suggestions, that hides while the Colors layout is filtering.
 */
interface ColorsAwareHeaderRow {
    /** Re-evaluates visibility after the Colors filter changed. */
    fun onColorsFilterChanged()
}
