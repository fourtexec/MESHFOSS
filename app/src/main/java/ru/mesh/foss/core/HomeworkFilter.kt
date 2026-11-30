package ru.mesh.foss.core

internal enum class HomeworkFilter(val label: Words) {
    DUE(Words.DueOnDate), ASSIGNED(Words.Assigned), ALL(Words.AllItems),
    UNFINISHED(Words.UnfinishedTasks), DIGITAL(Words.WithDigitalTask);

    fun matches(date: String, due: String, assigned: String, done: Boolean, digital: Boolean, hideDone: Boolean = false): Boolean =
        !(hideDone && done) && when (this) {
            DUE -> due == date
            ASSIGNED -> assigned == date
            ALL -> true
            UNFINISHED -> !done
            DIGITAL -> digital
        }
}
