package com.munchkin.tracker

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.munchkin.tracker.presentation.navigation.MunchkinNavGraph
import com.munchkin.tracker.ui.theme.MunchkinTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MunchkinApp : Application()

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MunchkinTheme {
                MunchkinNavGraph()
            }
        }
    }
}
