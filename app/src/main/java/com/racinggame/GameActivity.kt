package com.racinggame

import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.racinggame.databinding.ActivityGameBinding

/**
 * نشاط اللعبة - شاشة السباق الرئيسية
 */
class GameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Fullscreen mode
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)

        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup game engine view
        binding.gameEngineView.setup(this) { action ->
            when (action) {
                com.racinggame.ui.UIManager.PauseAction.RESUME -> {
                    // Resume game
                }
                com.racinggame.ui.UIManager.PauseAction.RESTART -> {
                    // Restart race
                }
                com.racinggame.ui.UIManager.PauseAction.QUIT -> {
                    finish()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        binding.gameEngineView.resume()
    }

    override fun onPause() {
        super.onPause()
        binding.gameEngineView.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.gameEngineView.release()
    }
}