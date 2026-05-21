package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Productivity Hub", appName)
  }

  @Test
  fun `analyze web app js bundle`() {
    try {
      val url = java.net.URL("https://gopi98.github.io/Personal-Goal-Management/assets/index-LXU8T9yy.js")
      val text = url.readText()
      val results = StringBuilder()
      results.append("JS Bundle loaded. Size: ${text.length}\n\n")

      results.append("=== SEARCHING FOR USERS/ PATH READERS ===\n")
      // Let's find matches of users/${
      var idx = text.indexOf("users/\$")
      var ucount = 0
      while (idx >= 0 && ucount < 15) {
        val snippet = text.substring((idx - 250).coerceAtLeast(0), (idx + 450).coerceAtMost(text.length))
        results.append("--- Match $ucount at index $idx:\n$snippet\n\n")
        idx = text.indexOf("users/\$", idx + 1)
        ucount++
      }

      // Let's find references of Firebase config object
      results.append("=== SEARCHING FIREBASE CONFIG OBJECT ===\n")
      val startIdx = (658400).coerceAtLeast(0)
      val endIdx = (658950).coerceAtMost(text.length)
      results.append("Snippet around 658400 - 658950:\n${text.substring(startIdx, endIdx)}\n\n")

      val file = java.io.File("analysis_results.txt")
      file.writeText(results.toString())
    } catch (e: Exception) {
      val file = java.io.File("analysis_results.txt")
      file.writeText("Error analysis: ${e.stackTraceToString()}")
    }
  }
}
