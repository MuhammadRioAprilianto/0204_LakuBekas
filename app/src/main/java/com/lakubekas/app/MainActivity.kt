package com.lakubekas.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lakubekas.app.ui.navigation.LakuBekasAppRoot
import com.lakubekas.app.ui.theme.LakuBekasTheme

/** Satu-satunya Activity. Seluruh layar adalah Composable yang diatur Navigation Compose. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
        )
        super.onCreate(savedInstanceState)
        setContent {
            LakuBekasTheme {
                LakuBekasAppRoot()
            }
        }
    }
}
