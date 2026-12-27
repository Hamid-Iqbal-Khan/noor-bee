package com.hamidiqbal.noorbee.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FooterGreen = Color(0xFF1B5E20)
private val FooterGreenSoft = Color(0xFFE8F5E9)
private val FooterEdge = Color(0xFFDADFE5)
private val FooterQuiet = Color(0xFF5F6B7A)

/** Text drawer, so Urdu screens can pass their Nastaliq text and English screens plain text. */
typealias FooterText = @Composable (text: String, color: Color, size: TextUnit) -> Unit

private val plainText: FooterText = { t, c, s -> Text(t, color = c, fontSize = s, fontWeight = FontWeight.Bold, maxLines = 1) }

/**
 * The standard end-of-lesson bar used across the app:
 *   [ ☐  Mark this lesson as done ]      (turns green with ✓ when ticked)
 *   [ ← Previous ]   [ Next → ]
 * Arrows follow the reading direction (they flip in Urdu).
 */
@Composable
fun LessonFooter(
    done: Boolean,
    onDoneChange: (Boolean) -> Unit,
    hasPrev: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    markLabel: String = "Mark this lesson as done",
    doneLabel: String = "Lesson done ✓",
    prevLabel: String = "Previous",
    nextLabel: String = "Next",
    tagPrefix: String = "lesson",
    text: FooterText = plainText,
) {
    Surface(color = Color.White, shadowElevation = 10.dp) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // the lesson's own checkbox, as one wide, easy-to-tap row
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (done) FooterGreenSoft else Color(0xFFF7F8FA))
                    .border(BorderStroke(1.5.dp, if (done) FooterGreen else FooterEdge), RoundedCornerShape(14.dp))
                    .toggleable(value = done, role = Role.Checkbox, onValueChange = onDoneChange)
                    .padding(horizontal = 6.dp)
                    .testTag("${tagPrefix}_done"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = done, onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = FooterGreen, uncheckedColor = FooterQuiet, checkmarkColor = Color.White),
                    modifier = Modifier.testTag("${tagPrefix}_done_box"),
                )
                Spacer(Modifier.width(4.dp))
                text(if (done) doneLabel else markLabel, if (done) FooterGreen else Color(0xFF26323F), 15.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onPrev, enabled = hasPrev,
                    border = BorderStroke(1.5.dp, if (hasPrev) FooterGreen else FooterEdge),
                    shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("${tagPrefix}_prev"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null,
                        tint = if (hasPrev) FooterGreen else FooterEdge, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    text(prevLabel, if (hasPrev) FooterGreen else FooterQuiet, 15.sp)
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onNext, colors = ButtonDefaults.buttonColors(containerColor = FooterGreen),
                    shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("${tagPrefix}_next"),
                ) {
                    text(nextLabel, Color.White, 15.sp)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
