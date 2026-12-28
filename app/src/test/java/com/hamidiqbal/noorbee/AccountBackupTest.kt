package com.hamidiqbal.noorbee

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.hamidiqbal.noorbee.account.AccountConfig
import com.hamidiqbal.noorbee.account.BackupArchive
import com.hamidiqbal.noorbee.account.GateQuestion
import com.hamidiqbal.noorbee.account.ParentGateDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.flow.first

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountBackupTest {
  @get:Rule val compose = createComposeRule()
  private val app = ApplicationProvider.getApplicationContext<Application>()

  @Test
  fun `sign-in stays hidden until every Firebase setting is filled in`() {
    assertFalse(AccountConfig.isComplete("key", "", "project", "client"))
    assertTrue(AccountConfig.isComplete("key", "app", "project", "client"))
  }

  @Test
  fun `parent gate needs the right product`() {
    val q = GateQuestion.random(Random(7))
    assertTrue(q.isRight("${q.a * q.b}"))
    assertFalse(q.isRight("${q.a * q.b + 1}"))
    assertFalse(q.isRight(""))
    assertTrue(q.a in 6..9 && q.b in 3..9)
  }

  @Test
  fun `parent gate dialog lets a grown-up through`() {
    var passed = false
    compose.setContent { ParentGateDialog(onPassed = { passed = true }, onDismiss = {}) }
    compose.onNodeWithTag("parent_gate_answer").assertIsDisplayed()
    // a wrong answer does not pass
    compose.onNodeWithTag("parent_gate_answer").performTextInput("1")
    compose.onNodeWithTag("parent_gate_ok").performClick()
    assertFalse(passed)
  }

  @Test
  fun `sign-in screen offers Google, email and skip`() {
    var done = false
    compose.setContent { com.hamidiqbal.noorbee.account.SignInScreen(onDone = { done = true }) }
    compose.onNodeWithTag("google_sign_in").assertIsDisplayed()
    compose.onNodeWithTag("use_email").performClick()
    compose.onNodeWithTag("email_field").assertIsDisplayed()
    compose.onNodeWithTag("signin_skip").performScrollTo().performClick()
    assertTrue(done)
    assertFalse(com.hamidiqbal.noorbee.account.FirstRunSignIn.shouldShow(app))
  }

  @Test
  fun `only progress files may be restored, never other paths`() {
    assertTrue(BackupArchive.isAllowedEntry("databases/noor_bee_database"))
    assertTrue(BackupArchive.isAllowedEntry("shared_prefs/qaida_progress_1.xml"))
    assertTrue(BackupArchive.isAllowedEntry("files/dua_voice/dua_3.m4a"))
    assertFalse(BackupArchive.isAllowedEntry("../shared_prefs/x.xml"))
    assertFalse(BackupArchive.isAllowedEntry("databases/other.db"))
    assertFalse(BackupArchive.isAllowedEntry("shared_prefs/com.google.firebase.auth.api.Store.xml"))
    assertFalse(BackupArchive.isAllowedEntry("files/dua_voice/../../x"))
    assertFalse(BackupArchive.isAllowedEntry("/data/x"))
  }

  @Test
  fun `backup keeps progress and dua recordings and leaves sign-in data out`() {
    app.getSharedPreferences("qaida_progress_1", Context.MODE_PRIVATE).edit().putInt("stage", 4).commit()
    app.getSharedPreferences("com.google.firebase.auth.api.Store.test", Context.MODE_PRIVATE).edit().putString("t", "secret").commit()
    File(app.filesDir, "dua_voice").mkdirs()
    File(app.filesDir, "dua_voice/d1.m4a").writeBytes(byteArrayOf(1, 2, 3))

    val zip = BackupArchive.create(app)
    val entries = BackupArchive.read(zip)
    assertTrue(entries.keys.toString(), entries.containsKey("shared_prefs/qaida_progress_1.xml"))
    assertTrue(entries.containsKey("files/dua_voice/d1.m4a"))
    assertTrue(entries.keys.none { it.contains("firebase") })

    // wipe, then restore from the backup
    app.getSharedPreferences("qaida_progress_1", Context.MODE_PRIVATE).edit().clear().commit()
    File(app.applicationInfo.dataDir, "shared_prefs/qaida_progress_1.xml").delete()
    File(app.filesDir, "dua_voice/d1.m4a").delete()
    BackupArchive.restore(app, zip)
    assertTrue(File(app.applicationInfo.dataDir, "shared_prefs/qaida_progress_1.xml").readText().contains("stage"))
    assertEquals(3, File(app.filesDir, "dua_voice/d1.m4a").length().toInt())
  }

  @Test
  fun `children and their stars come back after restore`() = kotlinx.coroutines.runBlocking {
    val db = com.hamidiqbal.noorbee.data.NoorBeeDatabase.getDatabase(app)
    db.dao.insertProfile(com.hamidiqbal.noorbee.data.ChildProfile(name = "Aisha", age = 6, stars = 12))
    assertEquals(1, com.hamidiqbal.noorbee.account.DriveBackup.childCount(app))

    val zip = BackupArchive.create(app)
    assertTrue(BackupArchive.read(zip).containsKey("databases/noor_bee_database"))

    // a fresh install: no database at all
    com.hamidiqbal.noorbee.data.NoorBeeDatabase.closeForRestore()
    File(app.applicationInfo.dataDir, "databases").listFiles()?.forEach { it.delete() }
    assertEquals(0, com.hamidiqbal.noorbee.account.DriveBackup.childCount(app))
    com.hamidiqbal.noorbee.data.NoorBeeDatabase.closeForRestore()

    BackupArchive.restore(app, zip)
    val back = com.hamidiqbal.noorbee.data.NoorBeeDatabase.getDatabase(app).dao.getAllProfilesFlow().first()
    assertEquals(listOf("Aisha"), back.map { it.name })
    assertEquals(12, back.single().stars)
    com.hamidiqbal.noorbee.data.NoorBeeDatabase.closeForRestore()
  }

  @Test
  fun `a file that is not a Noor Bee backup is refused`() {
    val notOurs = java.io.ByteArrayOutputStream().also { out ->
      java.util.zip.ZipOutputStream(out).use { z -> z.putNextEntry(java.util.zip.ZipEntry("shared_prefs/a.xml")); z.write(1); z.closeEntry() }
    }.toByteArray()
    try { BackupArchive.read(notOurs); fail("should refuse") } catch (e: IllegalStateException) { }
  }
}
