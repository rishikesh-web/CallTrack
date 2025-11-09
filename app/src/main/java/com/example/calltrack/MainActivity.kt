package com.example.calltrack

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.calltrack.ui.theme.CallTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAudioPermission(this)
        enableEdgeToEdge()
        setContent {
            CallTrackTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    HomeScreen(modifier = Modifier.padding(innerPadding))
//                    NavigationBar(
//                        modifier = Modifier.padding(innerPadding)
//                    )
                }
            }
        }
    }

    val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.i(TAG, "permission granted")
        }
    }

    fun requestAudioPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermission.launch(android.Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            requestPermission.launch(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    companion object {
        const val TAG = "MainActivity"
    }
}

//enum class Destination(
//    val route: String,
//    val label: String,
//    val icon: ImageVector,
//    val contentDescription: String
//) {
//    HOME("home", "Home", Icons.Default.Home, "Home"),
//    RECORDS("records", "Records", Icons.Default.Phone, "Records")
//
//}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val intent = Intent(context, CallTrackService::class.java)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column {
            Button(onClick = {
                context.startForegroundService(intent)
            }, contentPadding = PaddingValues(horizontal = 15.dp), modifier = Modifier
                .height(50.dp)
                .width(300.dp)) {
                Row (
                    modifier = Modifier.padding(horizontal = 15.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "start tracking")
                    Text("Start Tracking")

                }

            }
            Checkbox()
        }
    }
}

//@Composable
//fun RecordsScreen(modifier: Modifier = Modifier) {
//    Box(
//        modifier = Modifier.fillMaxSize(),
//        contentAlignment = Alignment.Center
//    ) {
//        Text("Call Records")
//    }
//}
//
//@Composable
//fun AppNavHost(
//    navController: NavHostController,
//    startDestination: Destination,
//    modifier: Modifier = Modifier
//) {
//    NavHost(
//        navController,
//        startDestination = startDestination.route
//    ) {
//        Destination.entries.forEach { destination ->
//            composable(destination.route) {
//                when (destination) {
//                    Destination.HOME -> HomeScreen()
//                    Destination.RECORDS -> RecordsScreen()
//                }
//            }
//        }
//    }
//}

@Composable
fun Checkbox() {
    var postCall by remember { mutableStateOf(true) }
    var convIntel by remember { mutableStateOf(true) }

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Post Call Intelligence"
            )
            Checkbox(
                checked = postCall,
                onCheckedChange = { postCall = it }
            )

        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Conversational Intelligence"
            )
            Checkbox(
                checked = convIntel,
                onCheckedChange = { convIntel = it }
            )

        }
    }



}

//@Composable
//fun NavigationBar(modifier: Modifier = Modifier) {
//    val navController = rememberNavController()
//    val startDestination = Destination.HOME
//    var selectedDestination by rememberSaveable { mutableIntStateOf(startDestination.ordinal) }
//
//    Scaffold(
//        modifier = modifier,
//        bottomBar = {
//            NavigationBar(windowInsets = NavigationBarDefaults.windowInsets) {
//                Destination.entries.forEachIndexed { index, destination ->
//                    NavigationBarItem(
//                        selected = selectedDestination == index,
//                        onClick = {
//                            navController.navigate(route = destination.route)
//                            selectedDestination = index
//                        },
//                        icon = {
//                            Icon(
//                                destination.icon,
//                                contentDescription = destination.contentDescription
//                            )
//                        },
//                        label = { Text(destination.label) }
//                    )
//                }
//            }
//        }
//    ) { contentPadding ->
//        AppNavHost(navController, startDestination, modifier = Modifier.padding(contentPadding))
//    }
//}