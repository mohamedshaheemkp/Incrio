package com.incrio.app.ui.screens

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.incrio.app.R
import com.incrio.app.ui.components.IncrioCircleIconButton
import com.incrio.app.ui.components.IncrioErrorMessage
import com.incrio.app.ui.components.IncrioGroupDivider
import com.incrio.app.ui.components.IncrioGroupedCard
import com.incrio.app.ui.components.IncrioPrimaryButton
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors

@Composable
internal fun PinHelpScreen(
    pinSupported: Boolean,
    onBack: () -> Unit,
    onRequestPin: () -> Unit
) {
    val colors = LocalIncrioColors.current
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues()
    val steps = listOf(
        "Touch and hold an empty area on your home screen.",
        "Open Widgets and find Incrio.",
        "Drag the widget onto your home screen.",
        "Double-tap the widget quickly to count once."
    )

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
                    text = "Add a widget",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(Layout.Space.md))

            if (!pinSupported) {
                IncrioErrorMessage(
                    message = "This launcher doesn’t support in-app pinning. Follow the steps below to add Incrio manually.",
                    modifier = Modifier.padding(horizontal = Layout.Space.xs)
                )
                Spacer(modifier = Modifier.height(Layout.Space.md))
            }

            IncrioGroupedCard(modifier = Modifier.fillMaxWidth()) {
                steps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Layout.Space.lg, vertical = Layout.Space.md),
                        horizontalArrangement = Arrangement.spacedBy(Layout.Space.sm),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textTertiary
                        )
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (index < steps.lastIndex) {
                        IncrioGroupDivider()
                    }
                }
            }

            if (pinSupported) {
                Spacer(modifier = Modifier.height(Layout.Space.xl))
                IncrioPrimaryButton(
                    text = "Pin widget",
                    leadingIconRes = R.drawable.ic_add,
                    onClick = onRequestPin,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
