package us.haptonstahl.threeam

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Somewhere it is 3 AM. [again] marks the second 3 AM of a night when the clocks go back. */
data class Place(val city: City, val date: LocalDate, val offset: ZoneOffset, val again: Boolean)

/** One ring. Usually one place; two when offsets 24 hours apart share the instant. */
data class Ring(val at: Instant, val places: List<Place>)

/** Pure java.time, no Android, so all of it can be tested on a plain JVM. */
object Schedule {
    private val THREE_AM: LocalTime = LocalTime.of(3, 0)

    /**
     * The first 3 AM in [city] strictly after [after].
     *
     * getValidOffsets returns no offsets when daylight saving skips 3 AM (Athens, in
     * spring) and two when it repeats (Athens, in autumn), so neither needs a special case.
     */
    fun nextThreeAm(city: City, after: Instant): Pair<Instant, Place> {
        var date = after.atZone(city.zone).toLocalDate()
        while (true) {
            val threeAm = date.atTime(THREE_AM)
            city.zone.rules.getValidOffsets(threeAm).forEachIndexed { i, offset ->
                val at = threeAm.toInstant(offset)
                if (at > after) return at to Place(city, date, offset, again = i > 0)
            }
            date = date.plusDays(1)
        }
    }

    /** The first ring strictly after [after], naming one city per offset and rotating daily. */
    fun nextRing(after: Instant, cities: List<City> = Cities.all): Ring {
        val upcoming = cities.map { nextThreeAm(it, after) }
        val at = upcoming.minOf { it.first }
        val places = upcoming.filter { it.first == at }.map { it.second }
            .groupBy { it.offset }.values
            .map { same -> same[Math.floorMod(same.first().date.toEpochDay(), same.size)] }
            .sortedBy { it.date }
        return Ring(at, places)
    }

    /** The next time the clock on the wall reads [time], strictly after [now]. */
    fun snoozeEnd(now: Instant, here: ZoneId, time: LocalTime): LocalDateTime {
        val today = now.atZone(here).toLocalDate()
        return generateSequence(today) { it.plusDays(1) }
            .map { it.atTime(time) }
            .first { it.atZone(here).toInstant() > now }
    }

    /** The next ring, given a snooze. A 3 AM at the very moment the snooze ends does ring. */
    fun nextRing(after: Instant, snoozedUntil: Instant?): Ring =
        nextRing(if (snoozedUntil != null && snoozedUntil > after) snoozedUntil.minusMillis(1) else after)
}
