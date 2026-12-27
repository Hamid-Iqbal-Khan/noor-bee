package com.hamidiqbal.noorbee

import com.hamidiqbal.noorbee.qaida.QuranAudio
import com.hamidiqbal.noorbee.ui.screens.duaAyahs
import com.hamidiqbal.noorbee.ui.screens.duaSources
import com.hamidiqbal.noorbee.ui.screens.allDuaItems
import com.hamidiqbal.noorbee.ui.screens.duaLevelOrder
import com.hamidiqbal.noorbee.ui.screens.duaUrdu
import com.hamidiqbal.noorbee.ui.screens.duaLevelForAge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Islamic content checks from the scholar review: every dua has a source; Quranic duas use real recitation. */
class DuaContentTest {
  private val source = listOf("src/main/java/com/hamidiqbal/noorbee/ui/screens/DuaScreens.kt", "app/src/main/java/com/hamidiqbal/noorbee/ui/screens/DuaScreens.kt")
    .map(::File).first { it.exists() }.readText()
  private val ids = Regex("""SupplicationItem\(\s*id = "([a-z_]+)"""").findAll(source).map { it.groupValues[1] }.toSet()

  @Test fun `every dua shows where it comes from`() {
    assertTrue("found ${ids.size} duas", ids.size >= 26)
    val missing = ids - duaSources.keys
    assertTrue("duas without a source: $missing", missing.isEmpty())
  }

  @Test fun `Quranic duas are recited, with matching references`() {
    duaAyahs.forEach { (id, ayahs) ->
      val src = duaSources.getValue(id)
      assertTrue("$id source should be a Quran reference: $src", src.startsWith("Quran "))
      val (s, a) = ayahs.first()
      assertTrue("$id: $src should mention $s:$a", src.contains("$s:$a"))
      assertEquals("https://everyayah.com/data/Alafasy_128kbps/" + "%03d%03d.mp3".format(s, a), QuranAudio.ayahUrl(s, a))
    }
    // every dua whose source is the Quran is played as recitation, never by the phone voice
    val quranic = duaSources.filter { (id, src) -> src.startsWith("Quran ") && id != "first_kalima" }.keys
    assertEquals(quranic, duaAyahs.keys)
  }

  @Test fun `review fixes are in place`() {
    listOf("Tayyabah", "Key to Jannah", "super smart", "protected by angels", "An angel will protect", "at'amana")
      .forEach { assertTrue("still contains: $it", !source.contains(it)) }
    assertTrue(source.contains("أَطْعَمَنِي هٰذَا وَرَزَقَنِيهِ"))
  }

  @Test fun `transliterations follow the Arabic`() {
    // wrong readings that were in the app before the pronunciation review
    listOf("Rabbi irhamhuma", "wali-walidayya", "awwalahu wa akhirahu", "'ala Allahi Rabbina", "Rabbi-shrah",
      "Allahumma-ftah", "'uqdatan min lisani", "Rasulullah\"", "Rahmanir Rahim\"")
      .forEach { assertTrue("old transliteration still present: $it", !source.contains(it)) }
    listOf("Rabbir-hamhumaa kamaa rabbayaanee sagheeraa", "Rabbanagh-fir lee wa liwaalidayya",
      "Bismillaahi fee awwalihee wa aakhirih", "wahlul 'uqdatam-mil-lisaanee", "wahdahoo laa shareeka lah")
      .forEach { assertTrue("missing: $it", source.contains(it)) }
    assertTrue(source.contains("وَحْدَهُ لَا شَرِيكَ لَهُ"))
  }

  @Test fun `duas are in levels 1 to 5, each once, with Urdu and a source`() {
    assertEquals(listOf(1, 2, 3, 4, 5), duaLevelOrder.keys.sorted())
    val placed = duaLevelOrder.values.flatten()
    assertEquals("a dua is in two levels", placed.size, placed.toSet().size)
    assertEquals(allDuaItems.keys, placed.toSet())
    assertTrue("found ${allDuaItems.size}", allDuaItems.size >= 45)
    allDuaItems.keys.forEach { id ->
      assertTrue("$id has no Urdu meaning", !duaUrdu[id].isNullOrBlank())
      assertTrue("$id has no source", !duaSources[id].isNullOrBlank())
    }
    assertEquals((1..6).map { listOf("first", "second", "third", "fourth", "fifth", "sixth")[it - 1] + "_kalima" },
      duaLevelOrder.getValue(1).take(6))
    assertEquals(1, duaLevelForAge(3)); assertEquals(5, duaLevelForAge(8))
  }
}
