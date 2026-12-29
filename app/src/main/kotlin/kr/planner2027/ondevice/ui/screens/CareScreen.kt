package kr.planner2027.ondevice.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import kr.planner2027.ondevice.model.DailyCareLog
import kr.planner2027.ondevice.ui.PlannerUiState
import kr.planner2027.ondevice.ui.PlannerViewModel
import kr.planner2027.ondevice.ui.components.CareConfigDialog
import kr.planner2027.ondevice.ui.components.EditorialSectionCard
import kr.planner2027.ondevice.ui.components.MoodFaceBadge
import kr.planner2027.ondevice.ui.components.PlannerCheckbox
import kr.planner2027.ondevice.ui.components.PlannerInkButton
import kr.planner2027.ondevice.ui.components.PlannerOutlineButton
import kr.planner2027.ondevice.ui.components.WaterWaveTankCanvas
import kr.planner2027.ondevice.ui.theme.Ink
import kr.planner2027.ondevice.ui.theme.MoodLevel
import kr.planner2027.ondevice.ui.theme.MutedInk
import kr.planner2027.ondevice.ui.theme.PaperBg
import kr.planner2027.ondevice.ui.theme.PlannerCategory
import kr.planner2027.ondevice.ui.theme.SoftLine
import kotlin.math.roundToInt

@Composable
fun CareScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    modifier: Modifier = Modifier
) {
    val date = uiState.selectedDate
    val careConfig = uiState.planner.care
    val dailyLog = uiState.planner.log[date.toString()] ?: DailyCareLog()
    val totalYearlyPages = remember(uiState.planner.log) {
        uiState.planner.log.entries
            .filter { it.key.startsWith("2027-") }
            .sumOf { it.value.read }
    }

    var showConfigModal by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        EditorialSectionCard(
            title = "오늘 챙기기",
            subtitle = "${date.monthValue}월 ${date.dayOfMonth}일 (${KoreanHolidays2027.koreanDayShort(date)}) 기록",
            headerAction = {
                PlannerOutlineButton(text = "‹", onClick = { viewModel.shiftDateDays(-1) })
                PlannerOutlineButton(text = "›", onClick = { viewModel.shiftDateDays(1) })
                PlannerOutlineButton(text = "고치기", onClick = { showConfigModal = true })
            }
        ) {
            Text(
                text = "물, 영양제, 오늘 기분과 한 줄, 잠, 독서 기록이 올해 365칸과 자동 연동돼요.",
                fontSize = 12.sp,
                color = MutedInk
            )
        }

        // 1. Water wave tank ("물")
        EditorialSectionCard(
            title = "물",
            subtitle = "하루 목표 ${careConfig.water}잔",
            headerAction = {
                PlannerOutlineButton(
                    text = "−1",
                    onClick = { viewModel.adjustWater(date, -1) }
                )
                PlannerInkButton(
                    text = "+1",
                    onClick = { viewModel.adjustWater(date, 1) }
                )
            }
        ) {
            WaterWaveTankCanvas(
                cups = dailyLog.water,
                targetCups = careConfig.water,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            )
        }

        // 2. Supplements ("영양제")
        EditorialSectionCard(
            title = "영양제",
            subtitle = "${careConfig.pills.size}개 중 ${dailyLog.pill.count { it }}개 챙겼어요"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                careConfig.pills.forEachIndexed { idx, pillName ->
                    val checked = dailyLog.pill.getOrElse(idx) { false }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (checked) PaperBg else androidx.compose.ui.graphics.Color.White)
                            .border(1.dp, SoftLine, RoundedCornerShape(8.dp))
                            .clickable { viewModel.toggleSupplement(date, idx) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlannerCheckbox(
                            checked = checked,
                            accentColor = PlannerCategory.MOVE.color,
                            onToggle = { viewModel.toggleSupplement(date, idx) }
                        )
                        Text(
                            text = pillName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (checked) MutedInk else Ink
                        )
                    }
                }
            }
        }

        // 3. Mood + One-liner ("오늘 기분" + "오늘 한 줄")
        EditorialSectionCard(
            title = "오늘 기분",
            subtitle = "기분을 고르면 올해 [기분 365칸]이 바로 색칠돼요"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MoodLevel.entries.forEach { mood ->
                    MoodFaceBadge(
                        mood = mood,
                        selected = dailyLog.mood == mood.key,
                        onClick = { viewModel.selectMood(date, mood.key) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = dailyLog.line,
                onValueChange = { viewModel.updateOneLiner(date, it) },
                label = { Text("오늘 한 줄 (${dailyLog.line.length}/60)") },
                placeholder = { Text("오늘 하루를 짧게 한 줄로 남겨 보세요") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 4. Sleep hours ("잠")
        val sleepVal = dailyLog.sleep ?: 7.0f
        EditorialSectionCard(
            title = "잠",
            subtitle = if (dailyLog.sleep == null) "슬라이더를 움직여 수면 시간을 기록해요"
            else "오늘 ${formatSleepHours(sleepVal)} 잤어요"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0시간", fontSize = 12.sp, color = MutedInk)
                Text(
                    text = formatSleepHours(sleepVal),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Ink
                )
                Text("12시간", fontSize = 12.sp, color = MutedInk)
            }
            Slider(
                value = sleepVal,
                onValueChange = { viewModel.updateSleepHours(date, it) },
                valueRange = 0f..12f,
                steps = 23,
                colors = SliderDefaults.colors(
                    thumbColor = Ink,
                    activeTrackColor = PlannerCategory.SLEEP.color,
                    inactiveTrackColor = SoftLine
                )
            )
        }

        // 5. Reading ("책")
        val readRatio = (dailyLog.read.toFloat() / careConfig.read.coerceAtLeast(1)).coerceIn(0f, 1f)
        EditorialSectionCard(
            title = "책",
            subtitle = "올해 모두 ${totalYearlyPages}쪽 읽었어요",
            headerAction = {
                PlannerOutlineButton(
                    text = "−5쪽",
                    onClick = { viewModel.adjustReadingPages(date, -5) }
                )
                PlannerInkButton(
                    text = "+5쪽",
                    onClick = { viewModel.adjustReadingPages(date, 5) }
                )
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("오늘 읽은 쪽수", fontSize = 13.sp, color = MutedInk)
                Text(
                    text = "${dailyLog.read} / ${careConfig.read}쪽",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = Ink
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PaperBg)
                    .border(1.dp, SoftLine, RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(readRatio)
                        .fillMaxHeight()
                        .background(PlannerCategory.BRAIN.color)
                )
            }
        }
    }

    if (showConfigModal) {
        CareConfigDialog(
            current = careConfig,
            onDismiss = { showConfigModal = false },
            onSave = { viewModel.updateCareConfig(it) }
        )
    }
}

private fun formatSleepHours(value: Float): String {
    val doubled = (value * 2f).roundToInt()
    return if (doubled % 2 == 0) "${doubled / 2}시간" else "${doubled / 2}시간 30분"
}
