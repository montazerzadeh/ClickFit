package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches ClickFit Persian title`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("کلیک فیت", appName)
    }

    @Test
    fun `manifest declares RTL support and clean app label length`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.applicationInfo
        val appName = context.getString(R.string.app_name)
        assertTrue(appName.length <= 30)
        assertTrue((appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SUPPORTS_RTL) != 0)
    }
}
