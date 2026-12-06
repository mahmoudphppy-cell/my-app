package com.racinggame

import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.racinggame.databinding.ActivityMainBinding

/**
 * النشاط الرئيسي - قائمة البداية
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Fullscreen mode
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup game engine view
        binding.gameEngineView.setup(this) { action ->
            when (action) {
                com.racinggame.ui.UIManager.MenuAction.START -> {
                    // Navigate to game activity
                    val intent = android.content.Intent(this, GameActivity::class.java)
                    startActivity(intent)
                }
                com.racinggame.ui.UIManager.MenuAction.SETTINGS -> {
                    // Open settings
                }
                com.racinggame.ui.UIManager.MenuAction.LEADERBOARD -> {
                    // Show leaderboard
                }
                com.racinggame.ui.UIManager.MenuAction.EXIT -> {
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