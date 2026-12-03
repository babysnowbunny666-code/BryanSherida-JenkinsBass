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
    assertEquals("Sacred Earth", appName)
  }

  @Test
  fun `catalog contains guided chants and daily wisdom`() {
    val chants = com.example.model.SacredCatalog.guidedChants
    val wisdom = com.example.model.SacredCatalog.wisdomForToday()
    org.junit.Assert.assertTrue(chants.isNotEmpty())
    org.junit.Assert.assertTrue(wisdom.quote.isNotBlank())
  }
}
