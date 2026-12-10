package lt.mipt.hydromap.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import lt.mipt.hydromap.R
import lt.mipt.hydromap.data.AuthProvider
import lt.mipt.hydromap.data.HydroRepository
import lt.mipt.hydromap.data.Station
import lt.mipt.hydromap.databinding.ActivityMapBinding
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale

/** Hidrologinių stočių žemėlapis. Atidaromas tik prisijungus. */
class MapActivity : AppCompatActivity() {

    private lateinit var b: ActivityMapBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var sheet: BottomSheetBehavior<View>
    private val vm: MapViewModel by viewModels { MapViewModel.Factory(HydroRepository(auth)) }

    private var waterBodyNames: List<String> = emptyList()
    private var shownCodes: List<String> = emptyList()
    private var selectedCode: String? = null
    private val markers = mutableMapOf<String, Marker>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val a = AuthProvider.authOrNull(this)
        if (a?.currentUser == null) { goToLogin(); return }
        auth = a

        Configuration.getInstance().userAgentValue = packageName
        b = ActivityMapBinding.inflate(layoutInflater)
        setContentView(b.root)
        applySystemBarInsets(b.topPanel)

        setupMap()
        setupFilters()
        setupSheet()
        b.btnLogout.setOnClickListener { auth.signOut(); goToLogin() }
        b.btnRetry.setOnClickListener { vm.load() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect(::render) }
                launch { vm.detail.collect(::renderDetail) }
            }
        }
    }

    override fun onResume() { super.onResume(); if (::b.isInitialized) b.map.onResume() }
    override fun onPause() { super.onPause(); if (::b.isInitialized) b.map.onPause() }

    private fun setupMap() {
        b.map.setTileSource(TileSourceFactory.MAPNIK)
        b.map.setMultiTouchControls(true)
        b.map.controller.setZoom(7.3)
        b.map.controller.setCenter(GeoPoint(55.25, 23.9))
        // Paspaudus tuščią žemėlapio vietą – uždaromas detalių skydelis
        b.map.overlays.add(MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean { vm.clearSelection(); return true }
            override fun longPressHelper(p: GeoPoint?) = false
        }))
    }

    private fun setupFilters() {
        b.inputSearch.doAfterTextChanged { vm.setQuery(it?.toString().orEmpty()) }
        b.inputWaterBody.setOnItemClickListener { _, _, pos, _ ->
            vm.setWaterBody(if (pos == 0) null else waterBodyNames[pos - 1])
        }
    }

    private fun setupSheet() {
        sheet = BottomSheetBehavior.from(b.sheet)
        sheet.isHideable = true
        sheet.state = BottomSheetBehavior.STATE_HIDDEN
        sheet.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(v: View, s: Int) { if (s == BottomSheetBehavior.STATE_HIDDEN) vm.clearSelection() }
            override fun onSlide(v: View, o: Float) {}
        })
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (sheet.state != BottomSheetBehavior.STATE_HIDDEN) vm.clearSelection()
                else { isEnabled = false; onBackPressedDispatcher.onBackPressed() }
            }
        })
    }

    private fun render(s: MapUiState) {
        b.progress.visibility = if (s.loading) View.VISIBLE else View.GONE
        b.btnRetry.visibility = if (s.error != null) View.VISIBLE else View.GONE

        val names = s.waterBodies.map { it.first }
        if (names != waterBodyNames) {
            waterBodyNames = names
            val labels = listOf(getString(R.string.all_water_bodies)) +
                s.waterBodies.map { (n, c) -> getString(R.string.water_body_item, n, c) }
            b.inputWaterBody.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, labels))
            b.inputWaterBody.setText(labels.first(), false)
        }

        val visible = s.visible
        b.textCount.text = when {
            s.error != null -> getString(R.string.err_load, s.error)
            s.loading -> getString(R.string.loading)
            else -> resources.getQuantityString(R.plurals.stations_shown, visible.size, visible.size)
        }

        val codes = visible.map { it.code }
        if (codes != shownCodes) {
            shownCodes = codes
            showMarkers(visible)
            if (s.waterBody != null || s.query.isNotBlank()) zoomTo(visible)
        }
    }

    private fun showMarkers(stations: List<Station>) {
        b.map.overlays.removeAll { it is Marker }
        markers.clear()
        stations.forEach { st ->
            val m = Marker(b.map).apply {
                position = GeoPoint(st.latitude, st.longitude)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                title = st.name
                infoWindow = null // vietoje burbulo naudojamas apatinis skydelis
                setOnMarkerClickListener { _, _ -> vm.select(st); true }
            }
            markers[st.code] = m
            b.map.overlays.add(m)
        }
        applyMarkerIcons()
        b.map.invalidate()
    }

    private fun applyMarkerIcons() {
        val normal = ContextCompat.getDrawable(this, R.drawable.ic_station)
        val selected = ContextCompat.getDrawable(this, R.drawable.ic_station_selected)
        markers.forEach { (code, m) -> m.icon = if (code == selectedCode) selected else normal }
        b.map.invalidate()
    }

    private fun zoomTo(stations: List<Station>) {
        if (stations.isEmpty()) return
        if (stations.size == 1) {
            // per post(), kad įvyktų po ankstesnių (kelių raidžių) filtrų priartinimų
            val p = GeoPoint(stations[0].latitude, stations[0].longitude)
            b.map.post { b.map.controller.setZoom(11.0); b.map.controller.setCenter(p) }
            return
        }
        val box = BoundingBox(
            stations.maxOf { it.latitude }, stations.maxOf { it.longitude },
            stations.minOf { it.latitude }, stations.minOf { it.longitude },
        ).increaseByScale(1.4f)
        b.map.post { b.map.zoomToBoundingBox(box, false) }
    }

    private fun renderDetail(d: DetailState) {
        val station = when (d) {
            DetailState.Hidden -> null
            is DetailState.Loading -> d.station
            is DetailState.Loaded -> d.summary.station
            is DetailState.Failed -> d.station
        }
        selectedCode = station?.code
        applyMarkerIcons()
        if (station == null) { sheet.state = BottomSheetBehavior.STATE_HIDDEN; return }

        b.sheetTitle.text = station.name
        b.sheetSubtitle.text = getString(R.string.water_body_label, station.waterBody)
        b.sheetProgress.visibility = if (d is DetailState.Loading) View.VISIBLE else View.GONE
        b.sheetContent.visibility = if (d is DetailState.Loaded) View.VISIBLE else View.GONE
        b.sheetError.visibility = if (d is DetailState.Failed) View.VISIBLE else View.GONE
        if (d is DetailState.Failed) b.sheetError.text = getString(R.string.err_detail, d.message)

        if (d is DetailState.Loaded) {
            val s = d.summary
            b.valueLevel.text = s.latest?.waterLevel?.let { getString(R.string.cm, fmt(it)) } ?: "–"
            b.valueTemp.text = s.latest?.waterTemperature?.let { getString(R.string.celsius, fmt(it)) } ?: "–"
            b.valueChange.text = s.levelChange24h?.let {
                val arrow = when { it > 0.5 -> "▲"; it < -0.5 -> "▼"; else -> "●" }
                getString(R.string.change_fmt, arrow, (if (it > 0) "+" else "") + fmt(it))
            } ?: "–"
            b.valueChange.setTextColor(ContextCompat.getColor(this, when {
                (s.levelChange24h ?: 0.0) > 0.5 -> R.color.rising
                (s.levelChange24h ?: 0.0) < -0.5 -> R.color.falling
                else -> R.color.steady
            }))
            b.sparkline.values = s.levelSeries
            b.sheetUpdated.text = getString(R.string.updated_fmt, s.latest?.timeUtc ?: "–")
        }
        if (sheet.state == BottomSheetBehavior.STATE_HIDDEN) sheet.state = BottomSheetBehavior.STATE_EXPANDED
        b.map.controller.animateTo(GeoPoint(station.latitude, station.longitude))
    }

    private fun fmt(d: Double) = String.format(Locale.ROOT, "%.1f", d)

    private fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
