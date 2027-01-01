package com.aoooa.adb

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SdkSuppress
import com.aoooa.adb.mcp.McpIcon
import org.junit.Assert.*
import org.junit.Test

class PlusIconTest {
    @Test fun mcpUsesTheForkIcon() {
        val uri = McpIcon.json().getString("src")
        assertNotEquals(McpIcon.DATA_URI, uri)
        assertEquals(BuildConfig.MCP_ICON_URI, uri)
        val bytes = Base64.decode(uri.removePrefix("data:image/png;base64,"), Base64.DEFAULT)
        val icon = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
        assertEquals(256, icon.width)
        assertEquals(256, icon.height)
        // The robot's head and the dark terminal from adbplus.svg.
        assertEquals(0xffa6e3a1.toInt(), icon.getPixel(110, 67))
        assertEquals(0xff1e1e2e.toInt(), icon.getPixel(135, 165))
    }

    @SdkSuppress(minSdkVersion = 33)
    @Test fun themedMasks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (res in listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round)) {
            val icon = context.getDrawable(res) as AdaptiveIconDrawable
            val mask = requireNotNull(icon.monochrome)
            for (dark in listOf(false, true)) {
                val color = if (dark) Color.WHITE else Color.BLACK
                val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
                mask.setTint(color)
                mask.setBounds(0, 0, 300, 300)
                mask.draw(Canvas(bitmap))
                fun pixel(x: Int, y: Int) = bitmap.getPixel(2 * (29 + x), 2 * (25 + y))
                assertEquals(color, pixel(45, 22))
                assertEquals(0, Color.alpha(pixel(28, 29)))
                assertEquals(0, Color.alpha(pixel(74, 52)))
                assertEquals(color, pixel(81, 52))
                assertEquals(color, pixel(46, 68))
                assertEquals(0, Color.alpha(pixel(46, 61)))
            }
        }
    }
}
