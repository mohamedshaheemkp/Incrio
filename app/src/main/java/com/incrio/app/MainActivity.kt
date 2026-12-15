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
import com.incrio.app.poc.DotMatrixGlyphs
import com.incrio.app.poc.DoubleTapDetector
import com.incrio.app.poc.IncrioPocWidget
import com.incrio.app.poc.IncrioPocWidgetReceiver
import com.incrio.app.poc.PocCounterStore
import com.incrio.app.poc.WidgetInstanceState
import kotlinx.coroutines.launch

/**
 * Minimal Phase 1 PoC harness for pinning and managing independent widget instances.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = PocCounterStore.getInstance(applicationContext)

        setContent {
            val widgetsById by store.widgetsState.collectAsState()
            PocHarnessScreen(store = store, widgetsById = widgetsById)
        }
    }
}

@Composable
private fun PocHarnessScreen(
    store: PocCounterStore,
    widgetsById: Map<Int, WidgetInstanceState>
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
        store.syncPlacedWidgets(mapped.keys.toList())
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

    val activeWidgets = remember(glanceIdsByWidgetId, widgetsById) {
        glanceIdsByWidgetId.keys.sorted().map { id ->
            widgetsById[id] ?: WidgetInstanceState(appWidgetId = id)
        }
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
                text = "INCRIO · PHASE 1 MULTI-WIDGET POC",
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
                    items(activeWidgets, key = { it.appWidgetId }) { widgetState ->
                        val glanceId = glanceIdsByWidgetId[widgetState.appWidgetId]
                        WidgetManagementCard(
                            state = widgetState,
                            onSaveLabel = { newLabel ->
                                scope.launch {
                                    val updated = store.updateLabel(widgetState.appWidgetId, newLabel)
                                    if (glanceId != null) {
                                        IncrioPocWidget().update(context, glanceId)
                                    }
                                    statusMessage = "Widget #${widgetState.appWidgetId} label set to ${updated.label}."
                                }
                            },
                            onToggleLabel = {
                                scope.launch {
                                    val updated = store.toggleLabel(widgetState.appWidgetId)
                                    if (glanceId != null) {
                                        IncrioPocWidget().update(context, glanceId)
                                    }
                                    statusMessage = "Widget #${widgetState.appWidgetId} label ${if (updated.showLabel) "shown" else "hidden"}."
                                }
                            },
                            onReset = {
                                scope.launch {
                                    store.resetCount(widgetState.appWidgetId)
                                    if (glanceId != null) {
                                        IncrioPocWidget().update(context, glanceId)
                                    }
                                    statusMessage = "Widget #${widgetState.appWidgetId} reset to 000."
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
    state: WidgetInstanceState,
    onSaveLabel: (String) -> Unit,
    onToggleLabel: () -> Unit,
    onReset: () -> Unit
) {
    var draftLabel by remember(state.appWidgetId, state.label) { mutableStateOf(state.label) }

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
                        text = "WIDGET #${state.appWidgetId}",
                        color = Color(0xFF8E8E93),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = state.label.uppercase(),
                        color = Color(0xFFF5F5F7),
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Text(
                    text = DotMatrixGlyphs.formatCounter(state.count),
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
                    onClick = onToggleLabel,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Color(0xFF2A2A2F))
                ) {
                    Text(
                        text = if (state.showLabel) "Hide Label" else "Show Label",
                        color = Color(0xFFF5F5F7)
                    )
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
