package app.tid.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.tid.R
import app.tid.data.Customer
import app.tid.domain.TimeRules
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Tape-deck icons not in material-icons-core ----------

object DeckIcons {
    val Stop: ImageVector = ImageVector.Builder("Stop", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 6f); horizontalLineTo(18f); verticalLineTo(18f); horizontalLineTo(6f); close()
        }
    }.build()

    val SkipNext: ImageVector = ImageVector.Builder("SkipNext", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 18f); lineTo(14.5f, 12f); lineTo(6f, 6f); close()
            moveTo(16f, 6f); verticalLineTo(18f); horizontalLineTo(18f); verticalLineTo(6f); close()
        }
    }.build()
}

// ---------- Buttons ----------

/** Big round icon button. Icons only; [description] is read by screen readers. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    container: Color,
    modifier: Modifier = Modifier,
    content: Color = Color.White,
    size: Dp = 56.dp,
    enabled: Boolean = true,
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = modifier.size(size),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.outline,
        ),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(size * 0.55f))
    }
}

/** Grey ✕ used as cancel/close in all dialogs. */
@Composable
fun CancelButton(onClick: () -> Unit, description: String = stringResource(R.string.cancel)) =
    RoundIconButton(
        icon = Icons.Filled.Close,
        description = description,
        onClick = onClick,
        container = MaterialTheme.colorScheme.surfaceVariant,
        content = MaterialTheme.colorScheme.onSurfaceVariant,
    )

/** Green ✓ used as save/done in dialogs. */
@Composable
fun SaveButton(onClick: () -> Unit, enabled: Boolean = true, description: String = stringResource(R.string.save)) =
    RoundIconButton(Icons.Filled.Check, description, onClick, TidColors.Go, enabled = enabled)

// ---------- Formatting ----------

/** The UI language's locale (follows the per-app language setting). */
@Composable
fun uiLocale(): Locale = LocalConfiguration.current.locales[0]

/** 105 minutes -> "1,75 t" (Danish) / "1.75 h" (English). */
@Composable
fun hoursText(minutes: Int): String = stringResource(R.string.hours_unit, TimeRules.formatHours(minutes, uiLocale()))

@Composable
fun dayPrefix(time: LocalDateTime): String {
    val today = LocalDate.now()
    return when (time.toLocalDate()) {
        today -> ""
        today.minusDays(1) -> stringResource(R.string.yesterday) + " "
        else -> time.format(DateTimeFormatter.ofPattern("d/M")) + " "
    }
}

/** Current time, updated on each whole minute. */
@Composable
fun rememberNowMinute(): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        value = System.currentTimeMillis()
        delay(60_000 - value % 60_000 + 50)
    }
}

// ---------- Inputs ----------

/**
 * Time picker: tap the time for a clock dialog, or use the step buttons.
 * ±granularity snaps to the grid (10:07 -> 10:00 -> 09:45); ±1h is a plain offset.
 */
@Composable
fun TimeSelector(
    label: String,
    value: LocalDateTime,
    onChange: (LocalDateTime) -> Unit,
    granularity: Int,
    min: LocalDateTime? = null,
    max: LocalDateTime? = null,
    showNow: Boolean = true,
) {
    val context = LocalContext.current
    fun set(t: LocalDateTime) {
        var x = t
        if (min != null && x < min) x = min
        if (max != null && x > max) x = max
        onChange(x)
    }
    val compact = PaddingValues(horizontal = 8.dp)
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                TimePickerDialog(context, { _, h, m -> set(value.withHour(h).withMinute(m)) }, value.hour, value.minute, true).show()
            }) {
                Text(dayPrefix(value) + value.format(TimeRules.HM), style = MaterialTheme.typography.headlineMedium)
            }
            if (showNow) TextButton(onClick = { set(TimeRules.nowMinute()) }) { Text(stringResource(R.string.now)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { set(value.minusHours(1)) }, contentPadding = compact) { Text("−1h") }
            OutlinedButton(onClick = { set(TimeRules.snapDown(value, granularity)) }, contentPadding = compact) { Text("−${granularity}m") }
            OutlinedButton(onClick = { set(TimeRules.snapUp(value, granularity)) }, contentPadding = compact) { Text("+${granularity}m") }
            OutlinedButton(onClick = { set(value.plusHours(1)) }, contentPadding = compact) { Text("+1h") }
        }
    }
}

/** Free-text customer name with recent/matching customers as chips. New names are allowed. */
@Composable
fun CustomerField(value: String, onChange: (String) -> Unit, customers: List<Customer>) {
    val query = value.trim()
    val exact = customers.any { it.name.equals(query, ignoreCase = true) }
    val suggestions = customers
        .filter { query.isEmpty() || it.name.contains(query, ignoreCase = true) }
        .filterNot { it.name.equals(query, ignoreCase = true) }
        .take(8)
    Column {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(stringResource(R.string.customer)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (suggestions.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                suggestions.forEach { c -> SuggestionChip(onClick = { onChange(c.name) }, label = { Text(c.name) }) }
            }
        }
        if (query.isNotEmpty() && !exact) {
            Text(stringResource(R.string.new_customer, query), style = MaterialTheme.typography.bodySmall)
        }
    }
}
