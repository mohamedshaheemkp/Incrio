package com.incrio.app

import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.incrio.app.data.TrackerRepository
import com.incrio.app.data.local.BoundWidgetRow
import com.incrio.app.domain.CountingMode
import com.incrio.app.poc.DotMatrixGlyphs
import com.incrio.app.poc.DoubleTapDetector
import com.incrio.app.poc.IncrioPocWidget
import com.incrio.app.poc.IncrioPocWidgetReceiver
import kotlinx.coroutines.launch

/**
 * Minimal Phase 2 harness verifying Room persistence, mode toggles, Undo, Reset,
 * and independent widget synchronization.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = TrackerRepository.getInstance(applicationContext)

        setContent {
            val boundWidgets by repository.boundWidgets.collectAsState(initial = emptyList())
            WidgetHarnessScreen(repository = repository, boundWidgets = boundWidgets)
        }
    }
}

@Composable
private fun WidgetHarnessScreen(
    repository: TrackerRepository,
    boundWidgets: List<BoundWidgetRow>
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var glanceIdsByWidgetId by remember { mutableStateOf<Map<Int, GlanceId>>(emptyMap()) }
    var statusMessage by remember { mutableStateOf("Tap Pin New Widget or manage placed widgets below.") }

    suspend fun refreshPlacedWidgets() {
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(IncrioPocWidget::class.java)
        val mapped = LinkedHashMap<Int, GlanceId>(glanceIds.size)
        glanceIds.forEach { glanceId ->
            val appWidgetId = manager.getAppWidgetId(glanceId)
            if (appWidgetId > 0) {
                mapped[appWidgetId] = glanceId
            }
        }
        glanceIdsByWidgetId = mapped
        repository.syncPlacedWidgets(mapped.keys.toList())
    }

    suspend fun updateAffectedWidgets(widgetIds: List<Int>) {
        val widget = IncrioPocWidget()
        widgetIds.forEach { wid ->
            glanceIdsByWidgetId[wid]?.let { widget.update(context, it) }
        }
    }

    LaunchedEffect(Unit) {
        refreshPlacedWidgets()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { refreshPlacedWidgets() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeWidgets = remember(glanceIdsByWidgetId, boundWidgets) {
        val byId = boundWidgets.associateBy { it.appWidgetId }
        glanceIdsByWidgetId.keys.sorted().mapNotNull { byId[it] }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0A0A0B)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Text(
                text = "INCRIO · PHASE 2 PERSISTENCE",
                color = Color(0xFF8E8E93),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "active=${activeWidgets.size} · window=${DoubleTapDetector.DEFAULT_WINDOW_MS}ms",
                color = Color(0xFF8E8E93),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val appWidgetManager = AppWidgetManager.getInstance(context)
                            if (!appWidgetManager.isRequestPinAppWidgetSupported) {
                                statusMessage = "Launcher does not support in-app pinning; add via widget picker."
                                return@launch
                            }
                            val pinned = GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                                receiver = IncrioPocWidgetReceiver::class.java,
                                preview = IncrioPocWidget()
                            )
                            statusMessage = if (pinned) {
                                "Pin request sent to launcher."
                            } else {
                                "Launcher rejected pin request; add via widget picker."
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF5F5F7),
                        contentColor = Color(0xFF0A0A0B)
                    )
                ) {
                    Text("Pin New Widget")
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            refreshPlacedWidgets()
                            statusMessage = "Synced ${glanceIdsByWidgetId.size} active widget(s)."
                        }
                    },
                    border = BorderStroke(1.dp, Color(0xFF2A2A2F))
                ) {
                    Text("Sync", color = Color(0xFFF5F5F7))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusMessage,
                color = Color(0xFF8E8E93),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (activeWidgets.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF141416),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF2A2A2F))
                ) {
                    Text(
                        text = "No Incrio widgets placed yet. Tap Pin New Widget or add one from your home screen.",
                        color = Color(0xFF8E8E93),
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(activeWidgets, key = { it.appWidgetId }) { row ->
                        WidgetManagementCard(
                            row = row,
                            onSaveLabel = { newLabel ->
                                scope.launch {
                                    val result = repository.renameTracker(row.trackerId, newLabel)
                                    updateAffectedWidgets(result.affectedWidgetIds)
                                    statusMessage = "Widget #${row.appWidgetId} renamed."
                                }
                            },
                            onToggleMode = {
                                scope.launch {
                                    val nextMode = if (row.mode == CountingMode.DAILY) {
                                        CountingMode.FREQUENCY
                                    } else {
                                        CountingMode.DAILY
                                    }
                                    val result = repository.setMode(row.trackerId, nextMode)
                                    updateAffectedWidgets(result.affectedWidgetIds)
                                    statusMessage = "Widget #${row.appWidgetId} mode set to ${nextMode.name}."
                                }
                            },
                            onToggleLabel = {
                                scope.launch {
                                    val updated = repository.toggleWidgetLabel(row.appWidgetId)
                                    if (updated != null) {
                                        updateAffectedWidgets(listOf(row.appWidgetId))
                                        statusMessage = "Widget #${row.appWidgetId} label ${if (updated.showLabel) "shown" else "hidden"}."
                                    }
                                }
                            },
                            onUndo = {
                                scope.launch {
                                    val result = repository.undo(row.trackerId)
                                    updateAffectedWidgets(result.affectedWidgetIds)
                                    statusMessage = if (result.applied) {
                                        "Widget #${row.appWidgetId} undone."
                                    } else {
                                        "Widget #${row.appWidgetId} already at 000."
                                    }
                                }
                            },
                            onReset = {
                                scope.launch {
                                    val result = repository.reset(row.trackerId)
                                    updateAffectedWidgets(result.affectedWidgetIds)
                                    statusMessage = "Widget #${row.appWidgetId} reset to 000."
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetManagementCard(
    row: BoundWidgetRow,
    onSaveLabel: (String) -> Unit,
    onToggleMode: () -> Unit,
    onToggleLabel: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit
) {
    var draftLabel by remember(row.appWidgetId, row.trackerName) { mutableStateOf(row.trackerName) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF141416),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF2A2A2F))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "WIDGET #${row.appWidgetId} · ${row.mode.name}",
                        color = Color(0xFF8E8E93),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = row.trackerName.uppercase(),
                        color = Color(0xFFF5F5F7),
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Text(
                    text = DotMatrixGlyphs.formatCounter(row.count),
                    color = Color(0xFFF5F5F7),
                    fontSize = 32.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draftLabel,
                    onValueChange = { draftLabel = it.take(16) },
                    singleLine = true,
                    label = { Text("Label") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFF5F5F7),
                        unfocusedTextColor = Color(0xFFF5F5F7),
                        focusedBorderColor = Color(0xFFF5F5F7),
                        unfocusedBorderColor = Color(0xFF2A2A2F),
                        focusedLabelColor = Color(0xFF8E8E93),
                        unfocusedLabelColor = Color(0xFF8E8E93)
                    )
                )

                OutlinedButton(
                    onClick = { onSaveLabel(draftLabel) },
                    border = BorderStroke(1.dp, Color(0xFF2A2A2F))
                ) {
                    Text("Save", color = Color(0xFFF5F5F7))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleMode,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Color(0xFF2A2A2F))
                ) {
                    Text(
                        text = if (row.mode == CountingMode.DAILY) "Mode: Daily" else "Mode: Freq",
                        color = Color(0xFFF5F5F7)
                    )
                }

                OutlinedButton(
                    onClick = onToggleLabel,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Color(0xFF2A2A2F))
                ) {
                    Text(
                        text = if (row.showLabel) "Hide Label" else "Show Label",
                        color = Color(0xFFF5F5F7)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onUndo,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Color(0xFF2A2A2F))
                ) {
                    Text("Undo", color = Color(0xFFF5F5F7))
                }

                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Color(0xFF2A2A2F))
                ) {
                    Text("Reset", color = Color(0xFFFF453A))
                }
            }
        }
    }
}
