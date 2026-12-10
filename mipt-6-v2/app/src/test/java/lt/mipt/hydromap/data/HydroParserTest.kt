package lt.mipt.hydromap.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HydroParserTest {

    private val stationsJson = """[
        {"code":"babtu-vms","name":"Babtų VMS","waterBody":"Nevėžis","coordinates":{"latitude":55.1,"longitude":23.78}},
        {"code":"kauno-vms","name":"Kauno VMS","waterBody":"Nemunas","coordinates":{"latitude":54.9,"longitude":23.9}},
        {"code":"x-vms","name":"Nemuno X","waterBody":"Nemunas","coordinates":{"latitude":55.0,"longitude":22.0}},
        {"code":"bad","name":"Be koordinačių"}]"""

    @Test fun parsesStationsSkippingMissingCoordinates() {
        val s = HydroParser.parseStations(stationsJson)
        assertEquals(3, s.size)
        assertEquals("Nevėžis", s[0].waterBody)
    }

    @Test fun waterBodiesSortedByStationCount() {
        val wb = StationFilter.waterBodies(HydroParser.parseStations(stationsJson))
        assertEquals(listOf("Nemunas" to 2, "Nevėžis" to 1), wb)
    }

    @Test fun filterMatchesStationOrWaterBodyWithoutDiacritics() {
        val s = HydroParser.parseStations(stationsJson)
        assertEquals(listOf("babtu-vms"), StationFilter.filter(s, null, "nevez").map { it.code })
        assertEquals(listOf("kauno-vms"), StationFilter.filter(s, "Nemunas", "kaun").map { it.code })
        assertEquals(2, StationFilter.filter(s, "Nemunas", "").size)
    }

    @Test fun summaryUsesLatestLevelAndChange() {
        val obs = HydroParser.parseObservations("""{"observations":[
            {"observationTimeUtc":"2026-12-10 02:00:00","waterLevel":210.0,"waterTemperature":5.5},
            {"observationTimeUtc":"2026-12-10 00:00:00","waterLevel":200.0,"waterTemperature":5.6},
            {"observationTimeUtc":"2026-12-10 03:00:00","waterLevel":null,"waterTemperature":5.4}]}""")
        val st = HydroParser.parseStations(stationsJson)[0]
        val sum = HydroParser.summarize(st, obs)
        assertEquals("2026-12-10 02:00:00", sum.latest!!.timeUtc)
        assertEquals(10.0, sum.levelChange24h!!, 1e-9)
        assertEquals(listOf(200.0, 210.0), sum.levelSeries)
    }

    @Test fun summaryWithoutDataHasNoChange() {
        val st = HydroParser.parseStations(stationsJson)[0]
        val sum = HydroParser.summarize(st, emptyList())
        assertNull(sum.latest); assertNull(sum.levelChange24h)
    }
}
