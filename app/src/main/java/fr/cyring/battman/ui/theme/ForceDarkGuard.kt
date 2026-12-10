package fr.cyring.battman.ui.theme
/*TODO: XIAOMI*/
import android.app.Activity
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView

object ForceDarkGuard {
    val LightReportSurface = Color(0xFFF6F7FB) // [BattMan] Light report surface
    val LightReportText = Color(0xFF1F2430)    // [BattMan] Light report text

    fun applyToActivity(activity: Activity) { // [BattMan] Call in MainActivity.onCreate
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activity.window?.decorView?.isForceDarkAllowed = false
        }
    }
}

@Composable
fun DisableForceDarkOnView() { // [BattMan] Call at top of root/report @Composable
    val view = LocalView.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        SideEffect {
            view.isForceDarkAllowed = false
        }
    }
}