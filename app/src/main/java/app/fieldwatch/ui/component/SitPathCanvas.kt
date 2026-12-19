package app.fieldwatch.ui.component

import app.fieldwatch.domain.LanguageText
import app.fieldwatch.domain.MapCameraMarks
import app.fieldwatch.domain.mapPictureAlpha

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fieldwatch.data.PathTiles
import app.fieldwatch.domain.AircraftTrail
import app.fieldwatch.domain.CameraGather
import app.fieldwatch.domain.FlockIndex
import app.fieldwatch.domain.Geo
import app.fieldwatch.domain.MapFooter
import app.fieldwatch.domain.MapFrame
import app.fieldwatch.domain.SignatureClass
import app.fieldwatch.domain.GpsSample
import app.fieldwatch.domain.SitPathPlot
import app.fieldwatch.domain.cameraAt
import app.fieldwatch.domain.cameraCard
import app.fieldwatch.domain.cameraCardFacts
import app.fieldwatch.domain.cameraId
import app.fieldwatch.domain.cameraOnMark
import app.fieldwatch.domain.cameraWinsTap
import app.fieldwatch.domain.camerasOnSpot
import app.fieldwatch.domain.cardAnchor
import app.fieldwatch.ui.ClassGlyphs
import app.fieldwatch.ui.RadioClassBadge
import app.fieldwatch.ui.theme.Cyan
import app.fieldwatch.ui.theme.LocalNightLook
import app.fieldwatch.ui.theme.LocalNightMode
import app.fieldwatch.ui.theme.PhosphorActive
import app.fieldwatch.ui.theme.nightIf
import app.fieldwatch.ui.theme.nightRouteInk
import app.fieldwatch.ui.theme.nightStartRing
import app.fieldwatch.ui.theme.nightYouRing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Lower-left map line. Holds the last reading while this phone wanders in place. */
@Composable
fun rememberMapFooter(
    mode: MapFooter,
    lat: Double?,
    lon: Double?,
    demo: Boolean,
): String? {
    val hold = remember { arrayOfNulls<Geo.MapFooterHold>(1) }
    val next = Geo.settleMapFooter(hold[0], mode, lat, lon, demo)
    hold[0] = next
    return next?.text
}

