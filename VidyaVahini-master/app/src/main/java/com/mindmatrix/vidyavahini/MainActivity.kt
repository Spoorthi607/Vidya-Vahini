package com.mindmatrix.vidyavahini

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val Background = Color(0xFFF8F9FA)
private val Primary = Color(0xFF0058BC)
private val PrimaryContainer = Color(0xFFD8E2FF)
private val Secondary = Color(0xFF006E28)
private val SecondaryContainer = Color(0xFF72FE88)
private val Error = Color(0xFFBA1A1A)
private val TextMain = Color(0xFF191C1D)
private val TextMuted = Color(0xFF414755)
private val Outline = Color(0xFFC1C6D7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                VidyaVahiniApp(repository = remember { TransitRepository(applicationContext) })
            }
        }
    }
}

data class Stop(val name: String, val landmark: String, val latLng: LatLng)

data class RouteInfo(
    val id: String,
    val name: String,
    val college: String,
    val stops: List<Stop>
)

data class RouteState(
    var routeId: String = DemoRoutes.first().id,
    var routeName: String = DemoRoutes.first().name,
    var lastStop: String = DemoRoutes.first().stops.first().name,
    var nextStop: String = DemoRoutes.first().stops[1].name,
    var busStopIndex: Int = 0,
    var status: String = "Waiting for first student ping",
    var lastPingAt: Long = 0L
)

data class PingPayload(
    var routeId: String = "",
    var stopName: String = "",
    var createdAt: Long = 0L,
    var createdBy: String = ""
)

private val DemoRoutes = listOf(
    RouteInfo(
        id = "route_402",
        name = "Shanti Nagar to Main High School",
        college = "Main High School",
        stops = listOf(
            Stop("Shanti Nagar", "Village Bus Stand", LatLng(12.9716, 77.5946)),
            Stop("Old Bridge", "Canal Bridge", LatLng(12.9766, 77.6020)),
            Stop("Market Square", "Weekly Market", LatLng(12.9823, 77.6102)),
            Stop("Central Park", "Park Gate", LatLng(12.9890, 77.6188)),
            Stop("Main High School", "College Gate", LatLng(12.9954, 77.6263))
        )
    ),
    RouteInfo(
        id = "route_118",
        name = "Lakshmi Puram to VTU Campus",
        college = "VTU Campus",
        stops = listOf(
            Stop("Lakshmi Puram", "Temple Stop", LatLng(15.8497, 74.4977)),
            Stop("Milk Dairy", "Dairy Cross", LatLng(15.8529, 74.5062)),
            Stop("Railway Gate", "Level Crossing", LatLng(15.8582, 74.5151)),
            Stop("Library Circle", "Town Library", LatLng(15.8648, 74.5238)),
            Stop("VTU Campus", "Main Gate", LatLng(15.8700, 74.5320))
        )
    )
)

class TransitRepository(private val context: Context) {
    private val _routeState = MutableStateFlow(RouteState())
    val routeState: StateFlow<RouteState> = _routeState

    private var listener: ValueEventListener? = null
    private var activeRouteId: String = DemoRoutes.first().id

    fun observe(routeId: String) {
        val previousRouteId = activeRouteId
        activeRouteId = routeId
        DemoRoutes.firstOrNull { it.id == routeId }?.let { _routeState.value = defaultStateFor(it) }
        listener?.let {
            databaseOrNull()?.getReference("routes/$previousRouteId/state")?.removeEventListener(it)
        }

        val database = databaseOrNull() ?: return
        listener = database.getReference("routes/$routeId/state")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val remote = snapshot.getValue(RouteState::class.java)
                    if (remote != null) _routeState.value = remote
                }

