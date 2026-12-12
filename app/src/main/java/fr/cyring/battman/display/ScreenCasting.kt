package fr.cyring.battman.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import fr.cyring.battman.R
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.appendInlineIcon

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

    fun buildScreenCasting(ctx: Context): AnnotatedString {
        val cast = if (isActive(ctx))
        {
            buildAnnotatedString {
                appendInlineIcon(IG.CAST, ctx.getString(R.string._cast_))
                append(' ')
                append(ctx.getString(R.string.activated))
            }
        } else {
            AnnotatedString(ctx.getString(R.string.deactivated))
        }
        return cast
    }
}