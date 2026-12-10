package lt.mipt.hydromap.data

import java.text.Normalizer
import java.util.Locale

object StationFilter {

    /** [waterBody] null – visi telkiniai. Paieška tikrina ir stoties, ir telkinio pavadinimą. */
    fun filter(stations: List<Station>, waterBody: String?, query: String): List<Station> {
        val q = normalize(query.trim())
        return stations.filter { s ->
            (waterBody == null || s.waterBody == waterBody) &&
                (q.isEmpty() || normalize(s.name).contains(q) || normalize(s.waterBody).contains(q))
        }
    }

    /** Telkiniai, surikiuoti pagal stočių skaičių (daugiausia stočių – pirmi), tada abėcėliškai. */
    fun waterBodies(stations: List<Station>): List<Pair<String, Int>> =
        stations.filter { it.waterBody.isNotBlank() }
            .groupingBy { it.waterBody }.eachCount()
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

    fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
}
