package app.tid.ui

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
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

// ---------- Icons not in material-icons-core ----------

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

    /** « (Material "keyboard_double_arrow_left"). */
    val DoubleLeft: ImageVector = svg(
        "DoubleLeft",
        "M17.59,18l1.41,-1.41L14.83,12l4.58,-4.59L17.59,6l-6,6L17.59,18z",
        "M11,18l1.41,-1.41L7.83,12l4.58,-4.59L11,6l-6,6L11,18z",
    )

    /** » (Material "keyboard_double_arrow_right"). */
    val DoubleRight: ImageVector = svg(
        "DoubleRight",
        "M6.41,6L5,7.41L9.58,12L5,16.59L6.41,18l6,-6L6.41,6z",
        "M13,6l-1.41,1.41L16.17,12l-4.58,4.59L13,18l6,-6L13,6z",
    )

    private fun svg(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { addPath(addPathNodes(it), fill = SolidColor(Color.Black)) }
        }.build()
}

// ---------- Page ----------

/**
 * Full-screen page with a standard top bar (← back + title). The phone's back gesture does the same.
 * [action] is the big round confirm button, centered at the bottom (stays above the keyboard).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = actions,
            )
        },
        bottomBar = {
            if (action != null) {
                Box(
                    Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) { action() }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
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
    size: Dp = 72.dp,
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

/** Green ✓ used as save/done. */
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

/** Current time truncated to the minute, ticking live. */
@Composable
fun liveNow(): LocalDateTime = TimeRules.toLocal(TimeRules.truncate(rememberNowMinute().value))

// ---------- Inputs ----------

/**
 * Time selector:  «  ‹  10:07  ›  »  ⟲
 * « / » = ±1 hour (plain offset). ‹ / › = ±granularity, snapping to the grid (10:07 -> 10:00 -> 09:45).
 * Tap the time for a clock dialog. ⟲ (only when [onReset] is given) returns to live "now".
 * [max] is a function so "now" is evaluated when a button is pressed, not when the page opened.
 */
@Composable
fun TimeSelector(
    label: String,
    value: LocalDateTime,
    onChange: (LocalDateTime) -> Unit,
    granularity: Int,
    min: LocalDateTime? = null,
    max: () -> LocalDateTime? = { null },
    isLive: Boolean = false,
    onReset: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    fun set(t: LocalDateTime) {
        var x = t
        val upper = max()
        if (upper != null && x > upper) x = upper
        if (min != null && x < min) x = min
        onChange(x)
    }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(
            Modifier.padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            StepButton(onClick = { set(value.minusHours(1)) }) {
                Icon(DeckIcons.DoubleLeft, stringResource(R.string.hour_earlier))
            }
            StepButton(onClick = { set(TimeRules.snapDown(value, granularity)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.step_earlier, granularity))
            }
            Box(
                Modifier
                    .weight(1f)
                    .clickable {
                        TimePickerDialog(context, { _, h, m -> set(value.withHour(h).withMinute(m)) },
                            value.hour, value.minute, true).show()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(value.format(TimeRules.HM), style = MaterialTheme.typography.headlineMedium)
                // Another day ("Yesterday", "27/11") floats above the time without taking layout space,
                // so the buttons stay centred on the digits.
                val prefix = dayPrefix(value).trim()
                if (prefix.isNotEmpty()) {
                    Text(
                        prefix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.TopCenter).offset(y = (-12).dp),
                    )
                }
            }
            StepButton(onClick = { set(TimeRules.snapUp(value, granularity)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.step_later, granularity))
            }
            StepButton(onClick = { set(value.plusHours(1)) }) {
                Icon(DeckIcons.DoubleRight, stringResource(R.string.hour_later))
            }
            if (onReset != null) {
                StepButton(onClick = onReset, enabled = !isLive) {
                    Icon(Icons.Filled.Refresh, stringResource(R.string.reset_now))
                }
            }
        }
    }
}

/** Grey round button used in the time selector (same grey as a disabled start button). */
@Composable
private fun StepButton(onClick: () -> Unit, enabled: Boolean = true, content: @Composable () -> Unit) =
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            disabledContentColor = MaterialTheme.colorScheme.outline,
        ),
        content = content,
    )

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
