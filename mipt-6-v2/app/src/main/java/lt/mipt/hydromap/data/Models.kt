package lt.mipt.hydromap.data

/** Hidrologinė stotis iš meteo.lt `/v1/hydro-stations`. */
data class Station(
    val code: String,
    val name: String,
    val waterBody: String,
    val latitude: Double,
    val longitude: Double,
)

/** Vienas matavimas. Reikšmės gali būti null, jei stotis to dydžio nematuoja. */
data class Observation(
    val timeUtc: String,
    val waterLevel: Double?,
    val waterTemperature: Double?,
)

/** Stoties santrauka apatiniam skydeliui. */
data class StationSummary(
    val station: Station,
    val latest: Observation?,
    /** Vandens lygio pokytis (cm) per ~24 h, null jei nepakanka duomenų. */
    val levelChange24h: Double?,
    /** Paskutinių ~24 h vandens lygio reikšmės grafikui. */
    val levelSeries: List<Double>,
)
