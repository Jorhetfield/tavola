package com.tavola.feature.shopping

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.tavola.core.productimages.ProductImages
import com.tavola.domain.model.ShoppingCatalog
import com.tavola.domain.model.ShoppingCategory

private val FallbackIconSize = 24.dp

/**
 * The picture of a product called [name]: the Noto Emoji of the catalog product it is (or a kind of: "red pepper"), and otherwise (something the person
 * typed) the icon of its [category] on a tinted circle, so a product with no picture still looks like it belongs.
 */
@Composable
internal fun ProductIcon(name: String, category: ShoppingCategory, modifier: Modifier = Modifier) {
    val drawable = remember(name) { ShoppingCatalog.closest(name)?.let { product -> ProductImages.drawableFor(product.emoji) } }
    if (drawable != null) {
        Image(painter = painterResource(drawable), contentDescription = null, modifier = modifier.fillMaxSize())
    } else {
        val scheme = MaterialTheme.colorScheme
        Box(
            modifier = modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(scheme.tertiaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(category.icon, contentDescription = null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(FallbackIconSize))
        }
    }
}