                override fun onCancelled(error: DatabaseError) = Unit
            })
    }

    private fun defaultStateFor(route: RouteInfo): RouteState {
        return RouteState(
            routeId = route.id,
            routeName = route.name,
            lastStop = route.stops.first().name,
            nextStop = route.stops.getOrElse(1) { route.stops.first() }.name,
            busStopIndex = 0,
            status = "Waiting for first student ping",
            lastPingAt = 0L
        )
    }

    suspend fun signInIfNeeded() {
        if (FirebaseApp.getApps(context).isEmpty()) return
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) auth.signInAnonymously().await()
    }

    suspend fun ping(route: RouteInfo) {
        val now = System.currentTimeMillis()
        val nextIndex = ((_routeState.value.busStopIndex + 1).coerceAtMost(route.stops.lastIndex))
        val lastStop = route.stops[nextIndex - 1].name
        val nextStop = route.stops[nextIndex].name
        val newState = RouteState(
            routeId = route.id,
            routeName = route.name,
            lastStop = lastStop,
            nextStop = nextStop,
            busStopIndex = nextIndex,
            status = "Bus crossed $lastStop",
            lastPingAt = now
        )
        _routeState.value = newState

        val database = databaseOrNull() ?: return
        signInIfNeeded()
        val userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        val routeRef = database.getReference("routes/${route.id}")
        routeRef.child("state").setValue(newState).await()
        routeRef.child("pings").push()
            .setValue(PingPayload(route.id, lastStop, now, userId))
            .await()
    }

    suspend fun markSafe(route: RouteInfo) {
        val database = databaseOrNull() ?: return
        signInIfNeeded()
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        database.getReference("safeReach/${route.id}/$userId")
            .setValue(mapOf("arrived" to true, "createdAt" to System.currentTimeMillis()))
            .await()
    }

    private fun databaseOrNull(): FirebaseDatabase? {
        return if (FirebaseApp.getApps(context).isNotEmpty()) {
            FirebaseDatabase.getInstance()
        } else {
            null
        }
    }
}

private enum class AppTab(val label: String, val icon: ImageVector) {
    Track("Track", Icons.Default.DirectionsBus),
    Map("Map", Icons.Default.Map),
    Safety("Safety", Icons.Default.Security)
}

