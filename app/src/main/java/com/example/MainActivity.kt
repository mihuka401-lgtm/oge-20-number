package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.SolverViewModel
import com.example.ui.screens.BankScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.SolverScreen
import com.example.ui.theme.OgeSystemsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OgeSystemsTheme {
                OgeSystemsApp()
            }
        }
    }
}

@Composable
fun OgeSystemsApp(viewModel: SolverViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    if (state.selectedTab != AppTab.SOLVER) {
        BackHandler {
            viewModel.selectTab(AppTab.SOLVER)
        }
    }

    val solverLabel = stringResource(R.string.nav_solver)
    val bankLabel = stringResource(R.string.nav_bank)
    val guideLabel = stringResource(R.string.nav_guide)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWide) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = state.selectedTab == AppTab.SOLVER,
                            onClick = { viewModel.selectTab(AppTab.SOLVER) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.SOLVER) Icons.Filled.Calculate else Icons.Outlined.Calculate,
                                    contentDescription = solverLabel
                                )
                            },
                            label = { Text(solverLabel) },
                            modifier = Modifier.testTag("nav_solver")
                        )
                        NavigationBarItem(
                            selected = state.selectedTab == AppTab.BANK,
                            onClick = { viewModel.selectTab(AppTab.BANK) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.BANK) Icons.Filled.CollectionsBookmark else Icons.Outlined.CollectionsBookmark,
                                    contentDescription = bankLabel
                                )
                            },
                            label = { Text(bankLabel) },
                            modifier = Modifier.testTag("nav_bank")
                        )
                        NavigationBarItem(
                            selected = state.selectedTab == AppTab.GUIDE,
                            onClick = { viewModel.selectTab(AppTab.GUIDE) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.GUIDE) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = guideLabel
                                )
                            },
                            label = { Text(guideLabel) },
                            modifier = Modifier.testTag("nav_guide")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = state.selectedTab == AppTab.SOLVER,
                            onClick = { viewModel.selectTab(AppTab.SOLVER) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.SOLVER) Icons.Filled.Calculate else Icons.Outlined.Calculate,
                                    contentDescription = solverLabel
                                )
                            },
                            label = { Text(solverLabel) }
                        )
                        NavigationRailItem(
                            selected = state.selectedTab == AppTab.BANK,
                            onClick = { viewModel.selectTab(AppTab.BANK) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.BANK) Icons.Filled.CollectionsBookmark else Icons.Outlined.CollectionsBookmark,
                                    contentDescription = bankLabel
                                )
                            },
                            label = { Text(bankLabel) }
                        )
                        NavigationRailItem(
                            selected = state.selectedTab == AppTab.GUIDE,
                            onClick = { viewModel.selectTab(AppTab.GUIDE) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.GUIDE) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = guideLabel
                                )
                            },
                            label = { Text(guideLabel) }
                        )
                    }
                }

                when (state.selectedTab) {
                    AppTab.SOLVER -> SolverScreen(
                        state = state,
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        modifier = Modifier.weight(1f)
                    )
                    AppTab.BANK -> BankScreen(
                        onPickPreset = { viewModel.loadPresetAndSolve(it) },
                        modifier = Modifier.weight(1f)
                    )
                    AppTab.GUIDE -> GuideScreen(
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
