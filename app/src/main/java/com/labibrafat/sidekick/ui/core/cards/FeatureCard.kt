// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.core.cards

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.utils.ColorUtil
import com.labibrafat.sidekick.utils.HapticUtil

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeatureCard(
    title: String,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    showToggle: Boolean = true,
    description: String? = null,
    customTrailingContent: (@Composable () -> Unit)? = null,
) {
    val view = LocalView.current

    ListItem(
        onClick = {
            HapticUtil.performVirtualKeyHaptic(view)
            onClick()
        },
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
        leadingContent =
            if (iconRes != null) {
                {
                    val context = LocalContext.current
                    val iconBitmap =
                        remember(iconRes) {
                            try {
                                if (iconRes != 0) {
                                    ContextCompat.getDrawable(context, iconRes)?.toBitmap()?.asImageBitmap()
                                } else {
                                    null
                                }
                            } catch (_: Throwable) {
                                null
                            }
                        }
                    Box(
                        modifier =
                            Modifier
                                .size(40.dp)
                                .background(
                                    color = ColorUtil.getPastelColorFor(title),
                                    shape = CircleShape,
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = title,
                                modifier = Modifier.size(24.dp),
                                colorFilter = ColorFilter.tint(ColorUtil.getVibrantColorFor(title)),
                            )
                        } else {
                            Icon(
                                painter = painterResource(id = R.drawable.rounded_settings_24),
                                contentDescription = title,
                                modifier = Modifier.size(24.dp),
                                tint = ColorUtil.getVibrantColorFor(title),
                            )
                        }
                    }
                }
            } else {
                null
            },
        supportingContent =
            if (description != null) {
                {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                null
            },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                if (showToggle) {
                    VerticalDivider(
                        modifier = Modifier.height(32.dp).width(1.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            onToggle(checked)
                        },
                    )
                }

                if (customTrailingContent != null) {
                    customTrailingContent()
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        content = {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}