@Composable
fun VidyaVahiniApp(repository: TransitRepository) {
    var signedIn by remember { mutableStateOf(false) }
    var selectedRoute by remember { mutableStateOf(DemoRoutes.first()) }
    var tab by remember { mutableStateOf(AppTab.Track) }
    val routeState by repository.routeState.collectAsStateWithLifecycle()

    LaunchedEffect(selectedRoute.id) {
        repository.observe(selectedRoute.id)
    }

    Surface(color = Background, modifier = Modifier.fillMaxSize()) {
        if (!signedIn) {
            LoginScreen(onContinue = { signedIn = true })
        } else {
            Scaffold(
                containerColor = Background,
                topBar = { VidyaTopBar() },
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        AppTab.entries.forEach { item ->
                            NavigationBarItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp)
                ) {
                    RouteSelector(
                        selectedRoute = selectedRoute,
                        onRouteSelected = {
                            selectedRoute = it
                            tab = AppTab.Track
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    when (tab) {
                        AppTab.Track -> TrackScreen(selectedRoute, routeState, repository)
                        AppTab.Map -> MapScreen(selectedRoute, routeState)
                        AppTab.Safety -> SafetyScreen(selectedRoute, repository)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VidyaTopBar() {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Background),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = Primary)
                Text("Vidya-Vahini", color = Primary, fontWeight = FontWeight.Bold)
            }
        },
        actions = {
            Box(
                modifier = Modifier
                    .padding(end = 16.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = "Profile", tint = Primary)
            }
        }
    )
}

@Composable
private fun LoginScreen(onContinue: () -> Unit) {
    var phone by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(22.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = Primary, modifier = Modifier.size(58.dp))
        Spacer(Modifier.height(12.dp))
        Text("Vidya-Vahini", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Primary)
        Text(
            "Your safe student commute buddy",
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 28.dp)
        )
        SoftCard {
            Text("Welcome Back", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Text("Sign in to track your route and help classmates.", color = TextMuted)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                leadingIcon = { Text("+91", color = Primary, fontWeight = FontWeight.Bold) },
                label = { Text("Phone Number") },
                placeholder = { Text("Enter mobile number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Send OTP / Continue", fontWeight = FontWeight.Bold)
            }
        }
        TextButton(onClick = onContinue, modifier = Modifier.padding(top = 16.dp)) {
            Text("Continue as demo student", color = Primary)
        }
    }
}

@Composable
private fun RouteSelector(selectedRoute: RouteInfo, onRouteSelected: (RouteInfo) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Choose Route", fontWeight = FontWeight.Bold, color = TextMain)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DemoRoutes) { route ->
                val selected = route.id == selectedRoute.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) PrimaryContainer else Color.White)
                        .border(1.dp, if (selected) Primary else Outline, RoundedCornerShape(16.dp))
                        .clickable { onRouteSelected(route) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Route, contentDescription = null, tint = Primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(route.name, fontWeight = FontWeight.SemiBold, color = TextMain)
                        Text(route.college, color = TextMuted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackScreen(route: RouteInfo, state: RouteState, repository: TransitRepository) {
    val scope = rememberCoroutineScope()
    val eta = ((route.stops.lastIndex - state.busStopIndex).coerceAtLeast(1)) * 6

    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SoftCard(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Secondary)
                    Text("Estimated Arrival", color = TextMuted, fontWeight = FontWeight.SemiBold)
                }
                Text("Bus expected in $eta mins", color = Primary, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                StatusPill("On Time", SecondaryContainer, Secondary)
            }
        }
        item {
            SoftCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(route.id.replace("_", " ").uppercase(), color = TextMuted, fontSize = 12.sp)
                        Text(route.name, color = TextMain, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.Route, contentDescription = null, tint = Primary)
                }
                Spacer(Modifier.height(18.dp))
                RouteLine(route, state.busStopIndex)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Last: ${state.lastStop}", color = TextMuted, fontSize = 13.sp)
                    Text("Next: ${state.nextStop}", color = Primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        item {
            BigActionCard(
                title = "PING: Bus is Here",
                subtitle = "One tap updates everyone on this route",
                icon = Icons.Default.LocationOn,
                color = Primary,
                onClick = { scope.launch { repository.ping(route) } }
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallActionCard("Report Breakdown", Icons.Default.ReportProblem, Error, Modifier.weight(1f))
                SmallActionCard("Share Live Status", Icons.Default.Share, Primary, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RouteLine(route: RouteInfo, busStopIndex: Int) {
    val progress = busStopIndex.toFloat() / route.stops.lastIndex.toFloat()
    Box(modifier = Modifier.fillMaxWidth().height(82.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val y = size.height / 2
            drawLine(Outline, Offset(18f, y), Offset(size.width - 18f, y), strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(Primary, Offset(18f, y), Offset(18f + (size.width - 36f) * progress, y), strokeWidth = 10f, cap = StrokeCap.Round)
        }
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            route.stops.forEachIndexed { index, _ ->
                Box(
                    modifier = Modifier
                        .size(if (index == busStopIndex) 32.dp else 18.dp)
                        .clip(CircleShape)
                        .background(if (index <= busStopIndex) Primary else Color.White)
                        .border(2.dp, if (index <= busStopIndex) Primary else Outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (index == busStopIndex) Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun MapScreen(route: RouteInfo, state: RouteState) {
    val busIndex = state.busStopIndex.coerceIn(0, route.stops.lastIndex)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(route.stops[busIndex].latLng, 13.5f)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        SoftCard {
            Text("Live Map", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Text("Shows route stops and the latest crowdsourced bus ping.", color = TextMuted)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, Outline, RoundedCornerShape(22.dp))
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState
            ) {
                Polyline(points = route.stops.map { it.latLng }, color = Primary, width = 10f)
                route.stops.forEachIndexed { index, stop ->
                    Marker(
                        state = MarkerState(stop.latLng),
                        title = stop.name,
                        snippet = stop.landmark
                    )
                    if (index == busIndex) {
                        Marker(
                            state = MarkerState(stop.latLng),
                            title = "Bus last seen",
                            snippet = state.status
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SafetyScreen(route: RouteInfo, repository: TransitRepository) {
    val scope = rememberCoroutineScope()
    var marked by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
        SoftCard(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Security, contentDescription = null, tint = Secondary, modifier = Modifier.size(48.dp))
            Text("Safe-Reach", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Text(
                "Tap when you reach ${route.college}. Parents or friends can be notified from Firebase data.",
                color = TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    marked = true
                    scope.launch { repository.markSafe(route) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Secondary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (marked) "Safe Reach Sent" else "I Reached Safely", fontWeight = FontWeight.Bold)
            }
        }
        SmallActionCard("Report Breakdown", Icons.Default.ReportProblem, Error, Modifier.fillMaxWidth())
        SmallActionCard("Call Route Helper", Icons.Default.Person, Primary, Modifier.fillMaxWidth())
    }
}

@Composable
private fun SoftCard(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

@Composable
private fun StatusPill(text: String, background: Color, foreground: Color) {
    Row(
        modifier = Modifier
            .wrapContentHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = foreground, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = foreground, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun BigActionCard(title: String, subtitle: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
        }
        Text(title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(subtitle, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
    }
}

@Composable
private fun SmallActionCard(label: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, if (color == Error) Color(0xFFFFDAD6) else Outline, RoundedCornerShape(18.dp))
            .clickable { }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(Modifier.height(8.dp))
        Text(label, color = color, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontSize = 14.sp)
    }
}
