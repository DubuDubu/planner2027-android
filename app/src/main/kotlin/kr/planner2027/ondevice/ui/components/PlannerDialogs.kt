package kr.planner2027.ondevice.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import kr.planner2027.ondevice.domain.KoreanPlannerParser
import kr.planner2027.ondevice.model.BaseRoutine
import kr.planner2027.ondevice.model.CareConfig
import kr.planner2027.ondevice.model.GoalItem
import kr.planner2027.ondevice.model.PreciousPerson
import kr.planner2027.ondevice.model.ScheduleItem
import kr.planner2027.ondevice.model.SleepBlock
import kr.planner2027.ondevice.model.WorkBlock
import kr.planner2027.ondevice.ui.theme.Ink
import kr.planner2027.ondevice.ui.theme.MutedInk
import kr.planner2027.ondevice.ui.theme.PlannerCategory
import kr.planner2027.ondevice.ui.theme.SheetBg
import kr.planner2027.ondevice.ui.theme.SoftLine
import kr.planner2027.ondevice.ui.theme.StampRed
import kr.planner2027.ondevice.ui.theme.StrongLine
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditorDialog(
    initialItem: ScheduleItem?,
    defaultDate: LocalDate,
    defaultStartMinutes: Int? = 540,
    onDismiss: () -> Unit,
    onSave: (ScheduleItem) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val isEditing = initialItem != null && initialItem.id.isNotBlank()
    var title by remember { mutableStateOf(initialItem?.title.orEmpty()) }
    var type by remember { mutableStateOf(initialItem?.type ?: "date") }

    val parsedInitialDate = remember(initialItem, defaultDate) {
        initialItem?.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: defaultDate
    }
    var month by remember { mutableIntStateOf(parsedInitialDate.monthValue) }
    var dayOfMonth by remember {
        mutableIntStateOf(initialItem?.dom ?: parsedInitialDate.dayOfMonth)
    }
    var selectedDays by remember {
        mutableStateOf(
            initialItem?.days?.ifEmpty { null }
                ?: listOf(KoreanHolidays2027.dayIndexMon0(defaultDate))
        )
    }
    var isAllDay by remember {
        mutableStateOf(if (initialItem != null) initialItem.start == null else defaultStartMinutes == null)
    }
    var startMin by remember {
        mutableIntStateOf(initialItem?.start ?: defaultStartMinutes ?: 540)
    }
    var durationMin by remember { mutableIntStateOf(initialItem?.dur ?: 60) }
    var dday by remember { mutableStateOf(initialItem?.dday ?: false) }
    // null means auto-detect category from title
    var selectedCatKey by remember { mutableStateOf<String?>(initialItem?.cat) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetBg,
        title = {
            Text(
                text = if (isEditing) "할 일 고치기" else "일정 넣기",
                fontWeight = FontWeight.Black,
                color = Ink
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mode toggle: 이날만 / 매주 / 매월
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("date" to "이날만", "week" to "매주", "month" to "매월").forEach { (k, label) ->
                        val active = type == k
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) Ink else SheetBg)
                                .border(1.2.dp, if (active) Ink else SoftLine, RoundedCornerShape(6.dp))
                                .clickable { type = k }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else Ink
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("할 일 이름") },
                    placeholder = { Text("예: 러닝, 영어 공부, 제주도 여행") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                when (type) {
                    "date" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NumberStepperChip(
                                label = "${month}월",
                                onMinus = { month = if (month <= 1) 12 else month - 1 },
                                onPlus = { month = if (month >= 12) 1 else month + 1 },
                                modifier = Modifier.weight(1f)
                            )
                            val maxDay = LocalDate.of(2027, month, 1).lengthOfMonth()
                            NumberStepperChip(
                                label = "${dayOfMonth.coerceAtMost(maxDay)}일",
                                onMinus = {
                                    dayOfMonth = if (dayOfMonth <= 1) maxDay else dayOfMonth - 1
                                },
                                onPlus = {
                                    dayOfMonth = if (dayOfMonth >= maxDay) 1 else dayOfMonth + 1
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("디데이 목록에도 표시", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Switch(checked = dday, onCheckedChange = { dday = it })
                        }
                    }
                    "week" -> {
                        Text("요일 고르기", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MutedInk)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KoreanHolidays2027.dayLabels.forEachIndexed { idx, dLabel ->
                                val active = selectedDays.contains(idx)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) Ink else SheetBg)
                                        .border(1.dp, if (active) Ink else SoftLine, RoundedCornerShape(6.dp))
                                        .clickable {
                                            selectedDays = if (active && selectedDays.size > 1) {
                                                selectedDays - idx
                                            } else {
                                                (selectedDays + idx).distinct().sorted()
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else Ink
                                    )
                                }
                            }
                        }
                    }
                    "month" -> {
                        NumberStepperChip(
                            label = "매월 ${dayOfMonth.coerceIn(1, 31)}일",
                            onMinus = { dayOfMonth = (dayOfMonth - 1).coerceAtLeast(1) },
                            onPlus = { dayOfMonth = (dayOfMonth + 1).coerceAtMost(31) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // All-day toggle & time picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("시간 정하지 않음 (종일)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
                }

                if (!isAllDay) {
                    NumberStepperChip(
                        label = "시작 ${KoreanHolidays2027.formatMinutes(startMin)}",
                        onMinus = { startMin = (startMin - 30 + 1440) % 1440 },
                        onPlus = { startMin = (startMin + 30) % 1440 },
                        modifier = Modifier.fillMaxWidth()
                    )
                    NumberStepperChip(
                        label = "길이 ${durationMin}분",
                        onMinus = { durationMin = (durationMin - 10).coerceAtLeast(10) },
                        onPlus = { durationMin = (durationMin + 10).coerceAtMost(480) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Category selector
                Text("색깔 분류", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MutedInk)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val autoSelected = selectedCatKey == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (autoSelected) Ink else SheetBg)
                            .border(1.dp, if (autoSelected) Ink else SoftLine, RoundedCornerShape(6.dp))
                            .clickable { selectedCatKey = null }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "자동",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (autoSelected) Color.White else Ink
                        )
                    }
                    PlannerCategory.userSelectable.forEach { cat ->
                        val active = selectedCatKey == cat.key
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) cat.color.copy(alpha = 0.22f) else SheetBg)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) StrongLine else SoftLine,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { selectedCatKey = cat.key }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(cat.color)
                            )
                            Text(cat.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
                        }
                    }
                }

                if (isEditing && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete(initialItem.id)
                            onDismiss()
                        }
                    ) {
                        Text("이 일정 지우기", color = StampRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            PlannerInkButton(
                text = "저장",
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) return@PlannerInkButton
                    val resolvedCat = selectedCatKey ?: KoreanPlannerParser.classifyCategory(cleanTitle)
                    val maxD = LocalDate.of(2027, month, 1).lengthOfMonth()
                    val resolvedDate = LocalDate.of(2027, month, dayOfMonth.coerceIn(1, maxD))
                    val saved = ScheduleItem(
                        id = initialItem?.id.orEmpty(),
                        title = cleanTitle,
                        type = type,
                        cat = resolvedCat,
                        date = if (type == "date") resolvedDate.toString() else null,
                        days = if (type == "week") selectedDays else emptyList(),
                        dom = if (type == "month") dayOfMonth.coerceIn(1, 31) else null,
                        start = if (isAllDay) null else startMin,
                        dur = durationMin,
                        dday = if (type == "date") dday else false,
                        parentId = initialItem?.parentId
                    )
                    onSave(saved)
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("닫기", color = MutedInk, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun BaseRoutineDialog(
    current: BaseRoutine,
    onDismiss: () -> Unit,
    onSave: (BaseRoutine) -> Unit
) {
    var sleepStart by remember { mutableIntStateOf(current.sleep.start) }
    var sleepEnd by remember { mutableIntStateOf(current.sleep.end) }
    var workEnabled by remember { mutableStateOf(current.work.enabled) }
    var workLabel by remember { mutableStateOf(current.work.label) }
    var workStart by remember { mutableIntStateOf(current.work.start) }
    var workEnd by remember { mutableIntStateOf(current.work.end) }
    var workDays by remember { mutableStateOf(current.work.days) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetBg,
        title = {
            Text("기본 하루 바꾸기", fontWeight = FontWeight.Black, color = Ink)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("꿈나라 (잠자는 시간)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                NumberStepperChip(
                    label = "취침 ${KoreanHolidays2027.formatMinutes(sleepStart)}",
                    onMinus = { sleepStart = (sleepStart - 30 + 1440) % 1440 },
                    onPlus = { sleepStart = (sleepStart + 30) % 1440 },
                    modifier = Modifier.fillMaxWidth()
                )
                NumberStepperChip(
                    label = "기상 ${KoreanHolidays2027.formatMinutes(sleepEnd)}",
                    onMinus = { sleepEnd = (sleepEnd - 30 + 1440) % 1440 },
                    onPlus = { sleepEnd = (sleepEnd + 30) % 1440 },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("낮 고정 시간 (공휴일 자동 제외)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Switch(checked = workEnabled, onCheckedChange = { workEnabled = it })
                }
                if (workEnabled) {
                    OutlinedTextField(
                        value = workLabel,
                        onValueChange = { workLabel = it },
                        label = { Text("이름 (예: 일·학교, 회사, 수업)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    NumberStepperChip(
                        label = "시작 ${KoreanHolidays2027.formatMinutes(workStart)}",
                        onMinus = { workStart = (workStart - 30).coerceAtLeast(0) },
                        onPlus = { workStart = (workStart + 30).coerceAtMost(1410) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    NumberStepperChip(
                        label = "끝 ${KoreanHolidays2027.formatMinutes(workEnd)}",
                        onMinus = { workEnd = (workEnd - 30).coerceAtLeast(30) },
                        onPlus = { workEnd = (workEnd + 30).coerceAtMost(1440) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KoreanHolidays2027.dayLabels.forEachIndexed { idx, label ->
                            val active = workDays.contains(idx)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) Ink else SheetBg)
                                    .border(1.dp, if (active) Ink else SoftLine, RoundedCornerShape(6.dp))
                                    .clickable {
                                        workDays = if (active) workDays - idx else (workDays + idx).sorted()
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else Ink
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            PlannerInkButton(
                text = "저장",
                onClick = {
                    onSave(
                        BaseRoutine(
                            sleep = SleepBlock(start = sleepStart, end = sleepEnd),
                            work = WorkBlock(
                                enabled = workEnabled,
                                label = workLabel.trim().ifEmpty { "일·학교" },
                                start = workStart,
                                end = workEnd,
                                days = workDays
                            )
                        )
                    )
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("닫기", color = MutedInk, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun CareConfigDialog(
    current: CareConfig,
    onDismiss: () -> Unit,
    onSave: (CareConfig) -> Unit
) {
    var waterTarget by remember { mutableIntStateOf(current.water) }
    var readTarget by remember { mutableIntStateOf(current.read) }
    var pillsText by remember { mutableStateOf(current.pills.joinToString("\n")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetBg,
        title = {
            Text("오늘 챙기기 고치기", fontWeight = FontWeight.Black, color = Ink)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberStepperChip(
                    label = "하루 물 목표 ${waterTarget}잔",
                    onMinus = { waterTarget = (waterTarget - 1).coerceAtLeast(1) },
                    onPlus = { waterTarget = (waterTarget + 1).coerceAtMost(20) },
                    modifier = Modifier.fillMaxWidth()
                )
                NumberStepperChip(
                    label = "하루 책 목표 ${readTarget}쪽",
                    onMinus = { readTarget = (readTarget - 5).coerceAtLeast(5) },
                    onPlus = { readTarget = (readTarget + 5).coerceAtMost(300) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pillsText,
                    onValueChange = { pillsText = it },
                    label = { Text("영양제 목록 (줄바꿈으로 구분)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            PlannerInkButton(
                text = "저장",
                onClick = {
                    val parsedPills = pillsText.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .ifEmpty { listOf("비타민") }
                    onSave(CareConfig(water = waterTarget, read = readTarget, pills = parsedPills))
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("닫기", color = MutedInk, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun GoalEditorDialog(
    initialGoal: GoalItem?,
    onDismiss: () -> Unit,
    onSave: (GoalItem) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val isEditing = initialGoal != null && initialGoal.id.isNotBlank()
    var title by remember { mutableStateOf(initialGoal?.title.orEmpty()) }
    var currentStr by remember { mutableStateOf((initialGoal?.current ?: 0).toString()) }
    var targetStr by remember { mutableStateOf((initialGoal?.target ?: 12).toString()) }
    var unit by remember { mutableStateOf(initialGoal?.unit ?: "권") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetBg,
        title = {
            Text(
                text = if (isEditing) "올해 목표 고치기" else "올해 목표 넣기",
                fontWeight = FontWeight.Black,
                color = Ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("목표 이름") },
                    placeholder = { Text("예: 책 24권 읽기") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentStr,
                        onValueChange = { currentStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("지금") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetStr,
                        onValueChange = { targetStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("목표 숫자") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("단위") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                if (isEditing && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete(initialGoal.id)
                            onDismiss()
                        }
                    ) {
                        Text("이 목표 지우기", color = StampRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            PlannerInkButton(
                text = "저장",
                onClick = {
                    val cleanTitle = title.trim()
                    val target = (targetStr.toIntOrNull() ?: 0).coerceAtLeast(1)
                    if (cleanTitle.isEmpty()) return@PlannerInkButton
                    val current = (currentStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                    val cleanUnit = unit.trim().ifEmpty { "개" }
                    val step = if (target >= 100) 10 else 1
                    onSave(
                        GoalItem(
                            id = initialGoal?.id.orEmpty(),
                            title = cleanTitle,
                            current = current,
                            target = target,
                            unit = cleanUnit,
                            step = initialGoal?.step ?: step,
                            cat = initialGoal?.cat ?: KoreanPlannerParser.classifyCategory(cleanTitle)
                        )
                    )
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("닫기", color = MutedInk, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun PreciousPersonDialog(
    initialPerson: PreciousPerson?,
    onDismiss: () -> Unit,
    onSave: (PreciousPerson) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val isEditing = initialPerson != null && initialPerson.id.isNotBlank()
    var name by remember { mutableStateOf(initialPerson?.name.orEmpty()) }
    var memo by remember { mutableStateOf(initialPerson?.memo.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetBg,
        title = {
            Text(
                text = if (isEditing) "소중한 사람 고치기" else "소중한 사람 넣기",
                fontWeight = FontWeight.Black,
                color = Ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("이름") },
                    placeholder = { Text("예: 엄마, 민수") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("메모 (날짜를 적으면 디데이 자동 등록)") },
                    placeholder = { Text("예: 5월 21일 생신, 좋아하는 꽃 프리지아") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isEditing && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete(initialPerson.id)
                            onDismiss()
                        }
                    ) {
                        Text("목록에서 지우기", color = StampRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            PlannerInkButton(
                text = "저장",
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) return@PlannerInkButton
                    onSave(
                        PreciousPerson(
                            id = initialPerson?.id.orEmpty(),
                            name = cleanName,
                            memo = memo.trim(),
                            lastContactDate = initialPerson?.lastContactDate
                        )
                    )
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("닫기", color = MutedInk, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun NumberStepperChip(
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(1.2.dp, SoftLine, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PlannerOutlineButton(text = "−", onClick = onMinus)
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
        PlannerOutlineButton(text = "+", onClick = onPlus)
    }
}
