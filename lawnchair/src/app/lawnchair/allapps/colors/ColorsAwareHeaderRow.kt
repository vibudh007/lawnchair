package app.lawnchair.allapps.colors

/**
 * Implemented by all-apps header rows that should step aside while the Colors layout is
 * filtering (a category tab or a color is selected), such as the suggested-apps row and its
 * divider: inside a filtered view they would be unrelated noise.
 */
interface ColorsAwareHeaderRow {
    /** Re-evaluates visibility after the Colors filter changed. */
    fun onColorsFilterChanged()
}
