package com.munchkin.tracker.presentation.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import com.munchkin.tracker.ui.theme.TableCenter
import com.munchkin.tracker.ui.theme.TableEdge
import com.munchkin.tracker.ui.theme.TableMid
import kotlin.random.Random

private const val TEXTURE_SIDE = 192

private val FeltTexture by lazy {
    val random = Random(7)
    val bitmap = Bitmap.createBitmap(TEXTURE_SIDE, TEXTURE_SIDE, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply { strokeWidth = 2f }
    repeat(2600) {
        val x = random.nextFloat() * TEXTURE_SIDE
        val y = random.nextFloat() * TEXTURE_SIDE
        paint.color = if (random.nextBoolean()) 0x14FFFFFF else 0x24000000
        canvas.drawLine(x, y, x + random.nextFloat() * 4f, y + 1.5f, paint)
    }
    bitmap.asImageBitmap()
}

@Composable
fun TableBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TableCenter, TableMid, TableEdge)
                )
            )
            .drawWithCache {
                val texture = ShaderBrush(
                    ImageShader(FeltTexture, TileMode.Repeated, TileMode.Repeated)
                )
                onDrawBehind {
                    drawRect(texture)
                }
            }
    )
}
