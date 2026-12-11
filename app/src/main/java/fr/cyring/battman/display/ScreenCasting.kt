package fr.cyring.battman.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.ui.text.AnnotatedString
import fr.cyring.battman.R

object ScreenCasting {
    fun isActive(ctx: Context): Boolean {
        val displayManager = ctx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        return try {
            displayManager?.displays?.any { display ->
                display.displayId != Display.DEFAULT_DISPLAY
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun buildScreenCasting(ctx: Context) =
        AnnotatedString(ctx.getString(if (isActive(ctx) == true) R.string.activated else R.string.deactivated))
}