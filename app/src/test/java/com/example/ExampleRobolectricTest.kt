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
    assertEquals("Masroufi-Etudiant", appName)
  }

  @Test
  fun `realistic demo data has valid budget and expenses`() {
    val demo = com.example.data.demo.DemoDataProvider.createRealisticDemo()
    org.junit.Assert.assertTrue(demo.budget.montantMensuel == 1800.0)
    org.junit.Assert.assertTrue(demo.budget.montantEpargne == 300.0)
    org.junit.Assert.assertTrue(demo.budget.plafondQuotidien == 45.0)
    org.junit.Assert.assertTrue(demo.charges.isNotEmpty())
    org.junit.Assert.assertTrue(demo.depenses.isNotEmpty())
  }
}
