package com.aoooa.adb

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 主界面启动冒烟测试：验证 Activity 可正常创建且未提前结束。
 */
@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {

    @Test
    @Suppress("DEPRECATION")
    fun mainActivityHandlesSplitScreenSizeChanges() {
        // Android can report both screenLayout and screenSize on leaving split screen.
        // A relaunch would discard the current Compose screen and the command draft.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = ComponentName(context, MainActivity::class.java)
        val activity = context.packageManager.getActivityInfo(name, 0)
        val resize = ActivityInfo.CONFIG_ORIENTATION or ActivityInfo.CONFIG_SCREEN_SIZE or
            ActivityInfo.CONFIG_SCREEN_LAYOUT or ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE
        assertEquals(resize, activity.configChanges and resize)
    }

    @Test
    fun activityLaunchesWithoutFinishing() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                assertNotNull(activity)
                assertFalse("主界面启动后不应处于结束状态", activity.isFinishing)
            }
        } finally {
            scenario.close()
        }
    }
}