@Composable
fun SitPathCanvas(
    model: SitPathPlot.Model,
    modifier: Modifier = Modifier,
    tiles: List<PathTiles.Tile> = emptyList(),
    onOpenRadio: (String) -> Unit = {},
    /** Live path fills its parent. Reports keep a fixed picture. */
    expand: Boolean = false,
    /** Height of that fixed picture. The live map ignores this. */
    pictureHeight: Dp = 240.dp,
    viewport: SitPathPlot.Viewport? = null,
    /** Pinch and drag. Null keeps the picture fitted and ignores those gestures. */
    onViewport: ((SitPathPlot.Viewport?) -> Unit)? = null,
    /** Where this phone is now. Blank stays off. The path figure does not pass this. */
    position: String? = null,
    /**
     * Live list only. Distance and bearing from this phone to an advertised pin.
     * Reports leave these unset, including an open sit and the last 15 minutes.
     */
    phoneLat: Double? = null,
    phoneLon: Double? = null,
    /** Privacy mode. Leaves that bearing line off. */
    demoMode: Boolean = false,
    /** Degrees clockwise from north. NaN keeps this frame north-up. */
    courseDeg: Double = Double.NaN,
    /** [MapFrame]. Reports leave this at north-up and leave the button off. */
    mapFrame: Int = MapFrame.NORTH,
    /** Null hides the button and keeps the drawn N. */
    onRotate: (() -> Unit)? = null,
    /** Double-tap after the held view is cleared. Reports leave this null. */
    onToggleClose: (() -> Unit)? = null,
    /** Recenter control while a view is held. Reports fit again on a double-tap. */
    fitButton: Boolean = true,
    /** Blank picture because this map starts at a closer zoom. */
    zoomIn: Boolean = false,
    /** The view is outside a loaded map file. The path still draws. */
    uncovered: Boolean = false,
    /** Live layer on Show live path and Reports → Path. */
    flock: Boolean = false,
    flockIndex: app.fieldwatch.domain.FlockIndex? = null,
    flockRevision: Int = 0,
    /**
     * On draws every camera in this picture. Off draws none.
     * Null [onCycleCameras] draws the live layer when [flock] is on.
     */
    cameraMode: MapCameraMarks = MapCameraMarks.VIEW,
    /**
     * Tap cycles the marks. Null leaves the glyph off, and aircraft cards leave it null.
     * The saved mode still draws when this is set.
     * Show live path also passes [onToggleCameraAlerts] and [onToggleAlertSound].
     * Those taps are the choices that slide out beside the opener.
     * Reports → Path leaves both null and keeps this as the only button.
     */
    onCycleCameras: (() -> Unit)? = null,
    /** Show live path. Null on Reports → Path, which has no camera voice. */
    onToggleCameraAlerts: (() -> Unit)? = null,
    /** Bright speaker inside the camera when any known-camera voice is on. Dim when every voice is off. */
    cameraAlertsOn: Boolean = false,
    /** Show live path. Null on Reports → Path. Covers watched-radio beep and voice. */
    onToggleAlertSound: (() -> Unit)? = null,
    /** Bright speaker when watched-radio sound plays. Dim, with no sound arcs, when it is covered. */
    alertSoundOn: Boolean = true,
    /**
     * Show live path. The second slide-out row. Null on Reports → Path.
     * [MapFrame.ZOOM_NEAR], [MapFrame.ZOOM_CLOSE], or [MapFrame.ZOOM_PATH].
     */
    onChooseZoom: ((Int) -> Unit)? = null,
    /** Under the compass. True only when a camera list is on and loaded. */
    camerasReady: Boolean = false,
    /** South, north, west, east of this picture, including a finger-held view. */
    onTileWindow: ((DoubleArray) -> Unit)? = null,
    /**
     * Reports → Path. South, north, west, east while the finger is down, so map
     * sections can load before the drive line is rebuilt. Null on the live map.
     */
    onHeldTiles: ((DoubleArray) -> Unit)? = null,
    /**
     * Reports → Path. True when a pinch or drag starts, false when the finger lifts.
     * The live map leaves this null, so a drag there does not change its tile load.
     */
    onPathFinger: ((Boolean) -> Unit)? = null,
    /**
     * Reports → Path. A numbered group is one spot. Zooming in draws the
     * others on their own. Show live path keeps a chain of nearby marks.
     */
    splitStacked: Boolean = false,
    /**
     * Reports → Path records the camera picture when the view changes, then
     * slides those paths. The live map leaves this off.
     */
    recordCameras: Boolean = false,
    /**
     * How solid the map pictures are. 1 draws them solid.
     * The drive line, stops, and marks stay solid.
     */
    mapAlpha: Float = 1f,
) {
    val track = MaterialTheme.colorScheme.onSurface
    val night = LocalNightMode.current
    val nightLook = LocalNightLook.current
    val redNight = night && nightLook != 1
    val you = Cyan.nightIf(night)
    val glyphs = classGlyphPainters()
    val pilotPainter = rememberVectorPainter(Icons.Outlined.Person)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline
    val spotBar = lerp(MaterialTheme.colorScheme.surfaceVariant, PhosphorActive.nightIf(night), 0.42f)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val uriHandler = LocalUriHandler.current
    val labelStyle = TextStyle(fontSize = 10.sp, color = muted)
    val gnssInk = GnssDiamond.nightIf(night)
    val flockCountStyle = TextStyle(fontSize = 9.sp, color = Color.Black.nightIf(night))
    val marksMode = if (onCycleCameras != null) {
        cameraMode
    } else if (flock && flockIndex != null) {
        MapCameraMarks.VIEW
    } else {
        MapCameraMarks.OFF
    }
    val flockGen = if (marksMode == MapCameraMarks.VIEW && flock && flockIndex != null) flockRevision else -1
    val sensorCredit = flockGen >= 0
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var selectedGnss by remember { mutableStateOf<String?>(null) }
    var selectedCamera by remember { mutableStateOf<String?>(null) }
    var placedCard by remember { mutableStateOf<MapCardBox?>(null) }
    var boxInWindow by remember { mutableStateOf(Offset.Zero) }
    val appliedCourse = if (onRotate == null) {
        Double.NaN
    } else {
        MapFrame.drawnCourse(
            mapFrame,
            if (viewport == null) null else viewport.heldCourseDeg,
            courseDeg,
        )
    }
    val followHalfM = if (onRotate != null && viewport == null) {
        MapFrame.followMeters(mapFrame)
    } else {
        0f
    }
    // A long sit keeps the picture already drawn until the next one is ready.
    // The turn stays on that picture's heading, so an old line is not spun twice.
    val liveHeld = remember { mutableStateOf<LiveStroke?>(null) }
    val longSit = !recordCameras && SitPathPlot.indexesSegments(model.samples.size)
    val syncCourse = remember { doubleArrayOf(Double.NaN) }
    val motionCourse = when {
        !longSit -> appliedCourse
        liveHeld.value != null -> liveHeld.value!!.course
        syncCourse[0].isFinite() -> syncCourse[0]
        else -> appliedCourse
    }
    if (!longSit) syncCourse[0] = appliedCourse
    // Laid out at the settled heading. A turn rotates that picture instead of rebuilding it.
    val motion = rememberCourseMotion(motionCourse, boxSize.width.toFloat(), boxSize.height.toFloat())
    val gesture = remember { LiveGesture() }
    val camerasShown = onCycleCameras != null && camerasReady
    val mapControl = liveMapControl(
        camerasReady = camerasShown,
        hasCycle = onCycleCameras != null,
        hasAlerts = onToggleCameraAlerts != null,
        hasSound = onToggleAlertSound != null,
    )
    // Reports keeps that layout and slides it. A long sit draws the section on
    // screen while the finger is down. The live map lays the line out again as
    // the view moves, including while a finger is down. A long live line is
    // built off the main thread, and the picture already drawn stays up until
    // that line is ready.
    val pathFrame = if (recordCameras) {
        reportsPathFrame(model, boxSize, viewport, appliedCourse, followHalfM, gesture, motion.padPx.floatValue)
    } else {
        livePathFrame(
            model, boxSize, viewport, appliedCourse, followHalfM, gesture, motion.padPx.floatValue,
            longSit, liveHeld,
        )
    }
    val drawn = pathFrame.prepared
    val layout = drawn?.layout
    val tileLayout = layout
    val pendingView = gesture.pending
    // Reports lays the new picture out after the finger lifts. A long live sit
    // does the same wait while its line is built. The viewport changes first.
    // Leave the slid picture alone until that new picture is the one on screen,
    // or the map snaps back and then jumps.
    val pictureReady = if (pathFrame.waitsForLayout || recordCameras) {
        sameView(pathFrame.laidFor, pendingView)
    } else {
        true
    }
    if (pendingView != null && layout != null && pictureReady && sameView(viewport, pendingView)) {
        gesture.pending = null
        val working = gesture.working
        val cx = (layout.pictureLeft + layout.pictureRight) / 2f
        val cy = (layout.pictureTop + layout.pictureBottom) / 2f
        if (working == null || sameView(working, viewport)) {
            gesture.shift.clear(cx, cy)
            gesture.working = viewport
            if (!gesture.finger) gesture.padPx.floatValue = 0f
        } else if (viewport != null) {
            syncPictureShift(layout, viewport, working, gesture.shift)
        }
    } else if (layout != null && gesture.finger && gesture.pending == null) {
        val working = gesture.working
        if (working != null) {
            val base = viewport ?: SitPathPlot.viewportOf(layout, appliedCourse)
            if (!sameView(working, base)) syncPictureShift(layout, base, working, gesture.shift)
        }
    }
    val routeBlue = pathFrame.blue
    val routeGreen = pathFrame.green
    val onTileWindowRef = remember { mutableStateOf(onTileWindow) }
    onTileWindowRef.value = onTileWindow
    LaunchedEffect(tileLayout) {
        val window = tileLayout?.tileWindow() ?: return@LaunchedEffect
        onTileWindowRef.value?.invoke(window)
    }
    val cameraIndex = if (flockGen >= 0) flockIndex else null
    val cameraHold = remember { arrayOfNulls<CameraGather>(1) }
    val cameraHoldIndex = remember { arrayOfNulls<FlockIndex>(1) }
    val cameraMarks = remember(layout, cameraIndex, flockGen) {
        val lay = layout
        val index = cameraIndex
        if (lay == null || index == null) {
            cameraHold[0] = null
            cameraHoldIndex[0] = null
            emptyList()
        } else {
            val prev = if (cameraHoldIndex[0] === index) cameraHold[0] else null
            val (next, packed) = cameraMarksFor(lay, index, prev)
            cameraHold[0] = next
            cameraHoldIndex[0] = index
            packed
        }
    }
    val cameraBold = onCycleCameras != null || expand
    val cameraStamp = remember(recordCameras, cameraMarks, layout, night, redNight, cameraBold, measurer) {
        val lay = layout
        if (!recordCameras || lay == null || cameraMarks.isEmpty()) {
            null
        } else {
            recordFlockMarks(lay, cameraMarks, night, flockCountStyle, cameraBold, measurer, redNight)
        }
    }
    val clusters = remember(layout, model) {
        val lay = layout
        if (lay == null) {
            emptyList()
        } else {
            val numberOf: (SitPathPlot.Dot) -> Int = { dot ->
                val i = model.dots.indexOfFirst { it.key == dot.key }
                if (i < 0) 1 else i + 1
            }
            SitPathPlot.clusters(lay.dots, chain = !splitStacked, numberOf = numberOf)
        }
    }
    val selected = clusters.firstOrNull { it.id == selectedId }
    val markers = remember(layout, model.live, boxSize.width) {
        pathMarkers(layout, model.live, boxSize.width.toFloat(), measurer, labelStyle)
    }
    val startWord = LanguageText.text("ui.start.label")
    val endWord = if (model.live) LanguageText.text("ui.now.label") else LanguageText.text("ui.end.label")
    val traceSamples = layout?.samples
    val pathWords = remember(traceSamples, startWord, endWord, labelStyle) {
        val trace = traceSamples
        if (trace == null || trace.size < 2) {
            null
        } else {
            PathWords(
                marks = SitPathPlot.quarterSamples(trace).map { idx ->
                    TimedMark(idx, measurer.measure(TIME_FMT.format(Date(trace[idx].at)), labelStyle))
                },
                start = measurer.measure(startWord, labelStyle),
                end = measurer.measure(endWord, labelStyle),
            )
        }
    }
    val layoutRef = remember { mutableStateOf(layout) }
    val viewportRef = remember { mutableStateOf(viewport) }
    val onViewportRef = remember { mutableStateOf(onViewport) }
    val onHeldTilesRef = remember { mutableStateOf(onHeldTiles) }
    val onPathFingerRef = remember { mutableStateOf(onPathFinger) }
    val courseRef = remember { mutableStateOf(Double.NaN) }
    val onToggleRef = remember { mutableStateOf(onToggleClose) }
    val tapRef = remember { mutableStateOf<(Offset) -> Unit>({ }) }
    val lastTapMs = remember { mutableLongStateOf(0L) }
    val choicesOpen = remember { mutableStateOf(false) }
    LaunchedEffect(mapControl) {
        if (mapControl != LiveMapControl.CHOICES) choicesOpen.value = false
    }
    layoutRef.value = layout
    viewportRef.value = viewport
    onViewportRef.value = onViewport
    onHeldTilesRef.value = onHeldTiles
    onPathFingerRef.value = onPathFinger
    courseRef.value = appliedCourse
    onToggleRef.value = onToggleClose
    val showRecenter = fitButton && viewport != null && onViewport != null
    val compass = onRotate != null
    val compassLift = 56.dp
    fun cardTop(onRight: Boolean): Dp {
        val chrome = if (
            (onRight && compass) ||
            (onRight && showRecenter && !compass) ||
            (!onRight && showRecenter && compass)
        ) {
            compassLift
        } else {
            8.dp
        }
        val menuDrop = if (choicesOpen.value && mapControl == LiveMapControl.CHOICES) {
            (CAMERA_BUTTON_DP + CAMERA_CHOICE_GAP_DP).dp
        } else {
            0.dp
        }
        return if (onRight && mapControl != LiveMapControl.NONE) {
            maxOf(chrome, cameraCardClearDp(compass).dp + menuDrop)
        } else {
            chrome
        }
    }
    fun mapCard(key: String, minWidth: Dp = 0.dp): Modifier {
        val shape = RoundedCornerShape(8.dp)
        return Modifier
            .widthIn(min = minWidth, max = 248.dp)
            .onGloballyPositioned { coords ->
                val origin = coords.positionInWindow() - boxInWindow
                val w = coords.size.width.toFloat()
                val h = coords.size.height.toFloat()
                placedCard = MapCardBox(key, origin.x, origin.y, origin.x + w, origin.y + h)
            }
            .clip(shape)
            .background(surface)
            .border(1.dp, outline, shape)
    }
    fun handleTap(raw: Offset) {
        val lay = layout
        val pos = if (lay == null) {
            raw
        } else {
            val src = SitPathPlot.pictureSource(
                raw.x,
                raw.y,
                gesture.shift.originX,
                gesture.shift.originY,
                gesture.shift.centerX,
                gesture.shift.centerY,
                gesture.shift.scale,
                motion.screenTurnDeg(),
                (lay.pictureLeft + lay.pictureRight) / 2f,
                (lay.pictureTop + lay.pictureBottom) / 2f,
            )
            Offset(src.x, src.y)
        }
        val gnssHit = if (lay == null) emptyList() else gnssAt(model.gnss, lay, pos.x, pos.y)
        val radio = SitPathPlot.clusterAt(clusters, pos.x, pos.y, markers)
        val cam = if (lay == null) {
            null
        } else {
            cameraAt(cameraMarks, pos.x, pos.y) { lat, lon ->
                val pt = lay.project(lat, lon)
                pt.x to pt.y
            }
        }
        val gnssD = gnssHit.minOfOrNull { pin ->
            val pt = lay!!.project(pin.lat, pin.lon)
            hypot(pt.x - pos.x, pt.y - pos.y)
        }
        val radioD = radio?.let { hypot(it.center.x - pos.x, it.center.y - pos.y) }
        val camD = if (cam == null || lay == null) {
            null
        } else {
            val pt = lay.project(cam.lat, cam.lon)
            hypot(pt.x - pos.x, pt.y - pos.y)
        }
        if (cam != null && camD != null && cameraWinsTap(camD, gnssD, radioD)) {
            val id = cameraId(cam)
            val open = selectedCamera
            val anchor = if (open == null) null else cameraMarks.firstOrNull { cameraId(it) == open }
            val openIds = if (anchor == null) {
                emptySet()
            } else {
                camerasOnSpot(cameraMarks, anchor) { lat, lon ->
                    val pt = lay!!.project(lat, lon)
                    pt.x to pt.y
                }.map { cameraId(it) }.toSet()
            }
            selectedCamera = if (id == open || id in openIds) null else id
            selectedGnss = null
            selectedId = null
            return
        }
        selectedCamera = null
        val pickGnss = gnssHit.isNotEmpty() && (radioD == null || gnssD!! <= radioD)
        if (pickGnss) {
            val id = gnssHit.joinToString("|") { gnssId(it) }
            selectedGnss = if (selectedGnss == id) null else id
            selectedId = null
        } else {
            selectedGnss = null
            selectedId = when {
                radio == null -> null
                selectedId == radio.id -> null
                else -> radio.id
            }
        }
    }
    tapRef.value = { pos ->
        // The choice plates and the compass sit above the map, so their taps do not arrive here.
        if (choicesOpen.value) choicesOpen.value = false
        handleTap(pos)
    }
    val frame = if (expand) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(pictureHeight)
    val gestures = if (onViewport == null) {
        Modifier.pointerInput(Unit) {
            detectTapGestures { tapRef.value(it) }
        }
    } else {
        Modifier.pointerInput(Unit) {
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var armed = false
                try {
                    var zoomAccum = 1f
                    var panAccum = Offset.Zero
                    var tapAt = down.position
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        tapAt = pressed.first().position
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        val focus = event.calculateCentroid(useCurrent = true)
                        if (!armed) {
                            zoomAccum *= zoom
                            panAccum += pan
                            val past = pressed.size >= 2 ||
                                abs(1f - zoomAccum) > 0.08f ||
                                panAccum.getDistance() > slop
                            if (past) {
                                armed = true
                                if (layoutRef.value != null) {
                                    if (recordCameras) {
                                        gesture.heldTiles = null
                                        armLiveCamera(
                                            zoomAccum, panAccum, focus, gesture, layoutRef, viewportRef,
                                            onViewportRef, courseRef, motion, publish = false,
                                        )
                                        onPathFingerRef.value?.invoke(true)
                                        offerHeldTiles(gesture, layoutRef, onHeldTilesRef)
                                    } else {
                                        armLiveCamera(
                                            zoomAccum, panAccum, focus, gesture, layoutRef, viewportRef,
                                            onViewportRef, courseRef, motion, publish = true,
                                        )
                                    }
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } else {
                            dragLiveCamera(
                                zoom, pan, focus, gesture, layoutRef, viewportRef,
                                onViewportRef, courseRef, motion, publish = !recordCameras,
                            )
                            if (recordCameras) offerHeldTiles(gesture, layoutRef, onHeldTilesRef)
                            event.changes.forEach { it.consume() }
                        }
                    }
                    if (armed) {
                        releaseLiveCamera(gesture, layoutRef, viewportRef, onViewportRef, onPathFingerRef)
                    } else {
                        val now = down.uptimeMillis
                        if (now - lastTapMs.longValue <= 280L) {
                            lastTapMs.longValue = 0L
                            gesture.finger = false
                            gesture.working = null
                            gesture.pending = null
                            gesture.padPx.floatValue = 0f
                            val lay = layoutRef.value
                            if (lay != null) {
                                gesture.shift.clear(
                                    (lay.pictureLeft + lay.pictureRight) / 2f,
                                    (lay.pictureTop + lay.pictureBottom) / 2f,
                                )
                            }
                            viewportRef.value = null
                            onViewportRef.value?.invoke(null)
                            onToggleRef.value?.invoke()
                        } else {
                            lastTapMs.longValue = now
                            tapRef.value(tapAt)
                        }
                    }
                } finally {
                    if (armed && gesture.finger) {
                        releaseLiveCamera(gesture, layoutRef, viewportRef, onViewportRef, onPathFingerRef)
                    }
                }
            }
        }
    }
    Box(
        modifier
            .then(frame)
            .onSizeChanged { boxSize = it }
            .onGloballyPositioned { boxInWindow = it.positionInWindow() },
    ) {
        Canvas(
            Modifier
                .matchParentSize()
                .clipToBounds()
                .then(gestures),
        ) {
            val lay = layout ?: return@Canvas
            fun onMap(x: Float, y: Float) = lay.onPicture(x, y)
            fun labelAt(x: Float, y: Float, textW: Int, textH: Int, dx: Float, dy: Float) = Offset(
                (x + dx).coerceIn(lay.pictureLeft, (lay.pictureRight - textW).coerceAtLeast(lay.pictureLeft)),
                (y + dy).coerceIn(lay.pictureTop, (lay.pictureBottom - textH).coerceAtLeast(lay.pictureTop)),
            )
            val shift = gesture.shift
            val turn = motion.screenTurnDeg()
            val pivotX = (lay.pictureLeft + lay.pictureRight) / 2f
            val pivotY = (lay.pictureTop + lay.pictureBottom) / 2f
            val moving = shift.revision.intValue != Int.MIN_VALUE && (turn != 0f || !shift.idle())
            val reach = max(lay.pictureRight - lay.pictureLeft, lay.pictureBottom - lay.pictureTop)
            fun seen(x: Float, y: Float) = if (moving) lay.nearPicture(x, y, reach) else lay.nearPicture(x, y)
            fun onScreen(x: Float, y: Float) = if (moving) seen(x, y) else onMap(x, y)
            fun placed(x: Float, y: Float): Offset {
                if (!moving) return Offset(x, y)
                val p = SitPathPlot.picturePoint(
                    x, y,
                    shift.originX, shift.originY, shift.centerX, shift.centerY,
                    shift.scale, turn, pivotX, pivotY,
                )
                return Offset(p.x, p.y)
            }
            fun DrawScope.drawMoved(block: DrawScope.() -> Unit) {
                if (!moving) {
                    block()
                    return
                }
                val canvas = drawContext.canvas
                canvas.save()
                try {
                    // The turn is around the picture. The drag then moves that result.
                    canvas.translate(shift.centerX, shift.centerY)
                    canvas.scale(shift.scale, shift.scale)
                    canvas.translate(-shift.originX, -shift.originY)
                    canvas.translate(pivotX, pivotY)
                    canvas.rotate(turn)
                    canvas.translate(-pivotX, -pivotY)
                    block()
                } finally {
                    canvas.restore()
                }
            }
            clipRect(lay.plotLeft, lay.plotTop, lay.plotRight, lay.plotBottom) {
                val heldView = gesture.working
                val fingerView = if (
                    recordCameras &&
                    heldView != null &&
                    !sameView(pathFrame.laidFor, heldView)
                ) {
                    heldView
                } else {
                    null
                }
                val screenProject = if (fingerView == null) {
                    null
                } else {
                    SitPathPlot.heldProject(
                        fingerView, lay.plotLeft, lay.plotTop, lay.plotRight, lay.plotBottom,
                    )
                }
                if (screenProject != null) {
                    // On the screen, not in the slid picture, so a new section is visible
                    // before the drive line is laid out again.
                    drawMapTiles(tiles, screenProject, alpha = mapPictureAlpha(mapAlpha), night = night, nightLook = nightLook)
                } else {
                    drawMoved { drawMapTiles(tiles, lay.project, alpha = mapPictureAlpha(mapAlpha), night = night, nightLook = nightLook) }
                }
            }
            clipRect(lay.pictureLeft, lay.pictureTop, lay.pictureRight, lay.pictureBottom) {
                if (lay.samples.size >= 2) {
                    val route = Stroke(
                        width = ROUTE_PX,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )
                    val trace = lay.samples
                    val words = pathWords
                    drawMoved {
                        val blue = routeBlue
                        val green = routeGreen
                        if (blue != null && green != null) {
                            drawPath(blue, nightRouteInk(redNight, RouteBlue), style = route)
                            drawPath(green, nightRouteInk(redNight, PhosphorActive.copy(alpha = 0.9f)), style = route)
                        }
                        drawn?.stopCenters?.forEach { pt ->
                            if (!seen(pt.x, pt.y)) return@forEach
                            drawCircle(
                                PhosphorActive.copy(alpha = 0.22f),
                                radius = 16f,
                                center = Offset(pt.x, pt.y),
                            )
                        }
                        if (words != null) {
                            for (mark in words.marks) {
                                val sample = trace[mark.index]
                                val pt = lay.project(sample.lat, sample.lon)
                                if (!onScreen(pt.x, pt.y)) continue
                                drawCircle(muted, radius = 3f, center = Offset(pt.x, pt.y))
                                if (!moving) {
                                    drawText(
                                        mark.text,
                                        topLeft = labelAt(
                                            pt.x, pt.y, mark.text.size.width, mark.text.size.height,
                                            6f, -mark.text.size.height - 2f,
                                        ),
                                    )
                                }
                            }
                            val start = lay.project(trace.first().lat, trace.first().lon)
                            if (onScreen(start.x, start.y)) {
                                drawStartDot(start.x, start.y, nightStartRing(redNight))
                                if (!moving) {
                                    drawText(
                                        words.start,
                                        topLeft = labelAt(
                                            start.x, start.y, words.start.size.width, words.start.size.height, 8f, -6f,
                                        ),
                                    )
                                }
                            }
                            val end = lay.project(trace.last().lat, trace.last().lon)
                            if (onScreen(end.x, end.y) && !moving) {
                                drawText(
                                    words.end,
                                    topLeft = labelAt(
                                        end.x, end.y, words.end.size.width, words.end.size.height,
                                        10f, -words.end.size.height - 4f,
                                    ),
                                )
                            }
                        }
                    }
                    if (moving && words != null) {
                        for (mark in words.marks) {
                            val sample = trace[mark.index]
                            val pt = lay.project(sample.lat, sample.lon)
                            if (!onScreen(pt.x, pt.y)) continue
                            val at = placed(pt.x, pt.y)
                            drawText(
                                mark.text,
                                topLeft = labelAt(
                                    at.x, at.y, mark.text.size.width, mark.text.size.height,
                                    6f, -mark.text.size.height - 2f,
                                ),
                            )
                        }
                        val start = lay.project(trace.first().lat, trace.first().lon)
                        if (onScreen(start.x, start.y)) {
                            val at = placed(start.x, start.y)
                            drawText(
                                words.start,
                                topLeft = labelAt(at.x, at.y, words.start.size.width, words.start.size.height, 8f, -6f),
                            )
                        }
                        val end = lay.project(trace.last().lat, trace.last().lon)
                        if (onScreen(end.x, end.y)) {
                            val at = placed(end.x, end.y)
                            drawText(
                                words.end,
                                topLeft = labelAt(
                                    at.x, at.y, words.end.size.width, words.end.size.height,
                                    10f, -words.end.size.height - 4f,
                                ),
                            )
                        }
                    }
                }
                drawMoved { drawAdvertised(lay, model.craft, model.pilots, model.dots, pilotPainter) }
            }
            if (cameraMarks.isNotEmpty() && cameraIndex != null) {
                clipRect(lay.plotLeft, lay.plotTop, lay.plotRight, lay.plotBottom) {
                    drawMoved {
                        val stamp = cameraStamp
                        if (stamp != null) {
                            drawCameraStamp(stamp)
                        } else {
                            drawFlockMarks(
                                lay,
                                cameraIndex,
                                night,
                                measurer,
                                flockCountStyle,
                                bold = cameraBold,
                                prepared = cameraMarks,
                                redWords = redNight,
                            )
                        }
                    }
                }
            }
            clipRect(lay.pictureLeft, lay.pictureTop, lay.pictureRight, lay.pictureBottom) {
                drawMoved {
                    clusters.forEach { cluster ->
                        if (!seen(cluster.center.x, cluster.center.y)) return@forEach
                        val pt = Offset(cluster.center.x, cluster.center.y)
                        if (expand) {
                            drawCircle(Color.White, 17f, pt)
                            drawCircle(Color(0xFF0F172A), 17f, pt, style = Stroke(width = 2.2f))
                        }
                        if (cluster.stacked) {
                            val hot = selected?.id == cluster.id
                            val radius = if (hot) 18f else 15f
                            if (moving) drawCountPlate(pt, radius) else drawCountBadge(pt, cluster.members.size, radius, measurer, redNight)
                        } else {
                            val m = cluster.members.single()
                            val fill = discColor(m.dot, night)
                            val painter = glyphs[m.dot.classKind] ?: glyphs[null]!!
                            drawClassDisc(pt, 12f, fill, painter)
                        }
                    }
                    if (lay.samples.isNotEmpty()) {
                        val end = lay.project(lay.samples.last().lat, lay.samples.last().lon)
                        if (seen(end.x, end.y)) drawYouDot(end.x, end.y, 6.2f, you, nightYouRing(redNight))
                    }
                    model.gnss.forEach { pin ->
                        val pt = lay.project(pin.lat, pin.lon)
                        if (!seen(pt.x, pt.y)) return@forEach
                        drawGnssDiamond(Offset(pt.x, pt.y), gnssInk)
                    }
                }
                if (moving) {
                    clusters.forEach { cluster ->
                        if (!cluster.stacked || !seen(cluster.center.x, cluster.center.y)) return@forEach
                        drawCountNumber(placed(cluster.center.x, cluster.center.y), cluster.members.size, measurer, redNight)
                    }
                }
            }
            val camPick = if (selected == null && selectedGnss == null) {
                cameraMarks.firstOrNull { cameraId(it) == selectedCamera }
            } else {
                null
            }
            val leaderAt = if (selected != null && onScreen(selected.center.x, selected.center.y)) {
                Offset(selected.center.x, selected.center.y)
            } else if (camPick != null) {
                val pt = lay.project(camPick.lat, camPick.lon)
                if (onScreen(pt.x, pt.y)) Offset(pt.x, pt.y) else null
            } else {
                null
            }
            val leader = leaderAt?.let { placed(it.x, it.y) }
            val cardKey = when {
                selected != null -> "r:${selected.id}"
                selectedGnss != null -> "g:$selectedGnss"
                camPick != null -> "c:${cameraId(camPick)}"
                else -> null
            }
            val box = placedCard
            if (leader != null && box != null && cardKey != null && box.key == cardKey) {
                val (ex, ey) = cardAnchor(leader.x, leader.y, box.left, box.top, box.right, box.bottom)
                drawLine(outline, leader, Offset(ex, ey), strokeWidth = 2f)
            }
            val barW = (size.width - 32f) * lay.scaleBarFrac
            val barLabel = scaleLabel(lay.scaleBarM)
            val measured = measurer.measure(barLabel, labelStyle)
            val groupW = barW + 8f + measured.size.width
            val barX = ((size.width - groupW) / 2f).coerceAtLeast(8f)
            val barY = size.height - 16f
            drawLine(muted, Offset(barX, barY), Offset(barX + barW, barY), strokeWidth = 3f)
            drawLine(muted, Offset(barX, barY - 5f), Offset(barX, barY + 5f), strokeWidth = 3f)
            drawLine(muted, Offset(barX + barW, barY - 5f), Offset(barX + barW, barY + 5f), strokeWidth = 3f)
            drawText(measured, topLeft = Offset(barX + barW + 8f, barY - measured.size.height / 2f))
            if (onRotate == null) {
                val n = measurer.measure("N", labelStyle)
                drawText(n, topLeft = Offset(size.width - n.size.width - 10f, 8f))
            }
        }
        val mapTile = tiles.firstOrNull()
        val layForCredit = layout
        if (layForCredit != null && boxSize.height > 0 && (mapTile != null || sensorCredit)) {
            val mapCredit = mapTile?.basemap
            val bottomPad = with(density) { mapEdgePad(boxSize.height - layForCredit.plotBottom) }
            val endPad = with(density) { mapEdgePad(boxSize.width - layForCredit.plotRight) }
            val half = with(density) {
                ((layForCredit.plotRight - layForCredit.plotLeft) / 2f).toDp() - 4.dp
            }.coerceAtLeast(0.dp)
            val caution = mapCredit?.cautionKey?.let { LanguageText.text(it) }
            val lines = PathTiles.creditLines(mapTile, sensorCredit, caution)
            val link = PathTiles.creditLink(mapTile, sensorCredit)
            MapCreditChip(
                lines = lines,
                link = link,
                onOpen = { runCatching { uriHandler.openUri(it) } },
                color = track,
                textStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                maxWidth = half,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = endPad, bottom = bottomPad),
            )
        }
        if (tiles.isEmpty() && zoomIn) {
            Text(
                LanguageText.text("map.zoom.in"),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .background(surface.copy(alpha = 0.88f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
        val here = position
        if (!here.isNullOrBlank() && layForCredit != null && boxSize.height > 0) {
            val bottomPad = with(density) { mapEdgePad(boxSize.height - layForCredit.plotBottom) }
            val startPad = with(density) { mapEdgePad(layForCredit.plotLeft) }
            val half = with(density) {
                ((layForCredit.plotRight - layForCredit.plotLeft) / 2f).toDp() - 4.dp
            }.coerceAtLeast(0.dp)
            Text(
                here,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = startPad, bottom = bottomPad)
                    .widthIn(max = half)
                    .background(surface.copy(alpha = 0.84f), RoundedCornerShape(2.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                color = track,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (tiles.isEmpty() && uncovered) {
            val aboveNotices = if (layForCredit != null && boxSize.height > 0) {
                val bottomPad = with(density) { mapEdgePad(boxSize.height - layForCredit.plotBottom) }
                bottomPad + with(density) { 11.sp.toDp() } + 6.dp
            } else {
                20.dp
            }
            MapGapNote(
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = aboveNotices),
            )
        }
        val gnssCard = model.gnss.filter { gnssId(it) in selectedGnss.orEmpty().split("|") }
        if (gnssCard.isNotEmpty()) {
            val anchor = layout?.project(gnssCard.first().lat, gnssCard.first().lon)
            val onRight = (anchor?.x ?: 0f) < (boxSize.width / 2f)
            Column(
                Modifier
                    .align(if (onRight) Alignment.TopEnd else Alignment.TopStart)
                    .padding(start = 8.dp, top = cardTop(onRight), end = 8.dp, bottom = 8.dp)
                    .then(mapCard("g:$selectedGnss"))
                    .padding(8.dp),
            ) {
                Text(
                    if (gnssCard.size == 1) LanguageText.text("ui.gnss.detection") else "${gnssCard.size} GNSS detections",
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                )
                gnssCard.forEach { pin ->
                    Text(
                        "${pin.title()} · ${pin.confidence}",
                        style = MaterialTheme.typography.bodySmall,
                        color = track,
                    )
                    Text(
                        pin.whenLine(),
                        style = MaterialTheme.typography.labelSmall,
                        color = muted,
                    )
                    Text(
                        pin.detail.trim().ifBlank { LanguageText.text("ui.signal.changed") },
                        style = MaterialTheme.typography.bodySmall,
                        color = track,
                    )
                }
            }
        } else if (selected != null) {
            val onRight = selected.center.x < (boxSize.width / 2f)
            Column(
                Modifier
                    .align(if (onRight) Alignment.TopEnd else Alignment.TopStart)
                    .padding(start = 8.dp, top = cardTop(onRight), end = 8.dp, bottom = 8.dp)
                    .then(mapCard("r:${selected.id}")),
            ) {
                Text(
                    LanguageText.text(
                        if (model.live) "ui.radios.here" else "ui.1.alert.here",
                        mapOf("n" to selected.members.size.toString()),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(spotBar)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = track,
                    textAlign = TextAlign.Center,
                )
                Column(Modifier.padding(8.dp)) {
                selected.members.forEach { m ->
                    val accent = discColor(m.dot, night)
                    val obs = m.dot.observerNotes.trim()
                    Row(
                        modifier = Modifier
                            .clickable { onOpenRadio(m.dot.key) }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${m.number}",
                            style = MaterialTheme.typography.labelSmall,
                            color = muted,
                            modifier = Modifier.width(16.dp),
                        )
                        RadioClassBadge(m.dot.classKind, accent, compact = true)
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                m.dot.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = track,
                                maxLines = 2,
                            )
                            if (obs.isNotEmpty()) {
                                Text(
                                    obs,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = you,
                                    maxLines = 2,
                                )
                            }
                            if (m.dot.advertised) {
                                AircraftTrail.motionLines(m.dot.altM, m.dot.headingDeg, m.dot.speedMps)
                                    .forEach { line ->
                                        Text(
                                            line,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = muted,
                                        )
                                    }
                                if (m.dot.emergencyWhen.isNotEmpty()) {
                                    Text(
                                        LanguageText.text(
                                            "reports.aircraft.emergency.when",
                                            mapOf("when" to m.dot.emergencyWhen),
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmergencyInk,
                                    )
                                }
                                Geo.liveRange(phoneLat, phoneLon, m.dot.lat, m.dot.lon, demoMode)?.let { range ->
                                    Text(
                                        range,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = muted,
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        } else {
            val picked = cameraMarks.firstOrNull { cameraId(it) == selectedCamera }
            val index = cameraIndex
            val lay = layout
            if (picked != null && index != null && lay != null) {
                val group = camerasOnSpot(cameraMarks, picked) { lat, lon ->
                    val pt = lay.project(lat, lon)
                    pt.x to pt.y
                }
                val anchor = lay.project(picked.lat, picked.lon)
                val onRight = anchor.x < (boxSize.width / 2f)
                val nowMs = System.currentTimeMillis()
                val phoneYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
                val stamp = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
                Column(
                    Modifier
                        .align(if (onRight) Alignment.TopEnd else Alignment.TopStart)
                        .padding(start = 8.dp, top = cardTop(onRight), end = 8.dp, bottom = 8.dp)
                        .then(mapCard("c:${cameraId(picked)}", minWidth = 168.dp))
                        .padding(8.dp),
                ) {
                    group.forEachIndexed { i, mark ->
                        if (i > 0) Spacer(Modifier.height(8.dp))
                        val cam = if (mark.count == 1) cameraOnMark(index, mark) else null
                        val card = cameraCard(mark, cam?.brand?.trim().orEmpty())
                        val kind = LanguageText.text(card.kindKey)
                        Text(kind, style = MaterialTheme.typography.labelSmall, color = muted)
                        if (card.count > 1) {
                            Text(
                                card.count.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = track,
                            )
                        }
                        if (card.brand.isNotBlank() && !card.brand.equals(kind, ignoreCase = true)) {
                            Text(
                                card.brand,
                                style = MaterialTheme.typography.bodySmall,
                                color = track,
                                maxLines = 2,
                            )
                        }
                        if (card.facing.isNotBlank()) {
                            Text(
                                LanguageText.text("ui.map.camera.facing", mapOf("dir" to card.facing)),
                                style = MaterialTheme.typography.bodySmall,
                                color = track,
                                maxLines = 2,
                            )
                        }
                        for (line in cameraCardFacts(mark.count, cam, card.brand, nowMs, phoneYear) { millis ->
                            stamp.format(java.util.Date(millis))
                        }) {
                            Text(
                                line,
                                style = MaterialTheme.typography.bodySmall,
                                color = track,
                                maxLines = 4,
                            )
                        }
                    }
                }
            }
        }
        if (showRecenter) {
            TextButton(
                onClick = { onViewport?.invoke(null) },
                modifier = Modifier
                    .align(if (compass) Alignment.TopStart else Alignment.TopEnd)
                    .padding(8.dp),
            ) {
                Text(LanguageText.text("display.recenter"))
            }
        }
        if (onRotate != null) {
            TurningCompass(
                frame = mapFrame,
                motion = motion,
                onClick = onRotate,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
            )
        }
        val cycle = onCycleCameras
        val alertTap = onToggleCameraAlerts
        val soundTap = onToggleAlertSound
        if (mapControl != LiveMapControl.NONE && boxSize.width > 8) {
            val placed = cameraUnderCompass(
                boxSize.width.toFloat(),
                with(density) { 1.dp.toPx() },
                compass,
            )
            when (mapControl) {
                LiveMapControl.CHOICES -> MapCameraChoices(
                    marks = cameraMode,
                    alertsOn = cameraAlertsOn,
                    soundOn = alertSoundOn,
                    onToggleMarks = cycle!!,
                    onToggleAlerts = alertTap!!,
                    onToggleSound = soundTap!!,
                    leftPx = placed.left,
                    topPx = placed.top,
                    open = choicesOpen.value,
                    onOpenChange = { choicesOpen.value = it },
                    mapFrame = mapFrame,
                    onPickZoom = { zoom ->
                        if (viewport != null) onViewport?.invoke(null)
                        onChooseZoom?.invoke(zoom)
                    },
                )
                LiveMapControl.SOUND -> MapAlertSoundButton(
                    soundOn = alertSoundOn,
                    onClick = soundTap!!,
                    modifier = Modifier.offset { IntOffset(placed.left.toInt(), placed.top.toInt()) },
                )
                LiveMapControl.MARKS -> MapCameraButton(
                    mode = cameraMode,
                    onClick = cycle!!,
                    modifier = Modifier.offset { IntOffset(placed.left.toInt(), placed.top.toInt()) },
                )
                LiveMapControl.NONE -> Unit
            }
        }
    }
}

@Composable
private fun TurningCompass(
    frame: Int,
    motion: CourseMotion,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MapCompassButton(
        frame = frame,
        northDeg = motion.shownDeg(),
        onClick = onClick,
        modifier = modifier,
    )
}

/** Matches MapCompassButton: 4 dp from the corner, 48 dp plate. */
internal const val COMPASS_PAD_DP = 4f
internal const val COMPASS_SIZE_DP = 48f

/** Matches MapCameraButton. */
internal const val CAMERA_BUTTON_DP = 36f

/** Space between the compass and the camera control. */
internal const val CAMERA_UNDER_GAP_DP = 8f

/** Space between the live-map choices as they slide out. */
internal const val CAMERA_CHOICE_GAP_DP = 4f

/**
 * How far a live-map choice sits left of the opener, in dp.
 * Index 0 is the map marks, beside the opener. Index 1 is the camera alerts.
 * Index 2 is the radio sound, farthest left.
 * [shown] is 0 while they are stacked on the opener and 1 when they are open.
 */
internal fun cameraChoiceShiftDp(index: Int, shown: Float): Float {
    if (index < 0 || shown <= 0f) return 0f
    return (index + 1) * (CAMERA_BUTTON_DP + CAMERA_CHOICE_GAP_DP) * shown.coerceIn(0f, 1f)
}

/**
 * How far the zoom row sits below the choice row, in dp.
 * [shown] is 0 while the row is stacked on the opener and 1 when it is open.
 */
internal fun zoomRowDropDp(shown: Float): Float {
    if (shown <= 0f) return 0f
    return (CAMERA_BUTTON_DP + CAMERA_CHOICE_GAP_DP) * shown.coerceIn(0f, 1f)
}

/**
 * Column under the choice row. 2 is under mute, the twice-as-close view.
 * 1 is the close view. 0 is the whole path, beside the opener.
 */
internal fun zoomChoiceIndex(zoom: Int): Int = when (zoom) {
    MapFrame.ZOOM_NEAR -> 2
    MapFrame.ZOOM_CLOSE -> 1
    else -> 0
}

/** Smallest share of the live list area the path map keeps. */
internal const val LIVE_PATH_SPLIT_MIN = 0.22f

/** Largest share of the live list area the path map takes. The list keeps the rest. */
internal const val LIVE_PATH_SPLIT_MAX = 0.78f

/**
 * On a very short pane the zoom row can need more than [LIVE_PATH_SPLIT_MAX].
 * The map stops here so a sliver of the list remains.
 */
internal const val LIVE_PATH_SPLIT_CAP = 0.92f

/** Drag bar between the live path map and the list, in dp. */
internal const val LIVE_PATH_HANDLE_DP = 22f

/**
 * Bottom of the open zoom row, from the top of the map, in dp.
 */
internal fun liveMapZoomRowHeightDp(): Float {
    val openerTop = COMPASS_PAD_DP + COMPASS_SIZE_DP + CAMERA_UNDER_GAP_DP
    return openerTop + zoomRowDropDp(1f) + CAMERA_BUTTON_DP
}

/**
 * Space under the map picture. Matches the live layout pad (16 px) and the
 * scale-bar reserve (44 px). The credit sits just above that.
 */
internal const val MAP_CREDIT_INSET_PX = 16f + 44f

/** One credit line: 11 sp, plus the chip's vertical padding. */
internal const val MAP_CREDIT_LINE_DP = 16f

/** The credit chip's own gap above the scale bar. */
internal const val MAP_CREDIT_PAD_DP = 2f

/** Clear space between the zoom row and the credit. */
internal const val MAP_CREDIT_GAP_DP = 8f

/**
 * Shortest map that keeps both choice rows on the picture and the credit under them.
 * [pxPerDp] is the screen density. The result is in px.
 */
internal fun liveMapMinHeightPx(pxPerDp: Float): Float {
    val buttons = liveMapZoomRowHeightDp() * pxPerDp
    val below = (MAP_CREDIT_GAP_DP + MAP_CREDIT_PAD_DP + MAP_CREDIT_LINE_DP) * pxPerDp
    return buttons + MAP_CREDIT_INSET_PX + below
}

/**
 * Smallest map share that still shows the open zoom row.
 * [columnPx] is the whole split column. [handlePx] is the drag bar.
 * [rowPx] is [liveMapZoomRowHeightDp] in pixels. An unknown height keeps [LIVE_PATH_SPLIT_MIN].
 */
internal fun livePathSplitMin(columnPx: Float, handlePx: Float, rowPx: Float): Float {
    if (columnPx <= handlePx || rowPx <= 0f) return LIVE_PATH_SPLIT_MIN
    val usable = columnPx - handlePx
    val glyph = (rowPx / usable).coerceIn(0f, LIVE_PATH_SPLIT_CAP)
    return glyph.coerceAtLeast(LIVE_PATH_SPLIT_MIN)
}

/** Largest map share. It rises with [minSplit] when the zoom row needs more than the usual max. */
internal fun livePathSplitMax(minSplit: Float): Float =
    LIVE_PATH_SPLIT_MAX.coerceAtLeast(minSplit)

/** List share of the weighted area. A normal split and this share sum to 1. */
internal fun livePathListWeight(split: Float): Float {
    val rest = (1f - split).coerceAtLeast(0f)
    return if (split <= LIVE_PATH_SPLIT_MAX) rest.coerceAtLeast(LIVE_PATH_SPLIT_MIN) else rest
}

internal enum class LiveMapControl { CHOICES, SOUND, MARKS, NONE }

/**
 * Show live path with a loaded camera list, and a Known cameras switch on, opens the three choices.
 * With no list loaded, or with both switches off, only the alert-sound button shows.
 * Reports → Path keeps the marks button, and only while a list is on.
 */
internal fun liveMapControl(
    camerasReady: Boolean,
    hasCycle: Boolean,
    hasAlerts: Boolean,
    hasSound: Boolean,
): LiveMapControl = when {
    camerasReady && hasCycle && hasAlerts && hasSound -> LiveMapControl.CHOICES
    !camerasReady && hasSound -> LiveMapControl.SOUND
    camerasReady && hasCycle -> LiveMapControl.MARKS
    else -> LiveMapControl.NONE
}

/** Right-side cards start below the camera control. */
internal fun cameraCardClearDp(compassShown: Boolean): Float {
    val top = if (compassShown) {
        COMPASS_PAD_DP + COMPASS_SIZE_DP + CAMERA_UNDER_GAP_DP
    } else {
        COMPASS_PAD_DP
    }
    return top + CAMERA_BUTTON_DP + 8f
}

internal class CameraControlBox(val left: Float, val top: Float, val size: Float)

/**
 * Right edge lines up with the compass. With the compass showing, the control sits
 * [CAMERA_UNDER_GAP_DP] below it. Without one, it takes that top corner.
 */
internal fun cameraUnderCompass(
    widthPx: Float,
    pxPerDp: Float,
    compassShown: Boolean,
): CameraControlBox {
    val pad = COMPASS_PAD_DP * pxPerDp
    val compass = COMPASS_SIZE_DP * pxPerDp
    val button = CAMERA_BUTTON_DP * pxPerDp
    val gap = CAMERA_UNDER_GAP_DP * pxPerDp
    val left = widthPx - pad - button
    val top = if (compassShown) pad + compass + gap else pad
    return CameraControlBox(left, top, button)
}

private class PictureShift {
    var scale = 1f
    var originX = 0f
    var originY = 0f
    var centerX = 0f
    var centerY = 0f
    val revision = mutableIntStateOf(0)

    fun idle(): Boolean = scale == 1f && originX == centerX && originY == centerY

    fun clear(cx: Float, cy: Float) {
        if (idle() && centerX == cx && centerY == cy) return
        scale = 1f
        originX = cx
        originY = cy
        centerX = cx
        centerY = cy
        revision.intValue++
    }

    fun show(scale: Float, originX: Float, originY: Float, cx: Float, cy: Float) {
        val next = if (scale > 0f && scale.isFinite()) scale else 1f
        if (this.scale == next && this.originX == originX && this.originY == originY &&
            centerX == cx && centerY == cy
        ) {
            return
        }
        this.scale = next
        this.originX = originX
        this.originY = originY
        this.centerX = cx
        this.centerY = cy
        revision.intValue++
    }
}

private class LiveGesture {
    val shift = PictureShift()
    var working: SitPathPlot.Viewport? = null
    var pending: SitPathPlot.Viewport? = null
    /** Last map section asked for during this drag. Not a picture, and not drawn. */
    var heldTiles: DoubleArray? = null
    private val fingerDown = mutableStateOf(false)
    var finger: Boolean
        get() = fingerDown.value
        set(value) { fingerDown.value = value }
    val padPx = mutableFloatStateOf(0f)
}

private fun sameView(a: SitPathPlot.Viewport?, b: SitPathPlot.Viewport?): Boolean {
    if (a === b) return true
    if (a == null || b == null) return false
    return a.centerLat == b.centerLat &&
        a.centerLon == b.centerLon &&
        a.halfEastM == b.halfEastM &&
        a.halfNorthM == b.halfNorthM &&
        (a.heldCourseDeg == b.heldCourseDeg || (a.heldCourseDeg.isNaN() && b.heldCourseDeg.isNaN()))
}

private fun syncPictureShift(
    lay: SitPathPlot.Layout,
    base: SitPathPlot.Viewport,
    working: SitPathPlot.Viewport,
    shift: PictureShift,
) {
    val cx = (lay.pictureLeft + lay.pictureRight) / 2f
    val cy = (lay.pictureTop + lay.pictureBottom) / 2f
    if (sameView(working, base)) {
        shift.clear(cx, cy)
        return
    }
    val k = if (working.halfEastM > 0f) base.halfEastM / working.halfEastM else 1f
    val origin = lay.project(working.centerLat, working.centerLon)
    if (!origin.x.isFinite() || !origin.y.isFinite() || !k.isFinite()) {
        shift.clear(cx, cy)
        return
    }
    shift.show(k, origin.x, origin.y, cx, cy)
}

private fun unturn(pan: Offset, turnDeg: Float): Offset {
    if (turnDeg == 0f || !turnDeg.isFinite()) return pan
    val rad = Math.toRadians(-turnDeg.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    return Offset(pan.x * c - pan.y * s, pan.x * s + pan.y * c)
}

private fun sourcePoint(
    focus: Offset,
    shift: PictureShift,
    turnDeg: Float,
    pivotX: Float,
    pivotY: Float,
): SitPathPlot.Pt = SitPathPlot.pictureSource(
    focus.x,
    focus.y,
    shift.originX,
    shift.originY,
    shift.centerX,
    shift.centerY,
    shift.scale,
    turnDeg,
    pivotX,
    pivotY,
)

private data class PathFrame(
    val prepared: SitPathPlot.Prepared?,
    val blue: Path?,
    val green: Path?,
    /** Viewport this picture was laid out for. Null is the fitted path. */
    val laidFor: SitPathPlot.Viewport?,
    /**
     * The picture can lag the viewport. Leave a finger shift alone until
     * [laidFor] is the view on screen. A short live sit is laid out in this frame.
     */
    val waitsForLayout: Boolean = false,
)

/**
 * Live map. The line is laid out when the view changes, including while a finger is down.
 * A short sit does that here. A long sit builds the on-screen section off the main thread
 * and keeps the picture already drawn until the new one is ready.
 */
@Composable
private fun livePathFrame(
    model: SitPathPlot.Model,
    boxSize: IntSize,
    viewport: SitPathPlot.Viewport?,
    appliedCourse: Double,
    followHalfM: Float,
    gesture: LiveGesture,
    motionPad: Float,
    longSit: Boolean,
    liveHeld: MutableState<LiveStroke?>,
): PathFrame {
    val ground = remember(model.samples, model.dots, model.frameSamples, longSit) {
        if (longSit) null else SitPathPlot.ground(model)
    }
    val drawn = remember(
        ground, boxSize, viewport, appliedCourse, followHalfM, model.minHalfSpanM,
    ) {
        val placed = ground ?: return@remember null
        if (boxSize.width < 8 || boxSize.height < 8) null
        else SitPathPlot.prepare(
            placed,
            boxSize.width.toFloat(),
            boxSize.height.toFloat(),
            viewport = viewport,
            followHalfM = followHalfM,
            courseDeg = appliedCourse,
            minHalfSpanM = model.minHalfSpanM,
            trace = false,
        )
    }
    val strokePad = max(motionPad, gesture.padPx.floatValue)
    val routeBlue = remember { Path() }
    val routeGreen = remember { Path() }
    remember(drawn, strokePad) {
        if (drawn != null) {
            routeBlue.reset()
            routeGreen.reset()
            drawn.stroke(PathDrive(routeBlue), PathDrive(routeGreen), strokePad)
        }
        strokePad
    }
    val syncHold = remember { arrayOfNulls<PathFrame>(1) }
    if (!longSit && drawn != null) {
        syncHold[0] = PathFrame(drawn, routeBlue, routeGreen, viewport)
    }
    val groundHold = remember { GroundHold() }
    val courseKey = if (appliedCourse.isNaN()) 0x7FF8000000000000L else appliedCourse.toRawBits()
    LaunchedEffect(
        longSit,
        model.samples,
        model.dots,
        model.frameSamples,
        model.minHalfSpanM,
        boxSize,
        viewport,
        courseKey,
        followHalfM,
    ) {
        if (!longSit) {
            liveHeld.value = null
            return@LaunchedEffect
        }
        val samples = model.samples
        val dots = model.dots
        val frames = model.frameSamples
        val minHalf = model.minHalfSpanM
        val width = boxSize.width
        val height = boxSize.height
        val view = viewport
        val course = appliedCourse
        val follow = followHalfM
        if (width < 8 || height < 8) return@LaunchedEffect
        val current = liveHeld.value
        if (current != null &&
            current.sameLayout(samples, dots, frames, minHalf, width, height, view, course, follow)
        ) {
            return@LaunchedEffect
        }
        val reused = if (
            groundHold.samples === samples &&
            groundHold.dots === dots &&
            groundHold.frames === frames
        ) {
            groundHold.ground
        } else {
            null
        }
        val built = try {
            withContext(Dispatchers.Default) {
                val placed = reused ?: SitPathPlot.ground(
                    SitPathPlot.Model(
                        samples = samples,
                        dots = dots,
                        lengthM = 0.0,
                        spanM = 0.0,
                        title = "",
                        frameSamples = frames,
                        minHalfSpanM = minHalf,
                    ),
                )
                val prepared = SitPathPlot.prepare(
                    placed,
                    width.toFloat(),
                    height.toFloat(),
                    viewport = view,
                    followHalfM = follow,
                    courseDeg = course,
                    minHalfSpanM = minHalf,
                    trace = false,
                ) ?: return@withContext null
                val tight = strokeIndexed(prepared, 0f)
                val cover = max(width, height).toFloat()
                val wide = strokeIndexed(prepared, cover)
                LiveStroke(
                    prepared = prepared,
                    blue = tight.first,
                    green = tight.second,
                    standbyBlue = wide.first,
                    standbyGreen = wide.second,
                    standbyPad = cover,
                    samples = samples,
                    dots = dots,
                    frames = frames,
                    minHalf = minHalf,
                    width = width,
                    height = height,
                    viewport = view,
                    course = course,
                    follow = follow,
                    ground = placed,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (!isActive || built == null) return@LaunchedEffect
        if (reused == null) {
            groundHold.samples = samples
            groundHold.dots = dots
            groundHold.frames = frames
            groundHold.ground = built.ground
        }
        liveHeld.value = built
    }
    if (!longSit) {
        return PathFrame(drawn, routeBlue, routeGreen, if (drawn != null) viewport else null)
    }
    val held = liveHeld.value
    if (held != null) {
        // The wide stroke is already outside the picture. A turn or a finger uses it
        // so the first frame of that move does not clip, and the settled line keeps its caps.
        val want = max(motionPad, gesture.padPx.floatValue)
        val standby = want > 0.5f &&
            held.standbyBlue != null &&
            held.standbyGreen != null &&
            held.standbyPad + 1f >= want
        return PathFrame(
            held.prepared,
            if (standby) held.standbyBlue else held.blue,
            if (standby) held.standbyGreen else held.green,
            held.viewport,
            waitsForLayout = true,
        )
    }
    return syncHold[0]?.copy(waitsForLayout = true)
        ?: PathFrame(null, null, null, null, waitsForLayout = true)
}

/**
 * Reports → Path. The line stays in the layout already drawn until the finger lifts.
 * A long sit draws the section on screen, in that same layout, while the finger moves.
 * Letting go lays the settled view out again, with the caps on the picture edge.
 * A finger-down rebuild of the whole line is what made a long sit hitch.
 */
@Composable
private fun reportsPathFrame(
    model: SitPathPlot.Model,
    boxSize: IntSize,
    viewport: SitPathPlot.Viewport?,
    appliedCourse: Double,
    followHalfM: Float,
    gesture: LiveGesture,
    motionPad: Float,
): PathFrame {
    val dragging = gesture.finger
    val strokePad = max(motionPad, if (dragging) gesture.padPx.floatValue else 0f)
    var picture by remember { mutableStateOf<StrokedPath?>(null) }
    var section by remember { mutableStateOf<WindowLine?>(null) }
    val groundHold = remember { GroundHold() }
    LaunchedEffect(
        model.samples,
        model.dots,
        model.frameSamples,
        model.minHalfSpanM,
        boxSize,
        viewport,
        appliedCourse,
        followHalfM,
        strokePad,
        dragging,
    ) {
        val samples = model.samples
        val dots = model.dots
        val frames = model.frameSamples
        val minHalf = model.minHalfSpanM
        val width = boxSize.width
        val height = boxSize.height
        val view = viewport
        val course = appliedCourse
        val follow = followHalfM
        val pad = strokePad
        if (width < 8 || height < 8) return@LaunchedEffect
        val current = picture
        if (dragging) {
            if (current == null || current.pad == pad) return@LaunchedEffect
            // A fitted line is already the whole drive. Padding it adds nothing.
            if (!current.prepared.lineLeavesPicture()) return@LaunchedEffect
            val paths = restroke(current.prepared, pad) ?: return@LaunchedEffect
            if (!isActive || picture?.prepared !== current.prepared) return@LaunchedEffect
            picture = current.copy(blue = paths.first, green = paths.second, pad = pad)
            return@LaunchedEffect
        }
        if (current != null &&
            current.sameLayout(samples, dots, frames, minHalf, width, height, view, course, follow)
        ) {
            if (current.pad == pad) return@LaunchedEffect
            val paths = restroke(current.prepared, pad) ?: return@LaunchedEffect
            if (!isActive || gesture.finger || picture?.prepared !== current.prepared) return@LaunchedEffect
            picture = current.copy(blue = paths.first, green = paths.second, pad = pad)
            return@LaunchedEffect
        }
        val reused = if (
            groundHold.samples === samples &&
            groundHold.dots === dots &&
            groundHold.frames === frames
        ) {
            groundHold.ground
        } else {
            null
        }
        val built = try {
            withContext(Dispatchers.Default) {
                val ground = reused ?: SitPathPlot.ground(
                    SitPathPlot.Model(
                        samples = samples,
                        dots = dots,
                        lengthM = 0.0,
                        spanM = 0.0,
                        title = "",
                        frameSamples = frames,
                        minHalfSpanM = minHalf,
                    ),
                )
                ground to SitPathPlot.prepare(
                    ground,
                    width.toFloat(),
                    height.toFloat(),
                    viewport = view,
                    followHalfM = follow,
                    courseDeg = course,
                    minHalfSpanM = minHalf,
                    trace = false,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return@LaunchedEffect
        }
        if (reused == null) {
            groundHold.samples = samples
            groundHold.dots = dots
            groundHold.frames = frames
            groundHold.ground = built.first
        }
        if (!isActive || gesture.finger) return@LaunchedEffect
        val prepared = built.second
        if (prepared == null) {
            section = null
            picture = null
            return@LaunchedEffect
        }
        val paths = restroke(prepared, pad) ?: return@LaunchedEffect
        if (!isActive || gesture.finger) return@LaunchedEffect
        section = null
        picture = StrokedPath(
            prepared = prepared,
            blue = paths.first,
            green = paths.second,
            samples = samples,
            dots = dots,
            frames = frames,
            minHalf = minHalf,
            width = width,
            height = height,
            viewport = view,
            course = course,
            follow = follow,
            pad = pad,
        )
    }
    LaunchedEffect(dragging) {
        if (!dragging) return@LaunchedEffect
        var lastScale = Float.NaN
        var lastWindow: FloatArray? = null
        while (isActive && gesture.finger) {
            val rev = gesture.shift.revision.intValue
            val prepared = picture?.prepared
            if (prepared != null) {
                val shift = gesture.shift
                val window = prepared.screenWindow(
                    shift.scale,
                    shift.originX,
                    shift.originY,
                    shift.centerX,
                    shift.centerY,
                    0f,
                )
                if (window == null) {
                    if (section != null) section = null
                    lastWindow = null
                    lastScale = Float.NaN
                } else if (sectionMoved(lastWindow, lastScale, window, shift.scale)) {
                    val paths = restroke(prepared, 0f, window)
                    val still = picture?.prepared
                    if (
                        isActive && paths != null && still === prepared &&
                        (gesture.finger || gesture.pending != null)
                    ) {
                        section = WindowLine(prepared, paths.first, paths.second)
                        lastWindow = window
                        lastScale = shift.scale
                    }
                }
            }
            snapshotFlow { gesture.shift.revision.intValue }.first { it != rev }
        }
    }
    val shown = section?.takeIf {
        it.prepared === picture?.prepared && (dragging || gesture.pending != null)
    }
    return PathFrame(
        picture?.prepared,
        shown?.blue ?: picture?.blue,
        shown?.green ?: picture?.green,
        picture?.viewport,
    )
}

/** The section has moved enough that the piece on screen should be drawn again. */
private fun sectionMoved(prev: FloatArray?, prevScale: Float, next: FloatArray, scale: Float): Boolean {
    if (prev == null || !prevScale.isFinite() || prevScale <= 0f || !scale.isFinite() || scale <= 0f) return true
    val ratio = if (prevScale > scale) prevScale / scale else scale / prevScale
    if (ratio > 1.15f) return true
    val w = (prev[2] - prev[0]).coerceAtLeast(1f)
    val h = (prev[3] - prev[1]).coerceAtLeast(1f)
    val dx = abs((next[0] + next[2]) - (prev[0] + prev[2])) * 0.5f
    val dy = abs((next[1] + next[3]) - (prev[1] + prev[3])) * 0.5f
    return dx > w * 0.14f || dy > h * 0.14f
}

private fun shiftPastMargin(lay: SitPathPlot.Layout, shift: PictureShift): Boolean {
    val w = lay.pictureRight - lay.pictureLeft
    val h = lay.pictureBottom - lay.pictureTop
    val limit = min(w, h) * 0.85f
    if (limit <= 0f) return false
    val cx = (lay.pictureLeft + lay.pictureRight) / 2f
    val cy = (lay.pictureTop + lay.pictureBottom) / 2f
    val moved = SitPathPlot.picturePoint(
        cx, cy,
        shift.originX, shift.originY, shift.centerX, shift.centerY,
        shift.scale, 0f, cx, cy,
    )
    val zoom = abs(shift.scale - 1f) * hypot(w, h) * 0.5f
    return hypot(moved.x - cx, moved.y - cy) + zoom > limit
}

private fun publishWorking(
    gesture: LiveGesture,
    next: SitPathPlot.Viewport,
    onViewportRef: MutableState<((SitPathPlot.Viewport?) -> Unit)?>,
) {
    gesture.working = next
    if (sameView(gesture.pending, next)) return
    gesture.pending = next
    onViewportRef.value?.invoke(next)
}

private fun armLiveCamera(
    zoomAccum: Float,
    panAccum: Offset,
    focus: Offset,
    gesture: LiveGesture,
    layoutRef: MutableState<SitPathPlot.Layout?>,
    viewportRef: MutableState<SitPathPlot.Viewport?>,
    onViewportRef: MutableState<((SitPathPlot.Viewport?) -> Unit)?>,
    courseRef: MutableState<Double>,
    motion: CourseMotion,
    publish: Boolean,
) {
    val lay = layoutRef.value ?: return
    gesture.finger = true
    val pictureW = lay.pictureRight - lay.pictureLeft
    val pictureH = lay.pictureBottom - lay.pictureTop
    gesture.padPx.floatValue = max(pictureW, pictureH)
    val course = courseRef.value
    var next = viewportRef.value ?: SitPathPlot.viewportOf(lay, course)
    val turn = motion.screenTurnDeg()
    val pivotX = (lay.pictureLeft + lay.pictureRight) / 2f
    val pivotY = (lay.pictureTop + lay.pictureBottom) / 2f
    if (zoomAccum > 0f && zoomAccum != 1f && focus != Offset.Unspecified) {
        val src = sourcePoint(focus, gesture.shift, turn, pivotX, pivotY)
        val (lat, lon) = lay.unproject(src.x, src.y)
        next = next.zoomAbout(zoomAccum, lat, lon)
    }
    if (panAccum != Offset.Zero) {
        val pan = unturn(panAccum, turn)
        next = next.panScreen(pan.x, pan.y, lay.metersPerPx, course)
    }
    if (publish) {
        publishWorking(gesture, next, onViewportRef)
    } else {
        gesture.pending = null
        gesture.working = next
        val base = viewportRef.value ?: SitPathPlot.viewportOf(lay, course)
        syncPictureShift(lay, base, next, gesture.shift)
    }
}

private fun dragLiveCamera(
    zoom: Float,
    pan: Offset,
    focus: Offset,
    gesture: LiveGesture,
    layoutRef: MutableState<SitPathPlot.Layout?>,
    viewportRef: MutableState<SitPathPlot.Viewport?>,
    onViewportRef: MutableState<((SitPathPlot.Viewport?) -> Unit)?>,
    courseRef: MutableState<Double>,
    motion: CourseMotion,
    publish: Boolean,
) {
    val lay = layoutRef.value ?: return
    if ((zoom == 1f || zoom <= 0f) && pan == Offset.Zero) return
    val course = courseRef.value
    val base = viewportRef.value ?: SitPathPlot.viewportOf(lay, course)
    var working = gesture.working ?: base
    val turn = motion.screenTurnDeg()
    val pivotX = (lay.pictureLeft + lay.pictureRight) / 2f
    val pivotY = (lay.pictureTop + lay.pictureBottom) / 2f
    val east = if (base.halfEastM > 0f) working.halfEastM / base.halfEastM else 1f
    val mpp = lay.metersPerPx * east
    if (zoom > 0f && zoom != 1f && focus != Offset.Unspecified) {
        val src = sourcePoint(focus, gesture.shift, turn, pivotX, pivotY)
        val (lat, lon) = lay.unproject(src.x, src.y)
        working = working.zoomAbout(zoom, lat, lon)
    }
    if (pan != Offset.Zero) {
        val laid = unturn(pan, turn)
        working = working.panScreen(laid.x, laid.y, mpp, course)
    }
    gesture.working = working
    syncPictureShift(lay, base, working, gesture.shift)
    if (publish && shiftPastMargin(lay, gesture.shift)) publishWorking(gesture, working, onViewportRef)
}

private fun offerHeldTiles(
    gesture: LiveGesture,
    layoutRef: MutableState<SitPathPlot.Layout?>,
    onHeldTilesRef: MutableState<((DoubleArray) -> Unit)?>,
) {
    val emit = onHeldTilesRef.value ?: return
    val lay = layoutRef.value ?: return
    val working = gesture.working ?: return
    val window = SitPathPlot.heldTileWindow(
        working, lay.plotLeft, lay.plotTop, lay.plotRight, lay.plotBottom,
    ) ?: return
    if (!SitPathPlot.tileWindowShifted(gesture.heldTiles, window)) return
    gesture.heldTiles = window
    emit(window)
}

private fun releaseLiveCamera(
    gesture: LiveGesture,
    layoutRef: MutableState<SitPathPlot.Layout?>,
    viewportRef: MutableState<SitPathPlot.Viewport?>,
    onViewportRef: MutableState<((SitPathPlot.Viewport?) -> Unit)?>,
    onPathFingerRef: MutableState<((Boolean) -> Unit)?>,
) {
    gesture.finger = false
    val working = gesture.working
    val lay = layoutRef.value
    val cx = if (lay == null) 0f else (lay.pictureLeft + lay.pictureRight) / 2f
    val cy = if (lay == null) 0f else (lay.pictureTop + lay.pictureBottom) / 2f
    val moved = working != null && !sameView(working, viewportRef.value)
    if (!moved) {
        gesture.pending = null
        gesture.padPx.floatValue = 0f
        if (lay != null) gesture.shift.clear(cx, cy)
    } else {
        gesture.pending = working
        onViewportRef.value?.invoke(working)
    }
    gesture.heldTiles = null
    onPathFingerRef.value?.invoke(false)
}

private data class MapCardBox(
    val key: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

internal val AircraftAmber = Color(0xFFC47A00)

/** Route blue, a step darker than the old drive line. Flock marks stay their own blue. */
private val RouteBlue = Color(0xFF3E78F0)
private const val ROUTE_PX = 10f

private val ClusterFill = Color(0xFF1A2330)
private val ClusterInk = Color(0xFFF4F7FB)
private val UnmatchedDisc = Color(0xFF8D6E63)

@Composable
private fun classGlyphPainters(): Map<SignatureClass?, Painter> {
    val out = LinkedHashMap<SignatureClass?, Painter>()
    out[null] = rememberVectorPainter(ClassGlyphs.unmatched)
    for (kind in SignatureClass.entries) {
        out[kind] = rememberVectorPainter(ClassGlyphs.of(kind))
    }
    return out
}

private fun discColor(dot: SitPathPlot.Dot, night: Boolean): Color {
    val raw = if (dot.accentArgb != 0) Color(dot.accentArgb) else UnmatchedDisc
    return raw.nightIf(night)
}

/**
 * One live picture. [blue] and [green] are the settled line, caps on the edge.
 * [standbyBlue] is the same line with room outside the picture for a turn or a drag.
 */
private class LiveStroke(
    val prepared: SitPathPlot.Prepared,
    val blue: Path,
    val green: Path,
    val standbyBlue: Path?,
    val standbyGreen: Path?,
    val standbyPad: Float,
    val samples: List<GpsSample>,
    val dots: List<SitPathPlot.Dot>,
    val frames: List<GpsSample>,
    val minHalf: Float,
    val width: Int,
    val height: Int,
    val viewport: SitPathPlot.Viewport?,
    val course: Double,
    val follow: Float,
    val ground: SitPathPlot.Ground,
) {
    fun sameLayout(
        samples: List<GpsSample>,
        dots: List<SitPathPlot.Dot>,
        frames: List<GpsSample>,
        minHalf: Float,
        width: Int,
        height: Int,
        viewport: SitPathPlot.Viewport?,
        course: Double,
        follow: Float,
    ): Boolean {
        if (this.width != width || this.height != height) return false
        if (this.minHalf != minHalf || this.follow != follow) return false
        if (!sameCourse(this.course, course)) return false
        if (!sameView(this.viewport, viewport)) return false
        if (this.samples !== samples) return false
        if (this.dots !== dots) return false
        if (this.frames !== frames) return false
        return true
    }
}

private class GroundHold {
    var samples: List<GpsSample>? = null
    var dots: List<SitPathPlot.Dot>? = null
    var frames: List<GpsSample>? = null
    var ground: SitPathPlot.Ground? = null
}

/** The on-screen piece of a long sit, in the layout the finger is sliding. */
private class WindowLine(
    val prepared: SitPathPlot.Prepared,
    val blue: Path,
    val green: Path,
)

private data class StrokedPath(
    val prepared: SitPathPlot.Prepared,
    val blue: Path,
    val green: Path,
    val samples: List<GpsSample>,
    val dots: List<SitPathPlot.Dot>,
    val frames: List<GpsSample>,
    val minHalf: Float,
    val width: Int,
    val height: Int,
    val viewport: SitPathPlot.Viewport?,
    val course: Double,
    val follow: Float,
    val pad: Float,
) {
    fun sameLayout(
        samples: List<GpsSample>,
        dots: List<SitPathPlot.Dot>,
        frames: List<GpsSample>,
        minHalf: Float,
        width: Int,
        height: Int,
        viewport: SitPathPlot.Viewport?,
        course: Double,
        follow: Float,
    ): Boolean {
        if (this.width != width || this.height != height) return false
        if (this.minHalf != minHalf || this.follow != follow) return false
        if (!sameCourse(this.course, course)) return false
        if (!sameView(this.viewport, viewport)) return false
        if (this.samples !== samples && this.samples != samples) return false
        if (this.dots !== dots && this.dots != dots) return false
        if (this.frames !== frames && this.frames != frames) return false
        return true
    }
}

private fun sameCourse(a: Double, b: Double): Boolean = a == b || (a.isNaN() && b.isNaN())

private fun strokeIndexed(prepared: SitPathPlot.Prepared, pad: Float): Pair<Path, Path> {
    val blue = Path()
    val green = Path()
    prepared.stroke(PathDrive(blue), PathDrive(green), pad, index = true)
    return blue to green
}

private suspend fun restroke(
    prepared: SitPathPlot.Prepared,
    pad: Float,
    window: FloatArray? = null,
): Pair<Path, Path>? {
    return try {
        withContext(Dispatchers.Default) {
            val blue = Path()
            val green = Path()
            prepared.stroke(PathDrive(blue), PathDrive(green), pad, window, index = true)
            blue to green
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

private class PathDrive(val path: Path) : SitPathPlot.DriveSink {
    private var open = false

    override fun segment(x1: Float, y1: Float, x2: Float, y2: Float, join: Boolean) {
        if (!join || !open) {
            path.moveTo(x1, y1)
            open = true
        }
        path.lineTo(x2, y2)
    }
}

private class TimedMark(val index: Int, val text: TextLayoutResult)

private class PathWords(
    val marks: List<TimedMark>,
    val start: TextLayoutResult,
    val end: TextLayoutResult,
)

private fun pathMarkers(
    layout: SitPathPlot.Layout?,
    live: Boolean,
    width: Float,
    measurer: TextMeasurer,
    labelStyle: TextStyle,
): List<SitPathPlot.HitMarker> {
    val lay = layout ?: return emptyList()
    if (lay.samples.size < 2 || width < 8f) return emptyList()
    val start = lay.project(lay.samples.first().lat, lay.samples.first().lon)
    val end = lay.project(lay.samples.last().lat, lay.samples.last().lon)
    val startText = measurer.measure(LanguageText.text("ui.start.label"), labelStyle)
    val endText = measurer.measure(if (live) LanguageText.text("ui.now.label") else LanguageText.text("ui.end.label"), labelStyle)
    return listOf(
        hitMarker(start, 12f, startText, width, dx = 8f, dy = -6f),
        hitMarker(end, 12f, endText, width, dx = 10f, dy = -(endText.size.height + 4f).toFloat()),
    )
}

private fun hitMarker(
    dot: SitPathPlot.Pt,
    radius: Float,
    text: androidx.compose.ui.text.TextLayoutResult,
    width: Float,
    dx: Float,
    dy: Float,
): SitPathPlot.HitMarker {
    val left = (dot.x + dx).coerceAtMost((width - text.size.width).coerceAtLeast(0f))
    val top = (dot.y + dy).coerceAtLeast(0f)
    return SitPathPlot.HitMarker(
        x = dot.x,
        y = dot.y,
        radius = radius,
        labelLeft = left,
        labelTop = top,
        labelRight = left + text.size.width,
        labelBottom = top + text.size.height,
    )
}

private val GnssDiamond = Color(0xFFB91C1C)

private fun gnssId(pin: SitPathPlot.GnssPin) = "${pin.at}:${pin.kind}:${pin.secondary}"

private fun gnssAt(
    pins: List<SitPathPlot.GnssPin>,
    lay: SitPathPlot.Layout,
    x: Float,
    y: Float,
    slop: Float = 22f,
): List<SitPathPlot.GnssPin> = pins.filter { pin ->
    val pt = lay.project(pin.lat, pin.lon)
    hypot(pt.x - x, pt.y - y) <= slop
}

private fun DrawScope.drawGnssDiamond(center: Offset, color: Color) {
    fun diamond(r: Float) = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r * 0.86f, center.y)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r * 0.86f, center.y)
        close()
    }
    drawPath(diamond(9.2f), Color.White)
    drawPath(diamond(7.2f), color)
}

private fun DrawScope.drawStartDot(x: Float, y: Float, ring: Color) {
    drawCircle(ring, radius = 8.4f, center = Offset(x, y))
    drawCircle(Color.Black, radius = 6.2f, center = Offset(x, y))
}

private fun DrawScope.drawYouDot(x: Float, y: Float, radius: Float, you: Color, ring: Color) {
    drawCircle(ring, radius = radius + 2.2f, center = Offset(x, y))
    drawCircle(you, radius = radius, center = Offset(x, y))
}

private fun DrawScope.drawClassDisc(center: Offset, radius: Float, fill: Color, painter: Painter) {
    drawCircle(Color.White, radius = radius + 1.6f, center = center)
    drawCircle(fill, radius = radius, center = center)
    val icon = radius * 1.25f
    translate(center.x - icon / 2f, center.y - icon / 2f) {
        with(painter) {
            draw(Size(icon, icon), colorFilter = ColorFilter.tint(Color.White))
        }
    }
}

private fun DrawScope.drawCountPlate(center: Offset, radius: Float) {
    drawCircle(ClusterInk, radius = radius + 2f, center = center)
    drawCircle(ClusterFill, radius = radius, center = center)
}

private fun DrawScope.drawCountNumber(center: Offset, count: Int, measurer: TextMeasurer, night: Boolean) {
    val measured = measurer.measure(
        "$count",
        TextStyle(color = ClusterInk.nightIf(night), fontSize = 12.sp, fontWeight = FontWeight.Bold),
    )
    drawText(
        measured,
        topLeft = Offset(center.x - measured.size.width / 2f, center.y - measured.size.height / 2f),
    )
}

private fun DrawScope.drawCountBadge(center: Offset, count: Int, radius: Float, measurer: TextMeasurer, night: Boolean) {
    drawCountPlate(center, radius)
    drawCountNumber(center, count, measurer, night)
}

private val PilotInk = Color(0xFF3D4A55)
private val EmergencyInk = Color(0xFFDC2626.toInt())

private val AircraftInk = Color.White
/** Second sit, light enough to read on the dark map. */
private val SecondCraftInk = Color(0xFF8EB4F0)

private fun DrawScope.drawAdvertised(
    lay: SitPathPlot.Layout,
    tracks: List<SitPathPlot.FigureTrack>,
    pilots: List<SitPathPlot.Mark>,
    dots: List<SitPathPlot.Dot>,
    pilotPainter: Painter,
) {
    val left = lay.pictureLeft
    val top = lay.pictureTop
    val right = lay.pictureRight
    val bottom = lay.pictureBottom
    fun near(x: Float, y: Float) = lay.nearPicture(x, y)
    tracks.forEach { track ->
        val samples = track.samples
        if (samples.isEmpty()) return@forEach
        val pts = samples.map { lay.project(it.lat, it.lon) }
        val ink = when {
            track.color != 0L -> Color(track.color.toInt())
            track.secondary -> SecondCraftInk
            else -> AircraftInk
        }
        val history = track.color != 0L
        if (pts.size >= 2) {
            val clipped = SitPathPlot.clipPolyline(pts, left, top, right, bottom)
            drawChevrons(clipped, ink)
            val start = pts.first()
            if (near(start.x, start.y)) {
                drawCircle(Color.White, radius = 4.6f, center = Offset(start.x, start.y))
                drawCircle(
                    ink,
                    radius = 4.6f,
                    center = Offset(start.x, start.y),
                    style = Stroke(width = 1.8f),
                )
            }
        }
        val end = pts.last()
        val covered = dots.any { SitPathPlot.sitsOnCraft(it, listOf(track)) }
        if (!covered && near(end.x, end.y)) {
            val angle = if (pts.size >= 2) travelAngle(pts) else null
            if (angle != null) {
                drawTravelArrow(Offset(end.x, end.y), angle, ink)
            } else if (history) {
                drawCircle(Color.White, radius = 5.2f, center = Offset(end.x, end.y))
                drawCircle(ink, radius = 3.4f, center = Offset(end.x, end.y))
            } else {
                drawCircle(Color.White, radius = 4.6f, center = Offset(end.x, end.y))
                drawCircle(
                    ink,
                    radius = 4.6f,
                    center = Offset(end.x, end.y),
                    style = Stroke(width = 1.8f),
                )
            }
        }
        if (track.emergency.isNotEmpty()) {
            drawEmergency(pts, track.emergency, left, top, right, bottom, ::near)
        }
    }
    pilots.forEach { pilot ->
        val pt = lay.project(pilot.lat, pilot.lon)
        if (!near(pt.x, pt.y)) return@forEach
        drawPilotMark(Offset(pt.x, pt.y), pilotPainter)
    }
}

private fun DrawScope.drawEmergency(
    pts: List<SitPathPlot.Pt>,
    indexes: List<Int>,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    near: (Float, Float) -> Boolean,
) {
    var run = ArrayList<SitPathPlot.Pt>()
    var previous = -2
    fun finish() {
        if (run.isEmpty()) return
        if (run.size >= 2) {
            val clipped = SitPathPlot.clipPolyline(run, left, top, right, bottom)
            strokeOnMap(clipped, EmergencyInk, 3.2f)
            drawChevrons(clipped, EmergencyInk)
        }
        val start = run.first()
        if (near(start.x, start.y)) drawEmergencyDiamond(Offset(start.x, start.y))
        run = ArrayList()
    }
    for (index in indexes) {
        if (index !in pts.indices) continue
        if (index != previous + 1) finish()
        run += pts[index]
        previous = index
    }
    finish()
}

private fun DrawScope.drawEmergencyDiamond(at: Offset) {
    fun diamond(size: Float) = Path().apply {
        moveTo(at.x, at.y - size)
        lineTo(at.x + size, at.y)
        lineTo(at.x, at.y + size)
        lineTo(at.x - size, at.y)
        close()
    }
    drawPath(diamond(6.6f), Color.White)
    drawPath(diamond(4.4f), EmergencyInk)
}

private fun DrawScope.drawChevrons(runs: List<List<SitPathPlot.Pt>>, ink: Color) {
    for (run in runs) {
        val length = runLength(run)
        if (length < 28f) continue
        var cursor = 16f
        while (cursor < length - 14f) {
            val step = pointAlong(run, cursor) ?: break
            drawChevron(step.first, step.second, 5.2f, ink)
            cursor += 18f
        }
    }
}

private fun DrawScope.drawChevron(at: Offset, angle: Float, size: Float, ink: Color) {
    fun stroke(width: Float, color: Color) {
        val ux = cos(angle)
        val uy = sin(angle)
        val px = -uy
        val py = ux
        val tip = Offset(at.x + ux * size, at.y + uy * size)
        val left = Offset(at.x - ux * size * 0.35f + px * size * 0.55f, at.y - uy * size * 0.35f + py * size * 0.55f)
        val right = Offset(at.x - ux * size * 0.35f - px * size * 0.55f, at.y - uy * size * 0.35f - py * size * 0.55f)
        drawLine(color, left, tip, width, cap = StrokeCap.Round)
        drawLine(color, right, tip, width, cap = StrokeCap.Round)
    }
    stroke(3.4f, Color.White)
    stroke(1.8f, ink)
}

private fun DrawScope.drawTravelArrow(at: Offset, angle: Float, ink: Color) {
    fun triangle(size: Float): Path {
        val ux = cos(angle)
        val uy = sin(angle)
        val px = -uy
        val py = ux
        return Path().apply {
            moveTo(at.x + ux * size, at.y + uy * size)
            lineTo(at.x - ux * size * 0.75f + px * size * 0.62f, at.y - uy * size * 0.75f + py * size * 0.62f)
            lineTo(at.x - ux * size * 0.75f - px * size * 0.62f, at.y - uy * size * 0.75f - py * size * 0.62f)
            close()
        }
    }
    drawPath(triangle(9.2f), Color.White)
    drawPath(triangle(6.4f), ink)
}

private fun travelAngle(pts: List<SitPathPlot.Pt>): Float? {
    for (i in pts.lastIndex downTo 1) {
        val dx = pts[i].x - pts[i - 1].x
        val dy = pts[i].y - pts[i - 1].y
        if (hypot(dx, dy) >= 1f) return atan2(dy, dx)
    }
    return null
}

private fun runLength(run: List<SitPathPlot.Pt>): Float {
    var sum = 0f
    for (i in 1 until run.size) {
        sum += hypot(run[i].x - run[i - 1].x, run[i].y - run[i - 1].y)
    }
    return sum
}

private fun pointAlong(run: List<SitPathPlot.Pt>, at: Float): Pair<Offset, Float>? {
    var left = at
    for (i in 1 until run.size) {
        val dx = run[i].x - run[i - 1].x
        val dy = run[i].y - run[i - 1].y
        val len = hypot(dx, dy)
        if (len < 1f) continue
        if (left <= len) {
            val t = left / len
            return Offset(run[i - 1].x + dx * t, run[i - 1].y + dy * t) to atan2(dy, dx)
        }
        left -= len
    }
    return null
}

private fun DrawScope.strokeOnMap(
    runs: List<List<SitPathPlot.Pt>>,
    color: Color,
    width: Float,
    effect: PathEffect? = null,
) {
    val style = Stroke(
        width = width,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
        pathEffect = effect,
    )
    for (run in runs) {
        if (run.size < 2) continue
        val path = Path().apply {
            moveTo(run[0].x, run[0].y)
            for (i in 1 until run.size) lineTo(run[i].x, run[i].y)
        }
        drawPath(path, color, style = style)
    }
}

private fun DrawScope.drawPilotMark(center: Offset, painter: Painter) {
    val radius = 11f
    drawCircle(Color.White, radius = radius + 1.6f, center = center)
    drawCircle(Color(0xFFF4F7FB), radius = radius, center = center)
    drawCircle(PilotInk, radius = radius, center = center, style = Stroke(width = 1.5f))
    val icon = radius * 1.35f
    translate(center.x - icon / 2f, center.y - icon / 2f) {
        with(painter) {
            draw(Size(icon, icon), colorFilter = ColorFilter.tint(PilotInk))
        }
    }
}

private fun scaleLabel(m: Double): String =
    if (m >= 1000) "${(m / 1000).toInt()} km" else "${m.toInt()} m"

private val TIME_FMT = SimpleDateFormat("HH:mm", Locale.getDefault())
