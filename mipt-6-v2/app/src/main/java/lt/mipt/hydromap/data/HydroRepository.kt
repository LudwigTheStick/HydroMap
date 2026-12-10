package lt.mipt.hydromap.data

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class NotAuthenticatedException : IllegalStateException("API užklausos leidžiamos tik prisijungusiems vartotojams")

/** meteo.lt hidrologijos API. Be prisijungusio Firebase vartotojo užklausa nesiunčiama. */
class HydroRepository(private val auth: FirebaseAuth) {

    @Volatile private var stationsCache: List<Station>? = null

    suspend fun stations(): List<Station> {
        stationsCache?.let { return it }
        return HydroParser.parseStations(get("$BASE/hydro-stations")).also { stationsCache = it }
    }

    suspend fun summary(station: Station): StationSummary {
        val code = URLEncoder.encode(station.code, "UTF-8")
        val obs = HydroParser.parseObservations(get("$BASE/hydro-stations/$code/observations/measured/latest"))
        return HydroParser.summarize(station, obs)
    }

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        if (auth.currentUser == null) throw NotAuthenticatedException()
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val BASE = "https://api.meteo.lt/v1"
    }
}
