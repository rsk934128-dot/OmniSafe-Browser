package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R

object DeveloperProfile {
    const val NAME: String = "SHEIKH FARID"
    const val INITIALS: String = "SF"
    const val PHONE: String = "+8801761869921"
    const val EMAIL: String = "rubels1k994@gmail.com"

    fun buildDialUriString(): String = "tel:$PHONE"

    fun buildEmailUriString(appName: String = "OnionShield"): String =
        "mailto:$EMAIL?subject=${Uri.encode("$appName App Inquiry")}"

    fun formattedSummary(): String = "$NAME • $PHONE • $EMAIL"
}

@Composable
fun DeveloperIdentityCard(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val appName = stringResource(R.string.app_name)
    val copiedToast = stringResource(R.string.dev_contact_copied)

    val copyAndNotify: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("developer_identity_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accentColor,
                                accentColor.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.primary,
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.30f),
                                        accentColor.copy(alpha = 0.12f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = DeveloperProfile.INITIALS,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.dev_section_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = stringResource(R.string.dev_verified_creator),
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = DeveloperProfile.NAME,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.dev_role_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = { copyAndNotify(DeveloperProfile.formattedSummary()) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("developer_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_developer_contact),
                            tint = accentColor,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                DeveloperContactActionRow(
                    icon = Icons.Rounded.Call,
                    label = stringResource(R.string.dev_phone_label),
                    value = DeveloperProfile.PHONE,
                    accentColor = accentColor,
                    contentDesc = stringResource(R.string.cd_call_developer),
                    testTag = "developer_call_button",
                    onClick = {
                        val launched = runCatching {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse(DeveloperProfile.buildDialUriString()))
                            context.startActivity(intent)
                        }.isSuccess
                        if (!launched) {
                            copyAndNotify(DeveloperProfile.PHONE)
                        }
                    },
                )

                DeveloperContactActionRow(
                    icon = Icons.Rounded.Email,
                    label = stringResource(R.string.dev_email_label),
                    value = DeveloperProfile.EMAIL,
                    accentColor = accentColor,
                    contentDesc = stringResource(R.string.cd_email_developer),
                    testTag = "developer_email_button",
                    onClick = {
                        val launched = runCatching {
                            val intent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.parse(DeveloperProfile.buildEmailUriString(appName)),
                            )
                            context.startActivity(intent)
                        }.isSuccess
                        if (!launched) {
                            copyAndNotify(DeveloperProfile.EMAIL)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DeveloperContactActionRow(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(4.dp))
        }
    }
}

@Composable
fun DeveloperAboutDialog(
    accentColor: Color,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("developer_about_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = accentColor,
                )
                Text(
                    text = stringResource(R.string.dev_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dev_dialog_app_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DeveloperIdentityCard(accentColor = accentColor)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("developer_about_close_button"),
            ) {
                Text(stringResource(R.string.dev_dialog_close))
            }
        },
    )
}
