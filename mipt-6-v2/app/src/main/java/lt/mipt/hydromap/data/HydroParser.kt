package lt.mipt.hydromap.data

import org.json.JSONArray
import org.json.JSONObject

/** JSON → modeliai ir santraukos skaičiavimas (be Android priklausomybių). */
object HydroParser {

    fun parseStations(json: String): List<Station> {
        val arr = JSONArray(json)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val c = o.optJSONObject("coordinates") ?: return@mapNotNull null
            if (!c.has("latitude") || !c.has("longitude")) return@mapNotNull null
            Station(
                code = o.getString("code"),
                name = o.optString("name", o.getString("code")),
                waterBody = o.optString("waterBody", ""),
                latitude = c.getDouble("latitude"),
                longitude = c.getDouble("longitude"),
            )
        }
    }

    fun parseObservations(json: String): List<Observation> {
        val arr = JSONObject(json).optJSONArray("observations") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Observation(
                timeUtc = o.optString("observationTimeUtc"),
                waterLevel = o.optNullableDouble("waterLevel"),
                waterTemperature = o.optNullableDouble("waterTemperature"),
            )
        }.sortedBy { it.timeUtc }
    }

    /** Paskutinis matavimas su vandens lygiu, pokytis lyginant su matavimu prieš ~24 h ir grafiko seka. */
    fun summarize(station: Station, observations: List<Observation>): StationSummary {
        val withLevel = observations.filter { it.waterLevel != null }
        val latest = withLevel.lastOrNull() ?: observations.lastOrNull()
        val series = withLevel.takeLast(25).map { it.waterLevel!! }
        val change = if (withLevel.size >= 2) {
            val first = withLevel[maxOf(0, withLevel.size - 25)].waterLevel!!
            withLevel.last().waterLevel!! - first
        } else null
        return StationSummary(station, latest, change, series)
    }

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key).takeUnless { it.isNaN() }
}
