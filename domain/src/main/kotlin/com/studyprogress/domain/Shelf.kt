package com.studyprogress.domain

/** Fills shelves left to right, starting a new one when the next book does not fit. */
fun <T> packShelves(items: List<T>, shelfWidth: Float, gap: Float, widthOf: (T) -> Float): List<List<T>> {
    val shelves = mutableListOf<MutableList<T>>()
    var used = 0f
    for (item in items) {
        val width = widthOf(item)
        if (shelves.isEmpty() || used + gap + width > shelfWidth) {
            shelves += mutableListOf(item)
            used = width
        } else {
            shelves.last() += item
            used += gap + width
        }
    }
    return shelves
}
