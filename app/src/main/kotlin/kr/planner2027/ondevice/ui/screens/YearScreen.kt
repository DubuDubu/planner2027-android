package kr.planner2027.ondevice.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import kr.planner2027.ondevice.model.DDayExtractor
import kr.planner2027.ondevice.model.GoalItem
import kr.planner2027.ondevice.model.PlannerTab
import kr.planner2027.ondevice.model.PreciousPerson
import kr.planner2027.ondevice.ui.PlannerUiState
import kr.planner2027.ondevice.ui.PlannerViewModel
import kr.planner2027.ondevice.ui.components.EditorialSectionCard
import kr.planner2027.ondevice.ui.components.GoalEditorDialog
import kr.planner2027.ondevice.ui.components.PlannerCheckbox
import kr.planner2027.ondevice.ui.components.PlannerInkButton
import kr.planner2027.ondevice.ui.components.PlannerOutlineButton
import kr.planner2027.ondevice.ui.components.PreciousPersonDialog
import kr.planner2027.ondevice.ui.components.ReportGradeStampCell
import kr.planner2027.ondevice.ui.theme.Ink
import kr.planner2027.ondevice.ui.theme.MoodLevel
import kr.planner2027.ondevice.ui.theme.MutedInk
import kr.planner2027.ondevice.ui.theme.PaperBg
import kr.planner2027.ondevice.ui.theme.PlannerCategory
import kr.planner2027.ondevice.ui.theme.ReportGrade
import kr.planner2027.ondevice.ui.theme.ReportSubjects
import kr.planner2027.ondevice.ui.theme.SaturdayBlue
import kr.planner2027.ondevice.ui.theme.SheetBg
import kr.planner2027.ondevice.ui.theme.SoftLine
import kr.planner2027.ondevice.ui.theme.StampRed
import kr.planner2027.ondevice.ui.theme.StrongLine
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
fun YearScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val month = uiState.calendarMonth
    val selectedDate = uiState.selectedDate
    val ddays = remember(uiState.planner.items, uiState.planner.folk, selectedDate) {
        DDayExtractor.computeDDays(uiState.planner, selectedDate)
    }

    var addingGoal by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalItem?>(null) }
    var addingPerson by remember { mutableStateOf(false) }
    var editingPerson by remember { mutableStateOf<PreciousPerson?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var exportedPreviewCode by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. 2027 Monthly Calendar ("2027년 N월")
        EditorialSectionCard(
            title = "2027년 ${month}월",
            headerAction = {
                PlannerOutlineButton(
                    text = "‹",
                    onClick = { viewModel.setCalendarMonth(if (month <= 1) 12 else month - 1) }
                )
                PlannerOutlineButton(
                    text = "›",
                    onClick = { viewModel.setCalendarMonth(if (month >= 12) 1 else month + 1) }
                )
            }
        ) {
            MonthlyCalendar2027(
                month = month,
                selectedDate = selectedDate,
                uiState = uiState,
                onSelectDate = { clicked ->
                    if (clicked == selectedDate) {
                        viewModel.selectDate(clicked, switchToTab = PlannerTab.DAY)
                    } else {
                        viewModel.selectDate(clicked)
                    }
                }
            )
        }

        // 2. D-Day List ("디데이")
        EditorialSectionCard(
            title = "디데이",
            subtitle = if (ddays.isEmpty()) "날짜가 있는 일정이나 소중한 사람 기념일이 여기에 모여요" else null
        ) {
            if (ddays.isEmpty()) {
                Text(
                    text = "예: '3월에 제주도 가고 싶어' 또는 소중한 사람 메모에 '5월 21일 생신'을 적어 보세요.",
                    fontSize = 13.sp,
                    color = MutedInk
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ddays.forEachIndexed { idx, entry ->
                        val cat = PlannerCategory.fromKey(entry.cat)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectDate(entry.date, switchToTab = PlannerTab.DAY)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cat.color)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = entry.badgeText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = cat.textOnColor
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Text(
                                    text = "${entry.date.monthValue}월 ${entry.date.dayOfMonth}일",
                                    fontSize = 11.sp,
                                    color = MutedInk
                                )
                            }
                        }
                        if (idx < ddays.lastIndex) {
                            HorizontalDivider(color = SoftLine)
                        }
                    }
                }
            }
        }

        // 3. Yearly Goals ("올해 목표")
        EditorialSectionCard(
            title = "올해 목표",
            headerAction = {
                PlannerOutlineButton(
                    text = "+ 넣기",
                    onClick = { addingGoal = true }
                )
            }
        ) {
            if (uiState.planner.goals.isEmpty()) {
                Text(
                    text = "'책 24권 읽기', '500만 원 모으기'처럼 말하면 월별 페이스를 계산해 줘요.",
                    fontSize = 13.sp,
                    color = MutedInk
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    uiState.planner.goals.forEachIndexed { idx, goal ->
                        val cat = PlannerCategory.fromKey(goal.cat)
                        val progress = (goal.current.toFloat() / goal.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingGoal = goal }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = goal.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Ink
                                )
                                Text(
                                    text = "${goal.current} / ${goal.target}${goal.unit}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Ink
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(PaperBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .fillMaxHeight()
                                        .background(cat.color)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = goal.monthlyPaceText(),
                                    fontSize = 12.sp,
                                    color = MutedInk
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PlannerOutlineButton(
                                        text = "−",
                                        onClick = { viewModel.adjustGoalProgress(goal.id, -goal.step) }
                                    )
                                    PlannerInkButton(
                                        text = "+",
                                        onClick = { viewModel.adjustGoalProgress(goal.id, goal.step) }
                                    )
                                }
                            }
                        }
                        if (idx < uiState.planner.goals.lastIndex) {
                            HorizontalDivider(color = SoftLine)
                        }
                    }
                }
            }
        }

        // 4. 2027 Top 10 ("2027 꼭 할 일 10")
        val tenDone = uiState.planner.ten.count { it.done && it.text.isNotBlank() }
        EditorialSectionCard(
            title = "2027 꼭 할 일 10",
            subtitle = "10개 중 ${tenDone}개 이뤘어요"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.planner.ten.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SoftLine, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "%02d".format(idx + 1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = MutedInk
                        )
                        BasicTextField(
                            value = entry.text,
                            onValueChange = { viewModel.updateTopTen(idx, text = it) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (entry.done) MutedInk else Ink,
                                textDecoration = if (entry.done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = Modifier.weight(1f),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (entry.text.isEmpty()) {
                                        Text(
                                            text = "${idx + 1}번째 꼭 하고 싶은 일",
                                            fontSize = 13.sp,
                                            color = MutedInk.copy(alpha = 0.55f)
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        PlannerCheckbox(
                            checked = entry.done,
                            accentColor = StampRed,
                            onToggle = { viewModel.updateTopTen(idx, done = !entry.done) }
                        )
                    }
                }
            }
        }

        // 5. Precious People ("소중한 사람들")
        EditorialSectionCard(
            title = "소중한 사람들",
            subtitle = "메모에 '5월 21일 생신'처럼 날짜를 적으면 디데이에 자동 추가돼요",
            headerAction = {
                PlannerOutlineButton(
                    text = "+ 넣기",
                    onClick = { addingPerson = true }
                )
            }
        ) {
            if (uiState.planner.folk.isEmpty()) {
                Text(
                    text = "자주 안부를 챙기고 싶은 가족이나 친구를 넣어 두세요.",
                    fontSize = 13.sp,
                    color = MutedInk
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.planner.folk.forEach { person ->
                        val lastDate = person.lastContactDate?.let {
                            runCatching { LocalDate.parse(it) }.getOrNull()
                        }
                        val contactedToday = lastDate == selectedDate
                        val statusText = when {
                            contactedToday -> "오늘 연락함"
                            lastDate != null -> {
                                val diff = ChronoUnit.DAYS.between(lastDate, selectedDate)
                                if (diff > 0) "${diff}일째 연락 전" else "${lastDate.monthValue}월 ${lastDate.dayOfMonth}일 연락"
                            }
                            else -> "아직 연락 기록 없음"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(PaperBg)
                                .border(1.dp, SoftLine, RoundedCornerShape(8.dp))
                                .clickable { editingPerson = person }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(person.name, fontSize = 15.sp, fontWeight = FontWeight.Black, color = Ink)
                                if (person.memo.isNotBlank()) {
                                    Text(person.memo, fontSize = 12.sp, color = Ink)
                                }
                                Text(statusText, fontSize = 11.sp, color = MutedInk)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (contactedToday) {
                                PlannerOutlineButton(
                                    text = "오늘 연락함",
                                    onClick = { viewModel.markPersonContactedToday(person.id, selectedDate) }
                                )
                            } else {
                                PlannerInkButton(
                                    text = "연락했어요",
                                    containerColor = PlannerCategory.FOLK.color,
                                    contentColor = Ink,
                                    onClick = { viewModel.markPersonContactedToday(person.id, selectedDate) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Monthly Life Report Card ("N월 생활 성적표")
        val monthKey = "%02d".format(month)
        val monthGrades = uiState.planner.grade[monthKey] ?: emptyMap()
        val lowestSubject = remember(monthGrades) {
            monthGrades.entries
                .mapNotNull { (subj, label) ->
                    ReportGrade.fromLabel(label)?.let { subj to it.score }
                }
                .minByOrNull { it.second }
                ?.takeIf { it.second <= 3 }
                ?.first
        }

        EditorialSectionCard(
            title = "${month}월 생활 성적표",
            subtitle = lowestSubject?.let { "제일 먼저 챙길 과목은 ${it}이에요." }
                ?: "수·우·미·양·가로 이번 달 생활 균형을 동그라미 쳐 보세요"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReportSubjects.forEachIndexed { idx, subject ->
                    val currentGrade = monthGrades[subject]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = subject,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                            modifier = Modifier.width(64.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReportGrade.entries.forEach { g ->
                                ReportGradeStampCell(
                                    gradeLabel = g.label,
                                    selected = currentGrade == g.label,
                                    onClick = {
                                        viewModel.setMonthlyReportGrade(month, subject, g.label)
                                    }
                                )
                            }
                        }
                    }
                    if (idx < ReportSubjects.lastIndex) {
                        HorizontalDivider(color = SoftLine)
                    }
                }
            }
        }

        // 7. 365-Day Mood Pixel Grid ("기분 365칸")
        val filledMoodCount = remember(uiState.planner.log) {
            uiState.planner.log.entries.count { (k, v) ->
                k.startsWith("2027-") && MoodLevel.fromKey(v.mood) != null
            }
        }
        EditorialSectionCard(
            title = "기분 365칸",
            subtitle = "${filledMoodCount} / 365칸 채웠어요 (칸을 누르면 그날 챙기기로 이동)"
        ) {
            Mood365PixelMatrix(
                uiState = uiState,
                onTapDate = { tapped ->
                    viewModel.selectDate(tapped, switchToTab = PlannerTab.CARE)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MoodLevel.entries.forEach { m ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(m.color)
                        )
                        Text(m.label, fontSize = 11.sp, color = MutedInk)
                    }
                }
            }
        }

        // 8. Device Transfer ("다른 기기로 옮기기 / 붙여넣기")
        EditorialSectionCard(
            title = "다른 기기로 옮기기",
            subtitle = "서버 없이 암호화·인코딩된 Base64 문자열로 모든 기록을 옮겨요"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlannerInkButton(
                    text = "코드 복사하기",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val code = viewModel.exportBase64Code()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("planner2027_backup", code))
                        exportedPreviewCode = code
                        viewModel.showBanner("플래너 백업 코드를 클립보드에 복사했어요.")
                    }
                )
                PlannerOutlineButton(
                    text = "붙여넣기",
                    modifier = Modifier.weight(1f),
                    onClick = { showImportDialog = true }
                )
            }
            if (!exportedPreviewCode.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "복사된 코드 앞부분: ${exportedPreviewCode!!.take(44)}…",
                    fontSize = 11.sp,
                    color = MutedInk
                )
            }
        }
    }

    if (addingGoal) {
        GoalEditorDialog(
            initialGoal = null,
            onDismiss = { addingGoal = false },
            onSave = { viewModel.upsertGoal(it) }
        )
    }

    editingGoal?.let { target ->
        GoalEditorDialog(
            initialGoal = target,
            onDismiss = { editingGoal = null },
            onSave = { viewModel.upsertGoal(it) },
            onDelete = { viewModel.deleteGoal(it) }
        )
    }

    if (addingPerson) {
        PreciousPersonDialog(
            initialPerson = null,
            onDismiss = { addingPerson = false },
            onSave = { viewModel.upsertPreciousPerson(it) }
        )
    }

    editingPerson?.let { target ->
        PreciousPersonDialog(
            initialPerson = target,
            onDismiss = { editingPerson = null },
            onSave = { viewModel.upsertPreciousPerson(it) },
            onDelete = { viewModel.deletePreciousPerson(it) }
        )
    }

    if (showImportDialog) {
        Base64ImportDialog(
            onDismiss = { showImportDialog = false },
            onImport = { code ->
                if (viewModel.importBase64Code(code)) {
                    showImportDialog = false
                }
            }
        )
    }
}

@Composable
private fun MonthlyCalendar2027(
    month: Int,
    selectedDate: LocalDate,
    uiState: PlannerUiState,
    onSelectDate: (LocalDate) -> Unit
) {
    val ym = remember(month) { YearMonth.of(KoreanHolidays2027.TARGET_YEAR, month) }
    val firstDay = remember(ym) { ym.atDay(1) }
    val leadingBlanks = remember(firstDay) { KoreanHolidays2027.dayIndexMon0(firstDay) }
    val daysInMonth = ym.lengthOfMonth()
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Weekday header
        Row(modifier = Modifier.fillMaxWidth()) {
            KoreanHolidays2027.dayLabels.forEachIndexed { idx, label ->
                val color = when (idx) {
                    5 -> SaturdayBlue
                    6 -> StampRed
                    else -> MutedInk
                }
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weeks grid
        for (weekRow in 0 until (totalCells / 7)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val cellIdx = weekRow * 7 + col
                    val dayNum = cellIdx - leadingBlanks + 1
                    if (dayNum !in 1..daysInMonth) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        )
                    } else {
                        val date = ym.atDay(dayNum)
                        val isSelected = date == selectedDate
                        val isHoliday = KoreanHolidays2027.isHoliday(date)
                        val dayColor = when {
                            col == 6 || isHoliday -> StampRed
                            col == 5 -> SaturdayBlue
                            else -> Ink
                        }
                        val occurringCats = uiState.planner.items
                            .filter { it.type != "week" && it.occursOn(date) }
                            .map { it.cat }
                            .distinct()
                            .take(3)
                        val hasCareOrDone = uiState.planner.log[date.toString()]?.mood != null

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(
                                    width = if (isSelected) 1.8.dp else 0.dp,
                                    color = if (isSelected) StrongLine else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectDate(date) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dayNum.toString(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = dayColor
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                occurringCats.forEach { catKey ->
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(PlannerCategory.fromKey(catKey).color)
                                    )
                                }
                                if (occurringCats.isEmpty() && hasCareOrDone) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(PlannerCategory.MOVE.color)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notable holidays & dated/monthly notes below calendar (just like original!)
        val monthHolidays = KoreanHolidays2027.holidaysInMonth(month)
        val monthEvents = buildList {
            for (d in 1..daysInMonth) {
                val date = ym.atDay(d)
                uiState.planner.items
                    .filter { (it.type == "date" || it.type == "month") && it.occursOn(date) }
                    .forEach { add(date to it.title) }
            }
        }

        if (monthHolidays.isNotEmpty() || monthEvents.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                monthHolidays.forEach { (hDate, hName) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDate(hDate) },
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${hDate.dayOfMonth}일",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = StampRed,
                            modifier = Modifier.width(38.dp)
                        )
                        Text(
                            text = hName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = StampRed
                        )
                    }
                }
                monthEvents.take(10).forEach { (eDate, eTitle) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDate(eDate) },
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${eDate.dayOfMonth}일",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Ink,
                            modifier = Modifier.width(38.dp)
                        )
                        Text(
                            text = eTitle,
                            fontSize = 13.sp,
                            color = Ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Mood365PixelMatrix(
    uiState: PlannerUiState,
    onTapDate: (LocalDate) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (m in 1..12) {
            val daysInM = YearMonth.of(2027, m).lengthOfMonth()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${m}월",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MutedInk,
                    modifier = Modifier.width(28.dp)
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .pointerInput(m) {
                            detectTapGestures { offset ->
                                val colWidth = size.width / 31f
                                val day = (offset.x / colWidth).toInt() + 1
                                if (day in 1..daysInM) {
                                    onTapDate(LocalDate.of(2027, m, day))
                                }
                            }
                        }
                ) {
                    val gap = 1.5.dp.toPx()
                    val cellW = (size.width - gap * 30f) / 31f
                    val cellH = size.height
                    for (d in 1..31) {
                        val x = (d - 1) * (cellW + gap)
                        if (d > daysInM) {
                            drawRoundRect(
                                color = Color.Transparent,
                                topLeft = Offset(x, 0f),
                                size = Size(cellW, cellH)
                            )
                        } else {
                            val dateKey = "2027-%02d-%02d".format(m, d)
                            val mood = MoodLevel.fromKey(uiState.planner.log[dateKey]?.mood)
                            val fill = mood?.color ?: SoftLine.copy(alpha = 0.65f)
                            drawRoundRect(
                                color = fill,
                                topLeft = Offset(x, 0f),
                                size = Size(cellW, cellH),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Base64ImportDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    val context = LocalContext.current
    var codeText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetBg,
        title = {
            Text("다른 기기에서 붙여넣기", fontWeight = FontWeight.Black, color = Ink)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "웹이나 다른 안드로이드 기기에서 복사한 Base64 코드를 붙여넣으면 모든 일정과 기록이 복원돼요.",
                    fontSize = 12.sp,
                    color = MutedInk
                )
                PlannerOutlineButton(
                    text = "클립보드에서 바로 가져오기",
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                        if (!clip.isNullOrBlank()) {
                            codeText = clip
                        }
                    }
                )
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it },
                    label = { Text("Base64 백업 코드") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            PlannerInkButton(
                text = "불러오기",
                onClick = { onImport(codeText) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("닫기", color = MutedInk, fontWeight = FontWeight.Bold)
            }
        }
    )
}
