package de.connect2x.trixnity.messenger.compose.view.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalAbsoluteTonalElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.common.HeaderBackButtonType.BACK
import de.connect2x.trixnity.messenger.compose.view.common.HeaderBackButtonType.CLOSE
import de.connect2x.trixnity.messenger.compose.view.common.modifier.focusOnFirstRender
import de.connect2x.trixnity.messenger.compose.view.common.modifier.minHeaderHeight
import de.connect2x.trixnity.messenger.compose.view.common.modifier.safeDrawingTopAndHorizontalPadding
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.theme.components
import de.connect2x.trixnity.messenger.compose.view.theme.components.SurfaceStyle
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedIconButton
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedSurface

@Composable
fun Header(
    onBack: () -> Unit,
    title: String,
    backButtonType: HeaderBackButtonType = BACK,
    additionalButtons: @Composable (() -> Unit)? = null,
) {
    Header(
        onBack,
        { Text(title.capitalize(Locale.current), style = MaterialTheme.typography.titleMedium) },
        backButtonType,
        additionalButtons,
    )
}

@Composable
internal fun HeaderSurface(style: SurfaceStyle = MaterialTheme.components.header, content: @Composable () -> Unit) {
    val localElevation = LocalAbsoluteTonalElevation.current

    CompositionLocalProvider(LocalAbsoluteTonalElevation provides 0.dp) {
        ThemedSurface(style = style, modifier = Modifier.fillMaxWidth()) {
            CompositionLocalProvider(
                LocalAbsoluteTonalElevation provides LocalAbsoluteTonalElevation.current + localElevation
            ) {
                Box(Modifier.safeDrawingTopAndHorizontalPadding()) { content() }
            }
        }
    }
}

@Composable
fun Header(
    onBack: () -> Unit,
    title: @Composable () -> Unit,
    backButtonType: HeaderBackButtonType = BACK,
    additionalButtons: @Composable (() -> Unit)? = null,
) {
    val i18n = DI.get<I18nView>()

    HeaderSurface {
        Column {
            Row(Modifier.minHeaderHeight(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (backButtonType) {
                            BACK ->
                                Tooltip({ Text(i18n.commonBack()) }) {
                                    ThemedIconButton(
                                        modifier = Modifier.focusOnFirstRender(),
                                        style = MaterialTheme.components.commonIconButton,
                                        onClick = onBack,
                                    ) {
                                        Icon(Icons.AutoMirrored.Default.ArrowBack, i18n.commonBack())
                                    }
                                }

                            CLOSE ->
                                Tooltip({ Text(i18n.commonClose()) }) {
                                    ThemedIconButton(
                                        modifier = Modifier.focusOnFirstRender(),
                                        style = MaterialTheme.components.commonIconButton,
                                        onClick = onBack,
                                    ) {
                                        Icon(Icons.Default.Close, i18n.commonClose())
                                    }
                                }
                        }
                        Spacer(Modifier.size(10.dp))
                        title()
                        if (additionalButtons != null) {
                            Spacer(Modifier.weight(1.0f, false).fillMaxWidth())
                            additionalButtons()
                        }
                    }
                }
            }
            HorizontalDivider(Modifier.fillMaxWidth().width(1.dp))
        }
    }
}

enum class HeaderBackButtonType {
    CLOSE,
    BACK,
}
