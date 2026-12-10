# Hidro žemėlapis (2 versija) – MIPT praktikos darbas #5

Pirmoji, programėlės versija: vietoje orų prognozės vietovių rodomos
**meteo.lt hidrologinės stotys** (97 vandens matavimo stotys Lietuvos upėse ir ežeruose)
su naujausiais vandens lygio ir temperatūros matavimais.

## Kuo skiriasi nuo 1 versijos

| | 1 versija (Meteo žemėlapis) | 2 versija (Hidro žemėlapis) |
|---|---|---|
| API | `/v1/places` + orų prognozė | `/v1/hydro-stations` + vandens matavimai |
| Paketas | `lt.mipt.meteomap` | `lt.mipt.hydromap` (galima įdiegti abi) |
| Architektūra | Logika Activity viduje | `ViewModel` + `StateFlow`, būsena išlieka pasukus ekraną |
| Filtrai | Savivaldybė + pavadinimas | Upė/ežeras (surikiuota pagal stočių skaičių) + stoties ar upės paieška |
| Detalės | Burbulas virš markerio | Apatinis skydelis: vandens lygis, pokytis per 24 h (▲/▼), vandens temp., grafikas |
| Grafikas | – | Savas `SparklineView` (Canvas), be bibliotekų |
| Prisijungimas | Prisijungti / registruotis | Režimo perjungiklis, slaptažodžio pakartojimas, slaptažodžio atkūrimas el. paštu |
| Dizainas | Standartinis | Žydra tema, plaukiojanti filtrų kortelė virš viso ekrano žemėlapio |

Bendri reikalavimai išlieka: Firebase Authentication, API užklausos tik prisijungus
(`HydroRepository` tikrina `FirebaseAuth.currentUser` prieš kiekvieną užklausą),
duomenys su koordinatėmis rodomi OpenStreetMap (osmdroid) žemėlapyje, filtravimas.

## Firebase konfigūracija

Paketas kitas, todėl Firebase jį reikia užregistruoti atskirai:

1. [Firebase Console](https://console.firebase.google.com) → projektas → ⚙ *Project settings* → *Add app* → Android.
2. Paketo pavadinimas: `lt.mipt.hydromap`.
3. Atsisiųskite naują `google-services.json` ir pakeiskite juo `app/google-services.json`.
4. Perbuildinkite. (Authentication → Email/Password turi būti įjungtas – tame pačiame projekte jis jau įjungtas.)

Kol `google-services.json` neturi `lt.mipt.hydromap`, programėlė susibuildina, bet
prisijungimo ekrane rodo pranešimą, kad Firebase nesukonfigūruotas.

## Paleidimas

```
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Struktūra

```
app/src/main/java/lt/mipt/hydromap/
├── data/
│   ├── Models.kt           # Station, Observation, StationSummary
│   ├── HydroParser.kt      # JSON → modeliai, 24 h pokyčio skaičiavimas
│   ├── StationFilter.kt    # filtravimas, telkinių sąrašas
│   ├── HydroRepository.kt  # HTTP (tik prisijungus)
│   └── AuthProvider.kt
└── ui/
    ├── LoginActivity.kt
    ├── MapActivity.kt      # žemėlapis + apatinis skydelis
    ├── MapViewModel.kt     # UI būsena (StateFlow)
    └── SparklineView.kt    # vandens lygio grafikas
```
