package com.example.googlelogin

import GoogleAuthClient
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.googlelogin.pages.*
import com.example.googlelogin.ui.theme.GoogleLoginTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val googleAuthClient = GoogleAuthClient(this)




        setContent {
            GoogleLoginTheme {
                val navController = rememberNavController()
                var isSignedIn by remember {
                    mutableStateOf(googleAuthClient.isSignedIn())
                }
                var isLoading by remember { mutableStateOf(true) }
                var menuExpanded by remember { mutableStateOf(false) }
                var materialsList by remember { mutableStateOf(listOf<MaterialData>()) }
                var errorMessage by remember { mutableStateOf<String?>(null) }
                val coroutineScope = rememberCoroutineScope()
                var searchMaterialsList by remember { mutableStateOf(listOf<SearchStudyMaterial>()) }

                LaunchedEffect(Unit) {
                    coroutineScope.launch {
                        try {
                            materialsList = fetchUploadedMaterials()
                        } catch (e: Exception) {
                                Log.e("FetchMaterials", "Error fetching materials: ${e.localizedMessage}")
                        }
                        isLoading = false
                    }
                }

                LaunchedEffect(Unit) {
                    coroutineScope.launch {
                        try {
                            searchMaterialsList = searchMaterials()
                            errorMessage = null
                        } catch (e: Exception) {
                            errorMessage = "Error fetching materials: ${e.localizedMessage}"
                            Log.e("FetchMaterials", errorMessage ?: "Unknown error")
                        }
                        isLoading = false
                    }
                }

                LaunchedEffect(isSignedIn) {
                    // Navigate based on sign-in state
                    if (isSignedIn) {
                        navController.navigate("homeScreen") {
                            popUpTo("signIn") { inclusive = true }
                        }
                    } else {
                        navController.navigate("signIn") {
                            popUpTo("homeScreen") { inclusive = true }
                        }
                    }
                }

                val currentBackStackEntry by navController.currentBackStackEntryAsState()
                val screenTitle = when (currentBackStackEntry?.destination?.route) {
                    "homeScreen" -> "Home"
                    "uploadScreen" -> "Upload Materials"
                    "viewMaterialsScreen" -> "View Materials"
                    "searchScreen" -> "Search Materials"
                    "createAccount" -> "Create Account"
                    "signIn" -> "Sign In"
                    else -> "Study Material Sharing"
                }



                Scaffold(
                    topBar = {
                        // Show TopAppBar only if signed in
                        if (isSignedIn) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = screenTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                },
                                navigationIcon = {
                                    if (navController.previousBackStackEntry != null && screenTitle != "Home") {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    IconButton(onClick = { menuExpanded = true }) {
                                        Icon(
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = "Menu",
                                            tint = Color.White
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Sign Out") },
                                            onClick = {
                                                coroutineScope.launch {
                                                    isSignedIn = false
                                                    googleAuthClient.signOut()
                                                    navController.navigate("signIn") {
                                                        popUpTo("homeScreen") { inclusive = true }
                                                    }
                                                }
                                                menuExpanded = false
                                            }
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    },
                    bottomBar = {
                        if (isSignedIn) {
                            BottomNavigationBar(navController = navController)
                        }
                    }

                ) { paddingValues ->
                    NavHost(
                        navController = navController,
                        startDestination = "signIn",
                        modifier = Modifier.padding(paddingValues)
                    ) {
                        composable("signIn") {
                            SignInScreen(googleAuthClient, navController) {
                                isSignedIn = it
                            }
                        }
                        composable("phoneVerification") {
                            PhoneVerificationScreen(
                                googleAuthClient = googleAuthClient,
                                navController = navController,
                                onVerificationSuccess = {
                                    isSignedIn = true
                                    navController.navigate("homeScreen") {
                                        popUpTo("signIn") { inclusive = true }
                                    }
                                }
                           )
                        }
                        composable("uploadScreen") {
                            UploadMaterialScreen()
                        }


                        composable("viewMaterialsScreen") {
                            ViewUploadedMaterialsScreen(
                                subjects = materialsList.map { it.subject }.distinct(),
                                isLoading = isLoading,
                                navController = navController
                            )
                        }

                        composable("subjectDetail/{subject}") { backStackEntry ->
                            val subject = backStackEntry.arguments?.getString("subject") ?: ""
                            val materialsForSubject = materialsList.filter { it.subject == subject }
                            SubjectDetailScreen(subject = subject, materials = materialsForSubject)
                        }

                        composable("searchScreen") {
                            SearchMaterialScreen(
                                searchMaterialsList = searchMaterialsList,
                                isLoading = isLoading,
                                errorMessage = errorMessage
                            )
                        }
                        composable("createAccount") {
                            CreateAccountScreen(googleAuthClient, navController) { success ->
                                if (success) {
                                    navController.navigate("signIn") {
                                        popUpTo("createAccount") { inclusive = true }
                                    }
                                }
                            }
                        }



                        composable("homeScreen") {
                            HomeScreen(
                                onUploadClick = {
                                    navController.navigate("uploadScreen")
                                },
                                onViewMaterialsClick = {
                                    navController.navigate("viewMaterialsScreen")
                                },
                                onSearchClick = {
                                    navController.navigate("searchScreen")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun PreviewHomeScreen() {
    GoogleLoginTheme {
        HomeScreen(
            onUploadClick = {},
            onViewMaterialsClick = {},
            onSearchClick = {}
        )
    }
}

@Composable
fun BottomNavigationBar(navController: NavController) {
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.Upload,
        BottomNavItem.Search
    )

    NavigationBar(
        modifier = Modifier.height(60.dp)
    ) {
        val currentBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = currentBackStackEntry?.destination

        // Center-align the items in the NavigationBar

            items.forEach { item ->
                NavigationBarItem(
                    icon = {
                        Icon(
                            item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = { Text(item.label, fontSize = 12.sp) },
                    selected = currentDestination?.route == item.route,
                    onClick = {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

    }
}


sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    data object Home : BottomNavItem("homeScreen", Icons.Default.Home, "Home")
    data object Upload : BottomNavItem("uploadScreen", Icons.Default.AddCircle, "Upload")
    data object Search : BottomNavItem("searchScreen", Icons.Default.Search, "Search")
}
