package com.hamidiqbal.noorbee

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The code lives in com.hamidiqbal.noorbee; the Play Store app ID must never change. */
class PackageNameTest {
  private val gradle = File("build.gradle.kts").readText()

  @Test fun `base package is com hamidiqbal noorbee`() {
    assertEquals("com.hamidiqbal.noorbee", MainActivity::class.java.`package`!!.name)
    assertTrue(gradle.contains("namespace = \"com.hamidiqbal.noorbee\""))
    val stray = File("src").walkTopDown().filter { it.isFile && it.extension == "kt" && it.name != "PackageNameTest.kt" }
      .filter { it.readText().contains("com.example") }.map { it.path }.toList()
    assertTrue("old package still used in $stray", stray.isEmpty())
  }

  @Test fun `play store application id is unchanged`() {
    assertTrue(gradle.contains("applicationId = \"com.aistudio.noorbee.newwhiteboard\""))
    assertFalse(gradle.contains("applicationId = \"com.hamidiqbal"))
  }
}
