package com.incrio.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.incrio.app.R
import com.incrio.app.data.prefs.ContrastPreference
import com.incrio.app.data.prefs.ThemePreference
import com.incrio.app.ui.components.IncrioCard
import com.incrio.app.ui.components.IncrioCircleIconButton
import com.incrio.app.ui.components.IncrioDotMatrixCounter
import com.incrio.app.ui.components.IncrioGroupDivider
import com.incrio.app.ui.components.IncrioGroupedCard
import com.incrio.app.ui.components.IncrioInfoRow
import com.incrio.app.ui.components.IncrioSegmentedControl
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors

@Composable
internal fun AppearanceSettingsScreen(
    themePreference: ThemePreference,
    contrastPreference: ContrastPreference,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectContrast: (ContrastPreference) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalIncrioColors.current
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = Layout.Size.readingMax)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Layout.Grid.compactMargin)
                .padding(bottom = bottomInsets.calculateBottomPadding() + Layout.Space.xl)
        ) {
            Spacer(modifier = Modifier.height(Layout.Space.xs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Layout.Space.xs)
            ) {
                IncrioCircleIconButton(
                    iconRes = R.drawable.ic_arrow_back,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(Layout.Space.md))

            IncrioCard(
                modifier = Modifier.fillMaxWidth(),
                padding = Layout.Space.lg
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Morning Walk",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "LIVE PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = colors.textTertiary
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        IncrioDotMatrixCounter(
                            count = 24,
                            dotColor = colors.textPrimary,
                            maxHeight = 36.dp,
                            minPitch = 3.dp,
                            contentAlignment = Alignment.CenterEnd
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Layout.Space.xl))

            SectionHeader("Theme")
            Spacer(modifier = Modifier.height(Layout.Space.xs))
            IncrioSegmentedControl(
                options = listOf(
                    ThemePreference.SYSTEM to "System",
                    ThemePreference.LIGHT to "Light",
                    ThemePreference.DARK to "Dark"
                ),
                selected = themePreference,
                onSelect = onSelectTheme
            )

            Spacer(modifier = Modifier.height(Layout.Space.xl))

            SectionHeader("Contrast")
            Spacer(modifier = Modifier.height(Layout.Space.xs))
            IncrioSegmentedControl(
                options = listOf(
                    ContrastPreference.SYSTEM to "System",
                    ContrastPreference.STANDARD to "Standard",
                    ContrastPreference.INCREASED to "High"
                ),
                selected = contrastPreference,
                onSelect = onSelectContrast
            )
            if (Build.VERSION.SDK_INT < 34) {
                Spacer(modifier = Modifier.height(Layout.Space.xs))
                Text(
                    text = "System uses Standard contrast on this Android version.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(start = Layout.Space.xs)
                )
            }

            Spacer(modifier = Modifier.height(Layout.Space.xl))

            SectionHeader("About Incrio")
            Spacer(modifier = Modifier.height(Layout.Space.xs))
            IncrioGroupedCard(modifier = Modifier.fillMaxWidth()) {
                IncrioInfoRow(label = "Storage", value = "100% offline · Local")
                IncrioGroupDivider()
                IncrioInfoRow(label = "Permissions", value = "Zero internet access")
                IncrioGroupDivider()
                IncrioInfoRow(label = "Motion", value = "Follows system scale")
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    val colors = LocalIncrioColors.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = colors.textTertiary,
        modifier = Modifier.padding(start = Layout.Space.xs)
    )
}
