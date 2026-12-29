package kr.planner2027.ondevice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kr.planner2027.ondevice.ui.PlannerApp
import kr.planner2027.ondevice.ui.theme.Planner2027Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.parseColor("#FBFBF9"),
                android.graphics.Color.parseColor("#141A2B")
            ),
            navigationBarStyle = SystemBarStyle.dark(
                android.graphics.Color.parseColor("#141A2B")
            )
        )
        setContent {
            Planner2027Theme {
                PlannerApp()
            }
        }
    }
}
