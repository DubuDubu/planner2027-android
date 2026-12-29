package kr.planner2027.ondevice.ui.theme

import androidx.compose.ui.graphics.Color

val PaperBg = Color(0xFFFBFBF9)
val SheetBg = Color(0xFFFFFFFF)
val Ink = Color(0xFF141A2B)
val MutedInk = Color(0xFF646D82)
val SoftLine = Color(0xFFE1E5EE)
val StrongLine = Color(0xFF141A2B)
val StampRed = Color(0xFFE2331C)
val WarmYellow = Color(0xFFFFC42E)
val SaturdayBlue = Color(0xFF2468E0)
val FreeSliceBg = Color(0xFFF1F3F8)
val WaterBlue = Color(0xFF4794F8)
val WaterBg = Color(0xFFEAF3FF)

enum class PlannerCategory(
    val key: String,
    val label: String,
    val color: Color,
    val textOnColor: Color
) {
    MOVE("move", "운동", Color(0xFF14855A), Color.White),
    REST("rest", "놀기", Color(0xFF7447D6), Color.White),
    FOLK("folk", "사람", Color(0xFFFF9AB5), Ink),
    CASH("cash", "돈", Color(0xFFFFC42E), Ink),
    BRAIN("brain", "공부", Color(0xFF2468E0), Color.White),
    LIFE("life", "생활", Color(0xFFFF8A3D), Ink),
    SLEEP("sleep", "꿈나라", Color(0xFF26314F), Color.White),
    WORK("work", "일·학교", Color(0xFFC5CCD8), Ink);

    companion object {
        val userSelectable: List<PlannerCategory> = listOf(MOVE, REST, FOLK, CASH, BRAIN, LIFE)

        fun fromKey(key: String?): PlannerCategory =
            entries.firstOrNull { it.key == key } ?: LIFE
    }
}

enum class MoodLevel(
    val key: String,
    val label: String,
    val color: Color
) {
    BEST("best", "최고", Color(0xFFFFC42E)),
    GOOD("good", "좋음", Color(0xFF2FB27C)),
    OKAY("okay", "그냥", Color(0xFFC5CCD8)),
    TIRED("tired", "피곤", Color(0xFF5B8DF0)),
    BAD("bad", "별로", Color(0xFF8F63E6));

    companion object {
        fun fromKey(key: String?): MoodLevel? =
            entries.firstOrNull { it.key == key }
    }
}

enum class ReportGrade(val label: String, val score: Int) {
    SU("수", 5),
    WU("우", 4),
    MI("미", 3),
    YANG("양", 2),
    GA("가", 1);

    companion object {
        fun fromLabel(label: String?): ReportGrade? =
            entries.firstOrNull { it.label == label }
    }
}

val ReportSubjects: List<String> = listOf(
    "건강", "돈", "일", "공부", "사람", "재미", "집안일", "마음"
)
