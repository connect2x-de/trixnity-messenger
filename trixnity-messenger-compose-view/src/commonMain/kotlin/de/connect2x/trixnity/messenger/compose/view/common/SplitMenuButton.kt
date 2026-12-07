package de.connect2x.trixnity.messenger.compose.view.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.SplitButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.buttonPointerModifier
import de.connect2x.trixnity.messenger.compose.view.theme.components
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedExposedDropdownMenu

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SplitMenuButton(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    menuContentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    menuEnabled: Boolean = enabled,
    compact: Boolean = false,
    icon: @Composable () -> Unit,
    content: @Composable RowScope.() -> Unit,
    menuContent: @Composable ColumnScope.() -> Unit,
) {
    val style = MaterialTheme.components.primaryButton
    val colors = style.colors.copy(disabledContentColor = Color.Black)
    val rotation by animateFloatAsState(if (expanded) 180f else 0f)
    val leadingInteractions = remember { MutableInteractionSource() }
    val trailingInteractions = remember { MutableInteractionSource() }
    val leadingFocused by leadingInteractions.collectIsFocusedAsState()
    val trailingFocused by trailingInteractions.collectIsFocusedAsState()
    ExposedDropdownMenuBox(expanded, onExpandedChange, modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = onClick,
                    enabled = enabled,
                    modifier = Modifier.buttonPointerModifier(enabled),
                    shapes =
                        SplitButtonShapes(
                            shape =
                                SplitButtonDefaults.leadingButtonShapesFor(SplitButtonDefaults.SmallContainerHeight)
                                    .shape,
                            pressedShape = null,
                            checkedShape = null,
                        ),
                    colors = colors,
                    border = style.border(enabled, leadingFocused),
                    interactionSource = leadingInteractions,
                ) {
                    icon()
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    onClick = { onExpandedChange(!expanded) },
                    enabled = menuEnabled,
                    modifier =
                        (if (compact) Modifier.width(40.dp) else Modifier)
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = false)
                            .buttonPointerModifier(menuEnabled)
                            .semantics { contentDescription = menuContentDescription },
                    shapes =
                        SplitButtonShapes(
                            shape =
                                SplitButtonDefaults.trailingButtonShapesFor(SplitButtonDefaults.SmallContainerHeight)
                                    .shape,
                            pressedShape = null,
                            checkedShape = null,
                        ),
                    colors = colors,
                    border = style.border(menuEnabled, trailingFocused),
                    contentPadding =
                        if (compact) PaddingValues(horizontal = 8.dp)
                        else SplitButtonDefaults.SmallTrailingButtonContentPadding,
                    interactionSource = trailingInteractions,
                ) {
                    content()
                    if (!compact) Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Icon(Icons.Default.ArrowDropDown, null, Modifier.rotate(rotation))
                }
            },
        )
        ThemedExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            matchAnchorWidth = false,
            content = menuContent,
        )
    }
}
