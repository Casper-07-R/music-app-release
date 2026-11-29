package com.koi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koi.ui.model.GenreCategory
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens

/**
 * Stitch Screen 05: Koi-variety category tile (e.g., Kohaku, Asagi, Showa, Ogon, Tancho, Matsuba)
 * with subtle ink wash accent dot, Japanese script tag, Playfair title, and mood subtitle.
 */
@Composable
fun GenreBrowseCard(
    category: GenreCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 110.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        // Subtle Koi pond wash in top-right corner
        Box(
            modifier = Modifier
                .size(52.dp)
                .align(Alignment.TopEnd)
                .offset(x = 12.dp, y = (-12).dp)
                .clip(CircleShape)
                .background(category.backgroundColor.copy(alpha = if (colors.isDark) 0.16f else 0.14f))
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.jpLabel.ifBlank { "鯉" },
                    style = KoiTypeTokens.JpAccent,
                    color = category.backgroundColor
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(category.backgroundColor)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = category.title,
                style = KoiTypeTokens.HeadlineMd,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (category.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = category.subtitle,
                    style = KoiTypeTokens.LabelMd,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
