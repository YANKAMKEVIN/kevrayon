package dev.kevin.kevrayon.scene

/**
 * Valeur qui change à des instants donnés. Une nouvelle valeur efface celles prévues après elle :
 * un geste joué pendant une animation a toujours le dernier mot.
 */
class Timeline<T>(
    initial: T,
) {
    private val times = ArrayList<Long>()
    private val values = ArrayList<T>()

    init {
        reset(initial)
    }

    fun reset(value: T) {
        times.clear()
        values.clear()
        times += PAST
        values += value
    }

    fun set(
        at: Long,
        value: T,
    ) {
        while (times.size > 1 && times.last() > at) {
            times.removeAt(times.lastIndex)
            values.removeAt(values.lastIndex)
        }
        times += at
        values += value
    }

    fun at(now: Long): T {
        for (i in times.lastIndex downTo 0) if (times[i] <= now) return values[i]
        return values[0]
    }

    /** La dernière valeur prévue, une fois tout joué. */
    val last: T get() = values.last()

    companion object {
        const val PAST = Long.MIN_VALUE / 4
    }
}
