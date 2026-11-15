package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.components.CompanyFormBottomSheet
import com.example.ui.components.FloatingDarkPillNavBar
import com.example.ui.components.NavTab
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DataCrmScreen
import com.example.ui.screens.LocalBackupScreen
import com.example.ui.theme.CRMNiagaTheme
import com.example.ui.viewmodel.CrmViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: CrmViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsState()

            CRMNiagaTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CrmAppContent(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun CrmAppContent(viewModel: CrmViewModel) {
    var currentTab by rememberSaveable { mutableStateOf(NavTab.DASHBOARD) }
    val isFormOpen by viewModel.isFormOpen.collectAsState()
    val editingCompany by viewModel.editingCompany.collectAsState()
    val notificationMessage by viewModel.userNotification.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Show notifications via Snackbar
    LaunchedEffect(notificationMessage) {
        notificationMessage?.let { msg ->
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = msg,
                    duration = SnackbarDuration.Short
                )
                viewModel.clearNotification()
            }
        }
    }

    // BackHandler: Return to Dashboard if on another tab
    BackHandler(enabled = currentTab != NavTab.DASHBOARD) {
        currentTab = NavTab.DASHBOARD
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Main Screen Content based on selected Tab
        Crossfade(
            targetState = currentTab,
            label = "tab_crossfade"
        ) { tab ->
            when (tab) {
                NavTab.DASHBOARD -> DashboardScreen(
                    viewModel = viewModel,
                    onNavigateTab = { currentTab = it }
                )
                NavTab.DATA -> DataCrmScreen(
                    viewModel = viewModel
                )
                NavTab.CADANGAN -> LocalBackupScreen(
                    viewModel = viewModel
                )
                NavTab.TAMBAH -> {
                    // Fallback to Dashboard while form opens
                    DashboardScreen(
                        viewModel = viewModel,
                        onNavigateTab = { currentTab = it }
                    )
                }
            }
        }

        // Floating Dark Pill Navigation Bar at the bottom matching mockup
        FloatingDarkPillNavBar(
            selectedTab = currentTab,
            onTabSelected = { tab ->
                if (tab == NavTab.TAMBAH) {
                    viewModel.openAddForm()
                } else {
                    currentTab = tab
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Snackbar Host for status and feedback messages
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Color(0xFF1E222D),
                contentColor = Color.White,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
            )
        }

        // BottomSheet Modal for Adding and Editing Company matching Screen 3
        if (isFormOpen) {
            CompanyFormBottomSheet(
                company = editingCompany,
                onDismiss = { viewModel.closeForm() },
                onSave = { id, name, type, pic, email, phone, addr, ind, status, web, notes, deal ->
                    viewModel.saveCompany(
                        id = id,
                        name = name,
                        customerType = type,
                        picName = pic,
                        email = email,
                        phone = phone,
                        address = addr,
                        industry = ind,
                        status = status,
                        website = web,
                        notes = notes,
                        dealValue = deal
                    )
                }
            )
        }
    }
}
