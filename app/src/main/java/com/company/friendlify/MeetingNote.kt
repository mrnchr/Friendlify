package com.company.friendlify

enum class ClosenessDelta(val value: Int, val stringId: Int) {
    MUCH_FARTHER(-2, R.string.much_farther),
    FARTHER(-1, R.string.farther),
    NO_CHANGE(0, R.string.no_change),
    CLOSER(1, R.string.closer),
    MUCH_CLOSER(2, R.string.much_closer);

    companion object {
        private val mapById = entries.associateBy { it.value }

        fun fromId(id: Int): ClosenessDelta = mapById[id] ?: NO_CHANGE
    }
}