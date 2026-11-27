package gr.apolytikia.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import gr.apolytikia.R
import gr.apolytikia.domain.GreekDates
import gr.apolytikia.domain.GreekHyphenation
import gr.apolytikia.domain.Hymn
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs

/** Minimum horizontal drag, in px, that counts as a swipe to another day. */
private const val SWIPE_THRESHOLD_PX = 120f

/**
 * One day's hymns: main hymn first, the rest behind a button. Shared by Σήμερα and Ημερολόγιο.
 * With [onSwipe], a horizontal swipe asks for another day: finger to the left → +1 (next day),
 * to the right → -1 (previous day).
 */
@Composable
fun DayContent(state: DayState, modifier: Modifier = Modifier, onSwipe: ((Int) -> Unit)? = null) {
    val swipe = if (onSwipe == null) Modifier else Modifier.pointerInput(onSwipe) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = { if (abs(total) > SWIPE_THRESHOLD_PX) onSwipe(if (total < 0) 1 else -1) },
            onHorizontalDrag = { _, dx -> total += dx },
        )
    }
    when (state) {
        DayState.Loading -> Message(stringResource(R.string.loading), modifier)
        is DayState.NoDataForYear -> DayColumn(state.date, modifier.then(swipe)) {
            Text(stringResource(R.string.no_data_for_year, state.date.year),
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth())
        }
        is DayState.Loaded -> DayColumn(state.date, modifier.then(swipe), feast = state.feast) {
            if (state.hymns.isEmpty()) {
                Text(stringResource(R.string.no_hymn_for_day),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic),
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            } else {
                Hymns(state.date, state.hymns)
            }
            if (state.provisional) {
                Text(stringResource(R.string.provisional_year, state.date.year - 1),
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
            }
        }
    }
}

/**
 * Date, ornament and the page frame. Sundays get a red date; a great feast ([feast] = its name)
 * gets a festal banner with the feast's name, a red date and a stronger, tinted frame.
 */
@Composable
private fun DayColumn(
    date: LocalDate,
    modifier: Modifier,
    feast: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val festal = feast != null
    val redLetter = festal || date.dayOfWeek == DayOfWeek.SUNDAY
    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                GreekDates.long(date).uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.12.em),
                fontWeight = if (redLetter) FontWeight.Bold else FontWeight.Normal,
                color = if (redLetter) colors.primary else colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (festal) {
                Ornament(Modifier.padding(top = 10.dp))
                Text(
                    feast!!,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
                    color = colors.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
                Ornament(Modifier.padding(bottom = 14.dp))
            } else {
                Ornament(Modifier.padding(top = 8.dp, bottom = 12.dp))
            }
            // A page-like card with a thin double rule, as in printed Menaia; stronger and tinted on feasts.
            val rule = if (festal) colors.primary else colors.outlineVariant
            val shape = RoundedCornerShape(18.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (festal) Modifier.background(colors.primaryContainer.copy(alpha = 0.35f), shape) else Modifier)
                    .border(if (festal) 2.dp else 1.dp, rule, shape)
                    .padding(4.dp)
                    .border(if (festal) 1.dp else 0.5.dp, rule, RoundedCornerShape(15.dp))
                    .padding(horizontal = 18.dp, vertical = 22.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ColumnScope.Hymns(date: LocalDate, hymns: List<Hymn>) {
    var expanded by rememberSaveable(date) { mutableStateOf(false) }
    val rest = hymns.drop(1)
    SelectionContainer {
        Column {
            HymnBlock(hymns.first())
            if (rest.isNotEmpty()) {
                AnimatedVisibility(expanded) {
                    Column {
                        rest.forEach { hymn ->
                            Ornament(Modifier.padding(vertical = 22.dp), width = 120.dp)
                            HymnBlock(hymn)
                        }
                    }
                }
            }
        }
    }
    if (rest.isNotEmpty()) {
        Spacer(Modifier.height(22.dp))
        OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(
                if (expanded) stringResource(R.string.fewer_hymns)
                else pluralStringResource(R.plurals.more_hymns, rest.size, rest.size),
            )
        }
    }
}

@Composable
private fun HymnBlock(hymn: Hymn) {
    // Justified text with our own Greek hyphenation: Android does not hyphenate polytonic
    // words, so without it justified lines stretched their spaces into visible gaps.
    val body = GreekHyphenation.hyphenate(hymn.text)
    val primary = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            hymn.name,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif, lineHeight = 30.sp),
            textAlign = TextAlign.Center,
        )
        if (hymn.toneLine.isNotEmpty()) {
            Text(
                hymn.toneLine,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic),
                color = primary,
                textAlign = TextAlign.Center,
            )
        }
        // Red, enlarged initial, as the books print it.
        val text = buildAnnotatedString {
            withStyle(SpanStyle(color = primary, fontSize = 1.75.em, fontWeight = FontWeight.SemiBold)) {
                append(body.take(1))
            }
            append(body.drop(1))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = FontFamily.Serif,
                fontSize = 19.sp,
                lineHeight = 31.sp,
                textAlign = TextAlign.Justify,
                hyphens = Hyphens.Auto,
                lineBreak = LineBreak.Paragraph,
                localeList = LocaleList("el"),
            ),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}

@Composable
private fun Message(text: String, modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}
