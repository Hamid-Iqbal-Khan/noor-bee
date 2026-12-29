package com.hamidiqbal.noorbee

import android.graphics.Bitmap
import android.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import com.hamidiqbal.noorbee.ui.screens.uprightPhoto
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** A portrait photo stored sideways by the camera (EXIF "rotate 90") must come out upright. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ProfilePhotoTest {
  private fun photo(w: Int, h: Int, orientation: Int?): ByteArray {
    val f = File(ApplicationProvider.getApplicationContext<android.app.Application>().cacheDir, "p_${w}_${h}_$orientation.jpg")
    f.outputStream().use { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it) }
    if (orientation != null) ExifInterface(f.absolutePath).apply {
      setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString()); saveAttributes()
    }
    return f.readBytes()
  }

  @Test fun sidewaysPortraitIsTurnedUpright() {
    val b = uprightPhoto(photo(400, 200, ExifInterface.ORIENTATION_ROTATE_90), maxSide = 512)!!
    assertEquals(200, b.width); assertEquals(400, b.height)
  }

  @Test fun normalPhotoStaysAndIsShrunk() {
    val b = uprightPhoto(photo(2000, 1000, null), maxSide = 512)!!
    assertEquals(512, maxOf(b.width, b.height))
    assertEquals(true, b.width > b.height)
  }
}
