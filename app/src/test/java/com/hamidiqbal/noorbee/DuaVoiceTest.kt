package com.hamidiqbal.noorbee

import androidx.test.core.app.ApplicationProvider
import com.hamidiqbal.noorbee.ui.screens.DuaVoiceStore
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Daily Duas has no built-in voice; a parent can add their own voice to a dua and remove it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DuaVoiceTest {
  private val screens = File("src/main/java/com/hamidiqbal/noorbee/ui/screens/DuaScreens.kt").readText()

  @Test fun `daily duas never speak with the phone voice or play recitation`() {
    listOf("text:arabic:\${item", "text:english:\${item", "QaidaAudio", "recitation.play", "Correct! Splendid job!")
      .forEach { assertFalse("built-in voice still used: $it", screens.contains(it)) }
  }

  @Test fun `a parent's voice can be added from a file and removed`() {
    val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    val store = DuaVoiceStore(ctx)
    assertFalse(store.has("first_kalima"))
    val src = File(ctx.cacheDir, "qari.m4a").apply { writeBytes(ByteArray(2048) { 1 }) }
    assertTrue(store.importFrom("first_kalima", android.net.Uri.fromFile(src)))
    assertTrue(store.has("first_kalima"))
    assertEquals(1, store.count())
    store.remove("first_kalima")
    assertFalse(store.has("first_kalima"))
    assertEquals(0, store.count())
  }
}
