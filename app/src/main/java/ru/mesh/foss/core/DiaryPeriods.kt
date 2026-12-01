package ru.mesh.foss.core

internal data class DiaryPeriod(val title: String, val from: String, val to: String) {
    val key get() = "$from|$to"
    fun contains(day: String) = day in from..to
}

private val fullPeriodDay = Regex("""\d{4}-\d{2}-\d{2}""")
private val shortPeriodDay = Regex("""(\d{1,2})\.(\d{1,2})(?:\.(\d{4}))?""")

internal fun diaryPeriodDay(raw: String?, schoolStartYear: Int): String? {
    val day = raw?.trim()?.substringBefore('T')?.substringBefore(' ') ?: return null
    val iso = if (fullPeriodDay.matches(day)) day else {
        val fields = shortPeriodDay.matchEntire(day)?.groupValues ?: return null
        val month = fields[2].toInt()
        val year = fields[3].toIntOrNull() ?: if (month >= 9) schoolStartYear else schoolStartYear + 1
        "$year-${fields[2].padStart(2, '0')}-${fields[1].padStart(2, '0')}"
    }
    return iso.takeIf { DateText.parse(it) != null }
}

internal enum class DiaryTermMode(val label: Words, private val keyword: String) {
    AUTO(Words.SchoolPeriods, ""), SEMESTERS(Words.Semesters, "полугод"), QUARTERS(Words.Quarters, "четверт"),
    TRIMESTERS(Words.Trimesters, "триместр"), MODULES(Words.StudyModules, "модул");

    fun periods(subject: List<DiaryPeriod>, school: List<DiaryPeriod>, today: String, gradeLevel: Int? = null): List<DiaryPeriod> {
        val known = (subject + school).filter { it.from.isNotBlank() && it.to >= it.from }
            .distinctBy { it.from to it.to }.sortedBy { it.from }
        if (this == AUTO && known.isNotEmpty()) return known
        if (this != AUTO) known.filter { it.title.contains(keyword, ignoreCase = true) }.takeIf { it.isNotEmpty() }?.let { return it }
        val year = today.take(4).toInt() - if (today.substring(5, 7) < "09") 1 else 0
        val scheme = if (this == AUTO && gradeLevel != null && gradeLevel >= 10) SEMESTERS else if (this == AUTO) QUARTERS else this
        val ranges = when (scheme) {
            SEMESTERS -> listOf("09-01/12-30", "01-11/05-31")
            TRIMESTERS -> listOf("09-01/11-20", "11-21/02-20", "02-21/05-31")
            MODULES -> listOf("09-01/10-04", "10-12/11-15", "11-23/12-30", "01-11/02-21", "03-01/04-11", "04-19/05-31")
            QUARTERS, AUTO -> listOf("09-01/10-23", "11-04/12-30", "01-11/03-12", "03-22/05-31")
        }
        fun date(md: String) = "${if (md >= "09") year else year + 1}-$md"
        return ranges.mapIndexed { index, range ->
            DiaryPeriod("${scheme.label.text} · ${index + 1}",
                date(range.substringBefore('/')), date(range.substringAfter('/')))
        }
    }
}

internal fun selectedDiaryPeriod(options: List<DiaryPeriod>, stored: String?, today: String): DiaryPeriod? =
    if (stored == "all") null else options.firstOrNull { it.key == stored } ?: options.firstOrNull { it.contains(today) }
        ?: options.filter { it.to < today }.maxByOrNull { it.to } ?: options.minByOrNull { it.from }
