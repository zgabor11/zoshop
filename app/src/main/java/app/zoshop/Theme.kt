package app.zoshop

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val LocalDark = staticCompositionLocalOf { false }
private val LocalSectionColors = staticCompositionLocalOf { emptyMap<Section, Int>() }

/** A polcsorokhoz választható színek: név, világos témán, sötét témán. */
val palette = listOf(
    Triple("Piros", 0xFFC62828, 0xFFFF8A80),
    Triple("Narancs", 0xFFB25000, 0xFFFFB74D),
    Triple("Barna", 0xFF8D5524, 0xFFD7A77A),
    Triple("Sárga", 0xFF7B6000, 0xFFE6C65C),
    Triple("Zöld", 0xFF2E7D32, 0xFF81C784),
    Triple("Türkiz", 0xFF00798A, 0xFF6FDBEA),
    Triple("Kék", 0xFF1565C0, 0xFF82B1FF),
    Triple("Lila", 0xFF6A1B9A, 0xFFCE93D8),
    Triple("Rózsaszín", 0xFFAD1457, 0xFFF48FB1),
    Triple("Szürke", 0xFF546E7A, 0xFFB0BEC5),
)

private val defaults = mapOf(
    Section.PRODUCE to 4, Section.BAKERY to 2, Section.DAIRY to 6, Section.MEAT to 0, Section.PANTRY to 3,
    Section.FROZEN to 5, Section.DRINKS to 7, Section.HOUSEHOLD to 9, Section.OTHER to 8,
)

fun colorIndex(section: Section, chosen: Map<Section, Int>): Int = (chosen[section] ?: defaults.getValue(section)).coerceIn(palette.indices)

fun swatch(section: Section, chosen: Map<Section, Int>): Pair<Long, Long> = palette[colorIndex(section, chosen)].let { it.second to it.third }

@Composable
fun KosarTheme(
    isDark: Boolean = isSystemInDarkTheme(),
    accent: Accent = Accent.GREEN,
    sections: Map<Section, Int> = emptyMap(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = if (accent == Accent.WALLPAPER && Build.VERSION.SDK_INT >= 31) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        val main = Color(if (isDark) accent.dark else accent.light)
        val base = if (isDark) Color(0xFF111214) else Color(0xFFFAFAFA)
        fun tint(amount: Float) = main.copy(alpha = amount).compositeOver(base)
        val text = if (isDark) Color(0xFFE6E6E8) else Color(0xFF1A1B1E)
        (if (isDark) darkColorScheme() else lightColorScheme()).copy(
            primary = main, onPrimary = if (isDark) Color(0xFF101114) else Color.White,
            primaryContainer = tint(if (isDark) 0.30f else 0.18f), onPrimaryContainer = text,
            secondaryContainer = tint(if (isDark) 0.24f else 0.14f), onSecondaryContainer = text,
            background = tint(0.03f), surface = tint(0.03f), surfaceVariant = tint(0.10f),
            surfaceContainerLow = tint(0.05f), surfaceContainer = tint(if (isDark) 0.09f else 0.07f),
            surfaceContainerHigh = tint(if (isDark) 0.12f else 0.09f), surfaceContainerHighest = tint(if (isDark) 0.15f else 0.11f),
        )
    }
    CompositionLocalProvider(LocalDark provides isDark, LocalSectionColors provides sections) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
fun Section.color(): Color = swatch(this, LocalSectionColors.current).let { Color(if (LocalDark.current) it.second else it.first) }

@Composable
fun tagColor(tag: String): Color {
    val d = LocalDark.current
    return Color(
        when (tag) {
            "Apa" -> if (d) 0xFF82B1FF else 0xFF1565C0
            "Anya" -> if (d) 0xFFF48FB1 else 0xFFAD1457
            else -> if (d) 0xFFFFB74D else 0xFFB25000
        },
    )
}

/** Koppintható színkorongok, 48 dp-s érintési felülettel. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Swatches(colors: List<Pair<Long, Long>>, selected: Int, names: List<String>, pick: (Int) -> Unit) {
    val d = LocalDark.current
    FlowRow {
        colors.forEachIndexed { i, c ->
            Box(
                Modifier.size(48.dp).selectable(selected = i == selected, role = Role.RadioButton) { pick(i) }.semantics { contentDescription = names[i] },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(if (i == selected) 40.dp else 32.dp).background(Color(if (d) c.second else c.first), CircleShape)
                        .then(if (i == selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
                )
            }
        }
    }
}

/** Választógomb: a kiválasztott telt színű és pipás, hogy egy pillantásra látszódjon. */
@Composable
internal fun Choice(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = label,
        leadingIcon = if (selected) {
            { Icon(Icons.Default.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}
