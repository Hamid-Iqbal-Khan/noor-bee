package com.hamidiqbal.noorbee.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** The app guide: a short Noor Bee video (res/raw/noorbee_guide.mp4), played inside the app. */
@Composable
fun GuideVideoDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val videoRes = remember {
        context.resources.getIdentifier("noorbee_guide", "raw", context.packageName)
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(24.dp)).background(Color(0xFF1E1410))
                .padding(12.dp).testTag("guide_video_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("How to use Noor Bee 🐝", color = Color(0xFFFFE082), fontWeight = FontWeight.Bold, fontSize = 18.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            if (videoRes != 0) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.parse("android.resource://${ctx.packageName}/$videoRes"))
                            val controls = MediaController(ctx)
                            controls.setAnchorView(this)
                            setMediaController(controls)
                            setOnPreparedListener { it.isLooping = false; start() }
                        }
                    },
                    onRelease = { it.stopPlayback() },
                    // the video is portrait (9:16)
                    modifier = Modifier.fillMaxHeight(0.8f).aspectRatio(9f / 16f, matchHeightConstraintsFirst = true).clip(RoundedCornerShape(16.dp)),
                )
            } else {
                Text("The guide video is coming soon.", color = Color.White, modifier = Modifier.padding(24.dp))
            }
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("guide_video_close")) {
                Text("Close", color = Color(0xFFFFE082), fontWeight = FontWeight.Bold)
            }
        }
    }
}
