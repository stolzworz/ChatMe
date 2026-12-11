package app.chatme

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.chatme.ui.ChatMeTheme
import app.chatme.ui.Root

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 界面固定深色：状态栏 / 导航栏图标必须是浅色，否则在浅色模式下图标会看不见
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val app = application as ChatMeApp
        setContent {
            ChatMeTheme {
                Root(app)
            }
        }
    }
}
