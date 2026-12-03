package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.game.GameScreen
import com.example.game.GameViewModel
import com.example.game.SnakeApp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: GameViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel = GameViewModel(this)

        setContent {
            MyApplicationTheme {
                SnakeApp(viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // If on game screen and not paused, resume background music
        val state = viewModel.uiState.value
        if (state.screen == GameScreen.GAME && !state.isPaused && state.countdown == 0) {
            viewModel.soundSynth.startBgm()
        }
    }

    override fun onStop() {
        super.onStop()
        // Prevent background music playing when app is minimized or out of focus
        viewModel.soundSynth.stopBgm()
    }
}
