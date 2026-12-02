package com.labibrafat.sidekick.ui.core.sheets

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.graphics.drawable.toBitmap
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.ui.core.cards.FeatureCard
import com.labibrafat.sidekick.ui.core.containers.RoundedCardContainer
import com.labibrafat.sidekick.utils.HapticUtil

const val SIDEKICK_GITHUB_URL = "https://github.com/labibrafat/Sidekick"
const val SIDEKICK_RELEASES_URL = "https://github.com/labibrafat/Sidekick/releases/latest"

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

fun getAppVersionInfo(context: Context): Pair<String, Long> =
    runCatching {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        val name = pkgInfo.versionName ?: "1.0.0"
        val code = PackageInfoCompat.getLongVersionCode(pkgInfo)
        name to code
    }.getOrDefault("1.0.0" to 1L)

@Composable
fun AboutBottomSheet(
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

    val (versionName, versionCode) = remember(context) { getAppVersionInfo(context) }
    val appIconBitmap = remember(context) {
        runCatching {
            context.packageManager.getApplicationIcon(context.packageName)
                .toBitmap(192, 192)
                .asImageBitmap()
        }.getOrNull()
    }

    SidekickBottomSheet(
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // App Identity Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(56.dp),
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.about_version_format, versionName, versionCode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.about_offline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Links & Credits Cards
            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                FeatureCard(
                    title = stringResource(R.string.about_github_title),
                    description = stringResource(R.string.about_github_desc),
                    iconRes = R.drawable.ic_github_24,
                    isEnabled = true,
                    showToggle = false,
                    onToggle = {},
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        openExternalUrl(context, SIDEKICK_GITHUB_URL)
                    },
                    customTrailingContent = {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_open_in_new_24),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )

                FeatureCard(
                    title = stringResource(R.string.about_releases_title),
                    description = stringResource(R.string.about_releases_desc),
                    iconRes = R.drawable.rounded_update_24,
                    isEnabled = true,
                    showToggle = false,
                    onToggle = {},
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        openExternalUrl(context, SIDEKICK_RELEASES_URL)
                    },
                    customTrailingContent = {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_open_in_new_24),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )

                FeatureCard(
                    title = stringResource(R.string.about_credits_title),
                    description = stringResource(R.string.about_credits_desc),
                    iconRes = R.drawable.rounded_info_24,
                    isEnabled = true,
                    showToggle = false,
                    onToggle = {},
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        openExternalUrl(context, SIDEKICK_GITHUB_URL)
                    },
                    customTrailingContent = {},
                )
            }
        }
    }
}
