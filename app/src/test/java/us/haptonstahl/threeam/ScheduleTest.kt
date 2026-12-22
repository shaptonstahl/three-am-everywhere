package us.haptonstahl.threeam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class ScheduleTest {
    private fun rings(from: String, to: String, cities: List<City> = Cities.all): List<Ring> {
        val end = Instant.parse(to)
        return generateSequence(Schedule.nextRing(Instant.parse(from).minusMillis(1), cities)) {
            Schedule.nextRing(it.at, cities)
        }.takeWhile { it.at < end }.toList()
    }

    private fun only(zone: String) = listOf(City("in Test", "", ZoneId.of(zone)))

    @Test fun `every city in the table has a real zone`() = assertEquals(125, Cities.all.size)

    @Test fun `rings 35 times a day in winter and summer`() {
        assertEquals(35, rings("2027-01-15T00:00:00Z", "2027-01-16T00:00:00Z").size)
        assertEquals(35, rings("2027-07-01T00:00:00Z", "2027-07-02T00:00:00Z").size)
    }

    @Test fun `the cities cover every 3 AM in the whole time zone database for a year`() {
        val everywhere = ZoneId.getAvailableZoneIds()
            .filter { '/' in it && !it.startsWith("Etc/") && !it.startsWith("SystemV/") }
            .map { City("in $it", "", ZoneId.of(it)) }
            .distinctBy { it.zone.rules }
        val from = "2027-01-01T00:00:00Z"
        val to = "2028-01-01T00:00:00Z"
        assertEquals(rings(from, to, everywhere).map { it.at }, rings(from, to).map { it.at })
    }

    @Test fun `never quiet for more than an hour`() {
        val longest = rings("2027-01-01T00:00:00Z", "2028-01-01T00:00:00Z")
            .zipWithNext { a, b -> Duration.between(a.at, b.at) }.max()
        assertEquals(Duration.ofHours(1), longest)
    }

    @Test fun `it really is 3 AM in every place named`() {
        for (ring in rings("2027-03-01T00:00:00Z", "2027-04-15T00:00:00Z")) for (place in ring.places) {
            assertEquals(place.date.atTime(3, 0), ring.at.atZone(place.city.zone).toLocalDateTime())
        }
    }

    @Test fun `Athens skips 3 AM when clocks go forward`() {
        val dates = rings("2027-03-26T12:00:00Z", "2027-03-29T12:00:00Z", only("Europe/Athens"))
            .map { it.places.single().date.dayOfMonth }
        assertEquals(listOf(27, 29), dates)
    }

    @Test fun `Athens has 3 AM twice when clocks go back`() {
        val places = rings("2027-10-30T12:00:00Z", "2027-10-31T12:00:00Z", only("Europe/Athens")).map { it.places.single() }
        assertEquals(listOf(false, true), places.map { it.again })
        assertEquals(setOf(LocalDate.of(2027, 10, 31)), places.map { it.date }.toSet())
    }

    @Test fun `Kiritimati and Honolulu share a ring a day apart`() {
        val ring = rings("2027-01-15T13:00:00Z", "2027-01-15T13:01:00Z").single()
        assertEquals(2, ring.places.size)
        assertEquals("Kiritimati", ring.places[1].city.name)
        assertEquals(ring.places[0].date.plusDays(1), ring.places[1].date)
        assertTrue(Wording.body(ring, ZoneId.of("UTC"), "1:00 PM").startsWith("Also on Kiritimati 🇰🇮, but tomorrow."))
    }

    @Test fun `wording names the city`() {
        val ring = rings("2027-01-15T21:15:00Z", "2027-01-15T21:16:00Z").single()
        assertEquals("It's 3:00 AM in Kathmandu 🇳🇵", Wording.title(ring))
        assertEquals("It's 3:15 PM where you are.", Wording.body(ring, ZoneId.of("America/Chicago"), "3:15 PM"))
        assertEquals("Here too, for once.", Wording.body(ring, ZoneId.of("Asia/Kathmandu"), "3:00 AM"))
    }

    @Test fun `snooze ends at the next local occurrence`() {
        val chicago = ZoneId.of("America/Chicago")
        val seven = LocalTime.of(7, 0)
        fun end(now: String) = Schedule.snoozeEnd(Instant.parse(now), chicago, seven)
        assertEquals(LocalDateTime.of(2027, 1, 15, 7, 0), end("2027-01-15T09:00:00Z")) // 3 AM
        assertEquals(LocalDateTime.of(2027, 1, 16, 7, 0), end("2027-01-16T04:00:00Z")) // 10 PM the night before
        assertEquals(LocalDateTime.of(2027, 1, 16, 7, 0), end("2027-01-15T13:00:00Z")) // 7 AM exactly
    }

    @Test fun `snooze skips rings before its end but not one at its end`() {
        val now = Instant.parse("2027-01-15T09:00:00Z")
        fun next(end: String) = Schedule.nextRing(now, Instant.parse(end)).at
        assertEquals(Instant.parse("2027-01-15T13:00:00Z"), next("2027-01-15T13:00:00Z"))
        assertEquals(Instant.parse("2027-01-15T13:15:00Z"), next("2027-01-15T13:10:00Z").let { it })
        assertEquals(Instant.parse("2027-01-15T10:00:00Z"), next("2027-01-15T08:00:00Z")) // Already over.
    }
}
