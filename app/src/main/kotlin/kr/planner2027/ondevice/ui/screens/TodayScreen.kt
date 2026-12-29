package kr.planner2027.ondevice.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import kr.planner2027.ondevice.model.ScheduleItem
import kr.planner2027.ondevice.ui.PlannerUiState
import kr.planner2027.ondevice.ui.PlannerViewModel
import kr.planner2027.ondevice.ui.components.BaseRoutineDialog
import kr.planner2027.ondevice.ui.components.CategoryDot
import kr.planner2027.ondevice.ui.components.CircularTimetableCanvas
import kr.planner2027.ondevice.ui.components.EditorialSectionCard
import kr.planner2027.ondevice.ui.components.PlannerCheckbox
import kr.planner2027.ondevice.ui.components.PlannerInkButton
import kr.planner2027.ondevice.ui.components.PlannerOutlineButton
import kr.planner2027.ondevice.ui.components.ScheduleEditorDialog
import kr.planner2027.ondevice.ui.theme.Ink
import kr.planner2027.ondevice.ui.theme.MutedInk
import kr.planner2027.ondevice.ui.theme.PaperBg
import kr.planner2027.ondevice.ui.theme.PlannerCategory
import kr.planner2027.ondevice.ui.theme.SheetBg
import kr.planner2027.ondevice.ui.theme.SoftLine
import kr.planner2027.ondevice.ui.theme.StampRed
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    modifier: Modifier = Modifier
) {
    val date = uiState.selectedDate
    val holiday = KoreanHolidays2027.holidayName(date)
    val remainingDays = KoreanHolidays2027.remainingDaysIn2027(date)
    val dayItems = remember(uiState.planner.items, date) {
        uiState.planner.items
            .filter { it.occursOn(date) }
            .sortedWith(compareBy<ScheduleItem> { it.start ?: -1 }.thenBy { it.title })
    }

    var showBaseRoutineModal by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ScheduleItem?>(null) }
    var creatingNewItem by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.appendDictatedSpeech(spoken)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Date Header Card
        EditorialSectionCard(
            title = "${date.monthValue}월 ${date.dayOfMonth}일 (${KoreanHolidays2027.koreanDayShort(date)})",
            subtitle = "2027 말로 쓰는 플래너 · 올해 ${remainingDays}일 남음",
            headerAction = {
                PlannerOutlineButton(text = "‹", onClick = { viewModel.shiftDateDays(-1) })
                PlannerOutlineButton(text = "오늘", onClick = { viewModel.jumpToToday() })
                PlannerOutlineButton(text = "›", onClick = { viewModel.shiftDateDays(1) })
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (holiday != null) {
                    Text(
                        text = "공휴일 · $holiday (일·학교 시간 자동 쉬는 날)",
                        color = StampRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "적은 내용은 서버 없이 이 기기 안에만 저장돼요.",
                        color = MutedInk,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 2. Natural-Language Input Card ("말로 쓰는 2027 플래너")
        EditorialSectionCard(
            title = "말로 쓰면 알아서 나눠 줘요",
            subtitle = "휴대폰 키보드 마이크나 [말하기] 버튼으로 말해도 돼요"
        ) {
            if (uiState.lastParsedSummary.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PaperBg, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("할 일", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MutedInk, modifier = Modifier.weight(1.2f))
                        Text("요일·날짜", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MutedInk, modifier = Modifier.weight(0.9f))
                        Text("시간", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MutedInk, modifier = Modifier.weight(0.8f))
                    }
                    uiState.lastParsedSummary.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1.2f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CategoryDot(catKey = row.cat)
                                Text(row.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                            }
                            Text(row.whenLabel, fontSize = 12.sp, color = Ink, modifier = Modifier.weight(0.9f))
                            Text(row.timeLabel, fontSize = 12.sp, color = MutedInk, modifier = Modifier.weight(0.8f))
                        }
                        HorizontalDivider(color = SoftLine)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        if (uiState.canUndoParse) {
                            PlannerOutlineButton(
                                text = "되돌리기",
                                onClick = { viewModel.undoLastParse() }
                            )
                        }
                        PlannerInkButton(
                            text = "더 말하기",
                            onClick = { viewModel.dismissParsedSummary() }
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = uiState.nlInput,
                    onValueChange = { viewModel.updateNlInput(it) },
                    placeholder = {
                        Text(
                            "화목 아침 7시에 러닝하고, 3월에 제주도 가고 싶어\n책 24권 읽기, 500만 원 모으기",
                            fontSize = 13.sp,
                            color = MutedInk
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Quick sample chips for easy testing on device
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "화목 아침 7시에 러닝",
                        "3월에 제주도 가고 싶어",
                        "책 24권 읽기",
                        "500만 원 모으기",
                        "10월 15일 건강검진"
                    ).forEach { sample ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(PaperBg)
                                .border(1.dp, SoftLine, RoundedCornerShape(14.dp))
                                .clickable { viewModel.appendDictatedSpeech(sample) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("+ $sample", fontSize = 11.sp, color = MutedInk, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlannerOutlineButton(
                        text = "말하기",
                        onClick = {
                            runCatching {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.KOREAN.toLanguageTag())
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "2027년 계획이나 루틴을 말씀해 주세요")
                                }
                                speechLauncher.launch(intent)
                            }.onFailure {
                                viewModel.showBanner("이 기기에서는 키보드의 마이크 버튼을 눌러 말씀해 주세요.")
                            }
                        }
                    )
                    PlannerInkButton(
                        text = "나눠 줘",
                        containerColor = StampRed,
                        contentColor = Color.White,
                        onClick = { viewModel.parseNaturalLanguage() }
                    )
                }
            }
        }

        // 3. 24-Hour Circular Timetable ("생활계획표")
        EditorialSectionCard(
            title = "생활계획표",
            subtitle = "24시간 원형 하루 계획표",
            headerAction = {
                PlannerOutlineButton(
                    text = "기본 하루 바꾸기",
                    onClick = { showBaseRoutineModal = true }
                )
            }
        ) {
            CircularTimetableCanvas(
                date = date,
                baseRoutine = uiState.planner.base,
                dayItems = dayItems,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(horizontal = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlannerCategory.entries.forEach { cat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CategoryDot(catKey = cat.key, size = 9.dp)
                        Text(cat.label, fontSize = 11.sp, color = MutedInk, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. Daily To-Do List ("할 일")
        val doneCount = dayItems.count { uiState.planner.done[it.doneKeyFor(date)] == true }
        EditorialSectionCard(
            title = "할 일",
            subtitle = if (dayItems.isEmpty()) "아직 오늘 할 일이 없어요"
            else "${dayItems.size}개 중 ${doneCount}개 했어요",
            headerAction = {
                PlannerOutlineButton(
                    text = "+ 일정 넣기",
                    onClick = { creatingNewItem = true }
                )
            }
        ) {
            if (dayItems.isEmpty()) {
                Text(
                    text = "위 입력창에 말로 적거나 [+ 일정 넣기]를 눌러 추가해 보세요.",
                    fontSize = 13.sp,
                    color = MutedInk
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dayItems.forEach { item ->
                        val isDone = uiState.planner.done[item.doneKeyFor(date)] == true
                        val cat = PlannerCategory.fromKey(item.cat)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDone) PaperBg else SheetBg)
                                .border(1.dp, SoftLine, RoundedCornerShape(8.dp))
                                .clickable { editingItem = item }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlannerCheckbox(
                                checked = isDone,
                                accentColor = cat.color,
                                onToggle = { viewModel.toggleItemDone(date, item.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDone) MutedInk else Ink,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                )
                                val timeText = if (item.start != null) {
                                    "${KoreanHolidays2027.formatMinutes(item.start)} · ${item.dur}분"
                                } else {
                                    "종일"
                                }
                                Text(
                                    text = "${cat.label} · $timeText",
                                    fontSize = 12.sp,
                                    color = MutedInk
                                )
                            }
                            CategoryDot(catKey = item.cat, size = 10.dp)
                        }
                    }
                }
            }
        }
    }

    if (showBaseRoutineModal) {
        BaseRoutineDialog(
            current = uiState.planner.base,
            onDismiss = { showBaseRoutineModal = false },
            onSave = { viewModel.updateBaseRoutine(it) }
        )
    }

    if (creatingNewItem) {
        ScheduleEditorDialog(
            initialItem = null,
            defaultDate = date,
            onDismiss = { creatingNewItem = false },
            onSave = { viewModel.upsertScheduleItem(it) }
        )
    }

    editingItem?.let { target ->
        ScheduleEditorDialog(
            initialItem = target,
            defaultDate = date,
            onDismiss = { editingItem = null },
            onSave = { viewModel.upsertScheduleItem(it) },
            onDelete = { viewModel.deleteScheduleItem(it) }
        )
    }
}
