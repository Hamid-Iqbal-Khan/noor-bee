package com.hamidiqbal.noorbee.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One of our apps on Google Play. Add more entries to [OurApps.all] as new apps go live. */
data class OurApp(
    val name: String,
    val packageName: String,
    val emoji: String,
    val blurb: String,
    /** Our own page for the app; it sends Android phones on to Google Play. Shared instead of the Play link. */
    val webUrl: String? = null,
) {
    val playUrl get() = "https://play.google.com/store/apps/details?id=$packageName"
    /** The link people see when the app is shared. */
    val shareUrl get() = webUrl ?: playUrl
}

object OurApps {
    const val THIS_PACKAGE = "com.aistudio.noorbee.newwhiteboard"
    const val DEVELOPER = "Hamid Iqbal Khan"
    val developerUrl = "https://play.google.com/store/apps/developer?id=" + DEVELOPER.replace(' ', '+')

    val noorBee = OurApp("Noor Bee", THIS_PACKAGE, "🐝", "Qaida, Quran, duas and English for kids",
        webUrl = "https://noorbee.hamidiqbal.com")

    /** Every app we publish. To list a new app, add a line here (name, package, emoji, one-line blurb). */
    val all: List<OurApp> = listOf(
        noorBee,
    )

    /** Apps to recommend from inside Noor Bee (everything except this app). */
    val others get() = all.filter { it.packageName != THIS_PACKAGE }

    fun shareText(app: OurApp = noorBee) =
        "Assalamu alaikum! Try ${app.name} ${app.emoji} – ${app.blurb}. Free on Google Play:\n${app.shareUrl}"
}

fun shareApp(context: Context, app: OurApp = OurApps.noorBee) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, app.name)
        putExtra(Intent.EXTRA_TEXT, OurApps.shareText(app))
    }
    val chooser = Intent.createChooser(send, "Share ${app.name}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { context.startActivity(chooser) } catch (_: ActivityNotFoundException) {}
}

/** Opens a Play Store page: the Play Store app if installed, otherwise the browser. */
fun openPlay(context: Context, url: String) {
    val market = url.replace("https://play.google.com/store/apps/", "market://")
    val tries = listOf(
        Intent(Intent.ACTION_VIEW, Uri.parse(market)).setPackage("com.android.vending"),
        Intent(Intent.ACTION_VIEW, Uri.parse(url)),
    )
    for (i in tries) {
        try { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: ActivityNotFoundException) {}
    }
}

private val Green = Color(0xFF1B5E20)
private val Navy = Color(0xFF0B1F33)

@Composable
fun ShareAppsDialog(urdu: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun L(en: String, ur: String) = if (urdu) ur else en
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        modifier = Modifier.testTag("share_apps_dialog"),
        title = { Text(L("Share Noor Bee 🐝", "نور بی شیئر کریں 🐝"), color = Navy, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    L("Send Noor Bee to family and friends. They get a link that opens it on Google Play.",
                      "نور بی گھر والوں اور دوستوں کو بھیجیں۔ انہیں ایک لنک ملے گا جو گوگل پلے پر کھلے گا۔"),
                    color = Navy, fontSize = 14.sp
                )
                Button(
                    onClick = { shareApp(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = Green),
                    modifier = Modifier.fillMaxWidth().testTag("share_app_button")
                ) { Text("📤  " + L("Share the app", "ایپ شیئر کریں"), color = Color.White, fontWeight = FontWeight.Bold) }
                TextButton(
                    onClick = { openPlay(context, OurApps.noorBee.playUrl) },
                    modifier = Modifier.fillMaxWidth().testTag("rate_app_button")
                ) { Text("⭐ " + L("Rate us on Google Play", "گوگل پلے پر ریٹنگ دیں"), color = Green, fontWeight = FontWeight.Bold) }

                Spacer(Modifier.height(4.dp))
                Text(L("More apps from us", "ہماری مزید ایپس"), color = Navy, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                OurApps.others.forEach { app ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { openPlay(context, app.playUrl) }
                            .testTag("our_app_${app.packageName}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                        border = BorderStroke(1.dp, Color(0xFFC5E1A5))
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(app.emoji, fontSize = 24.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(app.name, color = Navy, fontWeight = FontWeight.Bold)
                                Text(app.blurb, color = Color(0xFF455A64), fontSize = 12.sp)
                            }
                            TextButton(onClick = { shareApp(context, app) }) { Text("📤", fontSize = 18.sp) }
                        }
                    }
                }
                TextButton(
                    onClick = { openPlay(context, OurApps.developerUrl) },
                    modifier = Modifier.fillMaxWidth().testTag("all_our_apps_button")
                ) { Text("🔎 " + L("See all our apps on Google Play", "گوگل پلے پر ہماری تمام ایپس"), color = Green) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(L("Close", "بند کریں"), color = Green) } }
    )
}
