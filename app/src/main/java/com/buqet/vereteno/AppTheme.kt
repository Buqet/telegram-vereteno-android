package com.buqet.vereteno

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

/** Фон и палитра меняются вместе. focusY: вертикальное смещение обрезки, -1 верх, 1 низ. */
enum class AppTheme(
    val title: String,
    @DrawableRes val image: Int,
    val focusY: Float,
    val accent: Color,
    val buttonStart: Color,
    val buttonEnd: Color,
    val background: Color,
    val card: Color,
    val muted: Color,
) {
    Sakura("Сакура", R.drawable.bg_sakura, 0.33f, Color(0xFF9B6CF5), Color(0xFF6F48C9), Color(0xFF432A80), Color(0xFF090713), Color(0xFF121020), Color(0xFF8580A8)),
    Tiger("Тигр", R.drawable.bg_tiger, 0.2f, Color(0xFFF08A45), Color(0xFFB85A24), Color(0xFF6E3315), Color(0xFF0E0907), Color(0xFF1B120E), Color(0xFFA98D7D)),
    Raven("Ворон", R.drawable.bg_raven, 0.3f, Color(0xFFEF4D5E), Color(0xFFB02537), Color(0xFF64121F), Color(0xFF0E0609), Color(0xFF1B0D12), Color(0xFFA87E87)),
    Angel("Ангел", R.drawable.bg_angel, 0.0f, Color(0xFFC9BDEB), Color(0xFF7A6E9E), Color(0xFF4A4266), Color(0xFF0D0B14), Color(0xFF191622), Color(0xFF9D98AE)),
    Slime("Слизь", R.drawable.bg_slime, 0.38f, Color(0xFFAAA8CC), Color(0xFF55536F), Color(0xFF302F42), Color(0xFF07070B), Color(0xFF121219), Color(0xFF8B8A9C)),
    Cat("Кошка", R.drawable.bg_cat, 0.25f, Color(0xFF7FE39B), Color(0xFF2F9E5B), Color(0xFF175C35), Color(0xFF06110B), Color(0xFF0D1D13), Color(0xFF8FB69B)),
    NewYear("Новый год", R.drawable.bg_newyear, 0.12f, Color(0xFF8EC5FF), Color(0xFF2F6FDE), Color(0xFF173B7A), Color(0xFF050A1E), Color(0xFF0B142F), Color(0xFF9DB4D8)),
}
