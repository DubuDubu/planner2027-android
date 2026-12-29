package kr.planner2027.ondevice.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kr.planner2027.ondevice.model.PlannerTab
import kr.planner2027.ondevice.ui.screens.CareScreen
import kr.planner2027.ondevice.ui.screens.TodayScreen
import kr.planner2027.ondevice.ui.screens.WeekScreen
import kr.planner2027.ondevice.ui.screens.YearScreen
import kr.planner2027.ondevice.ui.theme.Ink
import kr.planner2027.ondevice.ui.theme.PaperBg
import kr.planner2027.ondevice.ui.theme.StampRed
import kr.planner2027.ondevice.ui.theme.WarmYellow

@Composable
fun PlannerApp(
    plannerViewModel: PlannerViewModel = viewModel()
) {
    val uiState by plannerViewModel.uiState.collectAsState()

    LaunchedEffect(uiState.statusBanner) {
        if (uiState.statusBanner != null) {
            delay(3200)
            plannerViewModel.showBanner(null)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperBg)
            .statusBarsPadding(),
        containerColor = PaperBg,
        bottomBar = {
            EditorialBottomTabBar(
                activeTab = uiState.activeTab,
                onSelectTab = { plannerViewModel.selectTab(it) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                if (maxWidth >= 900.dp) {
                    // Tablet / wide landscape two-pane layout
                    Row(modifier = Modifier.fillMaxSize()) {
                        when (uiState.activeTab) {
                            PlannerTab.DAY, PlannerTab.CARE -> {
                                TodayScreen(
                                    uiState = uiState,
                                    viewModel = plannerViewModel,
                                    modifier = Modifier.weight(1f)
                                )
                                CareScreen(
                                    uiState = uiState,
                                    viewModel = plannerViewModel,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            PlannerTab.WEEK, PlannerTab.YEAR -> {
                                WeekScreen(
                                    uiState = uiState,
                                    viewModel = plannerViewModel,
                                    modifier = Modifier.weight(1.15f)
                                )
                                YearScreen(
                                    uiState = uiState,
                                    viewModel = plannerViewModel,
                                    modifier = Modifier.weight(0.85f)
                                )
                            }
                        }
                    }
                } else {
                    when (uiState.activeTab) {
                        PlannerTab.DAY -> TodayScreen(uiState = uiState, viewModel = plannerViewModel)
                        PlannerTab.CARE -> CareScreen(uiState = uiState, viewModel = plannerViewModel)
                        PlannerTab.WEEK -> WeekScreen(uiState = uiState, viewModel = plannerViewModel)
                        PlannerTab.YEAR -> YearScreen(uiState = uiState, viewModel = plannerViewModel)
                    }
                }
            }

            // Status / Toast Banner
            AnimatedVisibility(
                visible = uiState.statusBanner != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    color = Ink,
                    shape = RoundedCornerShape(8.dp),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { plannerViewModel.showBanner(null) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .background(WarmYellow, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp)
                        )
                        Text(
                            text = uiState.statusBanner.orEmpty(),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dark navy bottom tab bar ("오늘 / 챙기기 / 이번 주 / 올해") with stamp-red top active bar
 * matching the original planner2027 mobile tab bar.
 */
@Composable
private fun EditorialBottomTabBar(
    activeTab: PlannerTab,
    onSelectTab: (PlannerTab) -> Unit
) {
    Surface(
        color = Ink,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(56.dp)
        ) {
            PlannerTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectTab(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.5.dp)
                            .background(if (selected) StampRed else Color.Transparent)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                            color = if (selected) Color.White else Color(0xFF9AA3B8)
                        )
                    }
                }
            }
        }
    }
}
