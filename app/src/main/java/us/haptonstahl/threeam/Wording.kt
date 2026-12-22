package us.haptonstahl.threeam

import java.time.ZoneId

/** What the alarm says. */
object Wording {
    fun title(ring: Ring): String = ring.places.first().let { "It's 3:00 AM ${it.city.where} ${it.city.flag}" }

    /** [localTime] is the ring's time on this phone, already in its 12 or 24 hour format. */
    fun body(ring: Ring, here: ZoneId, localTime: String): String {
        val first = ring.places.first()
        val isThreeHere = ring.at.atZone(here).toLocalTime().let { it.hour == 3 && it.minute == 0 }
        return listOfNotNull(
            "Again. The clocks went back.".takeIf { first.again },
            ring.places.getOrNull(1)?.let { other ->
                val tomorrow = if (other.date > first.date) ", but tomorrow" else ""
                "Also ${other.city.where} ${other.city.flag}$tomorrow."
            },
            if (isThreeHere) "Here too, for once." else "It's $localTime where you are.",
        ).joinToString(" ")
    }
}
