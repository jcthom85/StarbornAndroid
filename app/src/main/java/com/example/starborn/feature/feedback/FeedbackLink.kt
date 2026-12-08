package com.example.starborn.feature.feedback

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.starborn.BuildConfig

private const val FEEDBACK_URL = "https://starborn-beta-feedback.jasonthomas-dev.chatgpt.site/"

@Composable
internal fun SendFeedbackButton(
    source: String,
    modifier: Modifier = Modifier,
    location: String? = null,
    quest: String? = null
) {
    val context = LocalContext.current
    TextButton(
        onClick = {
            val url = Uri.parse(FEEDBACK_URL).buildUpon()
                .appendQueryParameter("source", source)
                .appendQueryParameter("build", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                .appendQueryParameter("device", "${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
            location?.takeIf(String::isNotBlank)?.let { url.appendQueryParameter("location", it) }
            quest?.takeIf(String::isNotBlank)?.let { url.appendQueryParameter("quest", it) }
            openStarbornWebLink(context, url.build().toString())
        },
        modifier = modifier
    ) {
        Text("Send Feedback")
    }
}

internal fun openStarbornWebLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Install a web browser to open this link.", Toast.LENGTH_SHORT).show()
    }
}
