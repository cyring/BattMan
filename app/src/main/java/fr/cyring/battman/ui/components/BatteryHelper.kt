package fr.cyring.battman.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.util.DisplayMetrics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.core.graphics.createBitmap
import fr.cyring.battman.CentralColor
import fr.cyring.battman.R
import fr.cyring.battman.CentralFont
import fr.cyring.battman.Controller
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.glyphVectorFor

@Composable
fun BatteryHeader(
    context: Context,
    controller: Controller,
    centralColor: CentralColor,
    fontConfig: CentralFont,
    onOpenDrawer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onOpenDrawer
        ) {
            Icon(
                imageVector = glyphVectorFor(IG.MENU),
                contentDescription = stringResource(R.string.cd_open_menu),
                tint = centralColor.ui.action
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = fontConfig.appStyle.title,
                color = centralColor.ui.primary,
                letterSpacing = 0.15.em
            )
            Text(
                text = stringResource(R.string.subtitle),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    maxFontSize = fontConfig.appStyle.subTitle.fontSize
                ),
                textAlign = TextAlign.Center,
                style = fontConfig.appStyle.subTitle,
                color = centralColor.ui.secondary
            )
        }
        IconButton(
            onClick = {
                controller.refreshReport(context)
            }
        ) {
            Icon(
                imageVector = glyphVectorFor(IG.REFRESH),
                contentDescription = stringResource(R.string.cd_refresh_report),
                tint = centralColor.ui.action
            )
        }
    }
}

enum class DensityBucket(val dpi: Int, val widthPx: Int, val heightPx: Int) {
    MDPI(DisplayMetrics.DENSITY_DEFAULT, 24, 24),
    HDPI(DisplayMetrics.DENSITY_HIGH, 36, 36),
    XHDPI(DisplayMetrics.DENSITY_XHIGH, 48, 48),
    XXHDPI(DisplayMetrics.DENSITY_XXHIGH, 72, 72),
    XXXHDPI(DisplayMetrics.DENSITY_XXXHIGH, 96, 96);

    companion object {
        fun fromDpi(dpi: Int): DensityBucket = when {
            dpi >= XXXHDPI.dpi -> XXXHDPI
            dpi >= XXHDPI.dpi -> XXHDPI
            dpi >= XHDPI.dpi -> XHDPI
            dpi >= HDPI.dpi -> HDPI
            else -> MDPI
        }
        fun lookUp(context: Context): DensityBucket =
            fromDpi(context.resources.configuration.densityDpi)
    }
}

fun makeBatteryIcon(context: Context, percent: Int): Icon {
    val text = percent.toString()
    val bucket = DensityBucket.lookUp(context)
    val heightPx = (bucket.heightPx * context.resources.displayMetrics.density).toInt().coerceAtLeast(24)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = heightPx * 1.0f
    }
    val widthPx = paint.measureText(text).toInt().coerceAtLeast(bucket.widthPx)
    val bitmap = createBitmap(widthPx, heightPx)
    val canvas = Canvas(bitmap)

    val yPos = (canvas.height / 2f) - ((paint.descent() + paint.ascent()) / 2f)
    canvas.drawText(text, canvas.width / 2f, yPos, paint)

    return Icon.createWithBitmap(bitmap)
}