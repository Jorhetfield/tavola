package com.tavola.core.designsystem.shopping

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tavola.core.designsystem.preview.TavolaPreviews
import com.tavola.core.designsystem.theme.TavolaTheme

private val TileMinHeight = 96.dp
private val IconSize = 44.dp
private val BadgeSize = 18.dp
private val BadgePadding = 2.dp
private const val PRESSED_SCALE = 0.94f
private const val MUTED_CONTENT_ALPHA = 0.7f

/**
 * A product of the shopping list as a tile: its picture ([icon], drawn in a square of a fixed size), the [name] under it and, when
 * there is one, the [quantity] ("2 kg") as a small pill on the corner of the picture. A tap is [onClick] and a long press is
 * [onLongClick] (with a buzz); the tile shrinks a little while pressed. A [muted] tile is calmer (a lower surface and softer
 * content), for what is not on the list but can be added again. A [selected] tile is tinted and carries a check mark, for a product
 * that is already on the list when the tiles are there to be added.
 *
 * The picture is a slot so this module does not need to know where images come from: the caller draws an image, or an [Icon] on a
 * tinted circle for a product that has none.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TavolaProductTile(
    name: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    quantity: String? = null,
    muted: Boolean = false,
    selected: Boolean = false,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    icon: @Composable () -> Unit,
) {
    val spacing = TavolaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, motion.fastSpatialSpec(), label = "productTileScale")
    val container by animateColorAsState(
        when {
            selected -> scheme.primaryContainer
            muted -> scheme.surfaceContainerLow
            else -> scheme.surfaceContainerHigh
        },
        motion.defaultEffectsSpec(),
        label = "productTileContainer",
    )
    val contentAlpha = if (muted) MUTED_CONTENT_ALPHA else 1f
    val isSelected = selected

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                // Only said when it is so: the tiles of the list are not a choice, so they never announce "not selected".
                if (isSelected) this.selected = true
            }
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick?.let { longClick ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        longClick()
                    }
                },
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.medium,
        color = container,
        contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = TileMinHeight)
                .padding(horizontal = spacing.xs, vertical = spacing.sm)
                .graphicsLayer { alpha = contentAlpha },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Box(modifier = Modifier.size(IconSize), contentAlignment = Alignment.Center) {
                icon()
                if (quantity != null) QuantityPill(quantity, modifier = Modifier.align(Alignment.TopEnd))
                if (selected) SelectedBadge(modifier = Modifier.align(Alignment.TopEnd))
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The check mark of a selected tile, on the corner of the picture where the quantity would be. */
@Composable
private fun SelectedBadge(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = null,
        tint = scheme.onPrimary,
        modifier = modifier
            .size(BadgeSize)
            .clip(CircleShape)
            .background(scheme.primary)
            .padding(BadgePadding),
    )
}

/** The quantity on the corner of the picture: a small pill that sticks out a little over the edge. */
@Composable
private fun QuantityPill(quantity: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = quantity,
        style = MaterialTheme.typography.labelSmall,
        color = scheme.onSecondaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(CircleShape)
            .background(scheme.secondaryContainer)
            .padding(horizontal = TavolaTheme.spacing.xs),
    )
}

@TavolaPreviews
@Composable
private fun TavolaProductTilePreview() {
    TavolaTheme {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TavolaTheme.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(TavolaTheme.spacing.sm),
        ) {
            TavolaProductTile("Tomates", onClick = {}, onLongClick = {}, modifier = Modifier.weight(1f), quantity = "1 kg") {
                Icon(Icons.Rounded.Eco, contentDescription = null)
            }
            TavolaProductTile("Aceite de oliva virgen extra", onClick = {}, onLongClick = {}, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Inventory2, contentDescription = null)
            }
            TavolaProductTile("Pan", onClick = {}, onLongClick = null, modifier = Modifier.weight(1f), muted = true) {
                Icon(Icons.Rounded.Eco, contentDescription = null)
            }
            TavolaProductTile("Leche", onClick = {}, onLongClick = null, modifier = Modifier.weight(1f), selected = true) {
                Icon(Icons.Rounded.Eco, contentDescription = null)
            }
        }
    }
}
