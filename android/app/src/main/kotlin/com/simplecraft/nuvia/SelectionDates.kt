package com.simplecraft.nuvia

import android.provider.MediaStore.MediaColumns as C

/** Mirrors the timeline date fallback, including its separate section for unknown dates. */
internal data class SelectionDates(val capture: Boolean, val from: Long?, val until: Long?) {
    fun selection(): Selection {
        val validAdded = "${C.DATE_ADDED} > 0 AND ${C.DATE_ADDED} <= 253402300799"
        val validTaken = "${C.DATE_TAKEN} > 0 AND ${C.DATE_TAKEN} <= 253402300799999"
        val missingTaken = "(${C.DATE_TAKEN} IS NULL OR NOT ($validTaken))"
        if (from == null || until == null) {
            val missingAdded = "(${C.DATE_ADDED} IS NULL OR NOT ($validAdded))"
            return Selection(if (capture) "$missingTaken AND $missingAdded" else missingAdded)
        }
        val addedRange = "$validAdded AND ${C.DATE_ADDED} >= ? AND ${C.DATE_ADDED} < ?"
        val seconds = listOf(((from + 999) / 1000).toString(), ((until + 999) / 1000).toString())
        if (!capture) return Selection(addedRange, seconds)
        return Selection(
            "($validTaken AND ${C.DATE_TAKEN} >= ? AND ${C.DATE_TAKEN} < ?) OR ($missingTaken AND $addedRange)",
            listOf(from.toString(), until.toString()) + seconds
        )
    }
}
