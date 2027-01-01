package com.example.starborn.feature.feedback

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.BuildConfig
import com.example.starborn.ui.components.StarbornDialogTokens
import com.example.starborn.ui.theme.OxaniumFont

private const val FEEDBACK_URL = "https://junewiregames.com/feedback"

private fun buildFeedbackUri(
    source: String,
    build: String,
    location: String?,
    quest: String?
): Uri {
    val url = Uri.parse(FEEDBACK_URL).buildUpon()
        .appendQueryParameter("source", source)
        .appendQueryParameter("build", build)
        .appendQueryParameter("device", "${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
    location?.takeIf(String::isNotBlank)?.let { url.appendQueryParameter("location", it) }
    quest?.takeIf(String::isNotBlank)?.let { url.appendQueryParameter("quest", it) }
    return url.build()
}

@Composable
private fun FeedbackUnavailableDialog(
    build: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Couldn’t open the feedback form") },
        text = {
            Text(
                "Nothing was sent. You can reply to the beta invitation instead. " +
                    "Include what happened, where you were and build $build. " +
                    "You can attach a screenshot to your reply."
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun SendFeedbackIconButton(
    source: String,
    location: String? = null,
    quest: String? = null,
    buttonSize: Dp = 38.dp,
    containerColor: Color,
    borderColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    if (!BuildConfig.ENABLE_FEEDBACK) return
    val context = LocalContext.current
    var unavailable by remember { mutableStateOf(false) }
    val build = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    if (unavailable) {
        FeedbackUnavailableDialog(build = build, onDismiss = { unavailable = false })
    }
    Surface(
        onClick = {
            unavailable = !tryOpenLink(context, buildFeedbackUri(source, build, location, quest))
        },
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.size(buttonSize)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Email,
                contentDescription = "Send playtest feedback",
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun SendFeedbackButton(
    source: String,
    modifier: Modifier = Modifier,
    location: String? = null,
    quest: String? = null,
    cardStyle: Boolean = false
) {
    if (!BuildConfig.ENABLE_FEEDBACK) return
    val context = LocalContext.current
    var unavailable by remember { mutableStateOf(false) }
    val build = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    if (unavailable) {
        FeedbackUnavailableDialog(build = build, onDismiss = { unavailable = false })
    }
    val openFeedback = {
        unavailable = !tryOpenLink(context, buildFeedbackUri(source, build, location, quest))
    }
    if (cardStyle) {
        Surface(
            onClick = openFeedback,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, StarbornDialogTokens.Sky.copy(alpha = 0.34f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                StarbornDialogTokens.MidnightTop.copy(alpha = 0.94f),
                                StarbornDialogTokens.MidnightBottom.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = RoundedCornerShape(11.dp),
                    color = StarbornDialogTokens.Sky.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StarbornDialogTokens.Sky.copy(alpha = 0.42f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = StarbornDialogTokens.Sky,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Send Playtest Feedback",
                        color = StarbornDialogTokens.Cream,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Share notes or report bugs · v${BuildConfig.VERSION_NAME}",
                        color = StarbornDialogTokens.Muted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = StarbornDialogTokens.Sky,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    } else {
        TextButton(
            onClick = openFeedback,
            modifier = modifier
        ) {
            Text("Send Feedback")
        }
    }
}

private fun tryOpenLink(context: Context, uri: Uri): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

internal fun openStarbornWebLink(context: Context, url: String) {
    if (!tryOpenLink(context, Uri.parse(url))) {
        Toast.makeText(context, "Couldn’t open this link in a browser.", Toast.LENGTH_SHORT).show()
    }
}
