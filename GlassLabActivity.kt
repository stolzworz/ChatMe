package app.chatme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

/**
 * 调试用：三组"苹果风"液态玻璃参数对比。
 * 只存在于 debug 构建。
 */
class GlassLabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GlassLab() }
    }
}

@Composable
private fun GlassLab() {
    val backdrop = rememberLayerBackdrop()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().layerBackdrop(backdrop),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(20) { index ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF6C5CE7),
                                    Color(0xFF00BEDC),
                                    Color(0xFFFF6B9A),
                                    Color(0xFFFFC46B),
                                ),
                            ),
                            RoundedCornerShape(14.dp),
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("内容块 #$index —— 观察边缘折射的锐度", color = Color.White, fontSize = 14.sp)
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            AppleSample(backdrop, "顶栏岛 46% / blur 18", blurR = 18f, band = 34f, amount = 76f, tint = 0.46f)
            AppleSample(backdrop, "底栏 38% / blur 18", blurR = 18f, band = 18f, amount = 96f, tint = 0.38f)
        }
    }
}

@Composable
private fun AppleSample(
    backdrop: Backdrop,
    label: String,
    blurR: Float,
    band: Float,
    amount: Float,
    tint: Float,
) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    blur(radius = blurR)
                    lens(
                        refractionHeight = band,
                        refractionAmount = amount,
                        depthEffect = true,
                        chromaticAberration = true,
                    )
                },
                highlight = {
                    Highlight(
                        width = 2.dp,
                        blurRadius = 12.dp,
                        alpha = 1f,
                        style = HighlightStyle.Default(
                            color = Color.White.copy(alpha = 0.55f),
                            angle = 60f,
                            falloff = 1.5f,
                        ),
                    )
                },
                shadow = { Shadow.Default },
                innerShadow = { InnerShadow.Default },
                onDrawSurface = { drawRect(Color(0xFF08080C).copy(alpha = tint)) },
            )
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).background(Color(0xFF7C6CFF), CircleShape))
        Spacer(Modifier.width(12.dp))
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}
