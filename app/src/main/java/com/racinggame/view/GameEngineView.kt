package com.racinggame.view

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import com.racinggame.engine.GameEngine
import com.racinggame.ui.UIManager
import com.racinggame.ui.UIManagerImpl

/**
 * عرض مخصص يربط محرك اللعبة مع واجهة Android
 */
class GameEngineView(context: Context, attrs: AttributeSet) : GameEngine(context, attrs) {

    private var uiManager: UIManager? = null
    private var menuCallback: ((UIManager.MenuAction) -> Unit)? = null
    private var pauseCallback: ((UIManager.PauseAction) -> Unit)? = null
    private var raceCompleteCallback: (() -> Unit)? = null

    fun setup(context: Context, menuCallback: (UIManager.MenuAction) -> Unit) {
        this.menuCallback = menuCallback
        uiManager = UIManagerImpl(context)
    }

    fun setupGame(context: Context, pauseCallback: (UIManager.PauseAction) -> Unit, raceCompleteCallback: () -> Unit) {
        this.pauseCallback = pauseCallback
        this.raceCompleteCallback = raceCompleteCallback
        uiManager = UIManagerImpl(context)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val handled = super.onTouchEvent(event)

        // Handle UI touches
        uiManager?.let { ui ->
            when (gameState.currentState) {
                com.racinggame.engine.GameEngine.State.MENU -> {
                    ui.handleMenuTouch(event, width, height) { action ->
                        menuCallback?.invoke(action)
                    }
                }
                com.racinggame.engine.GameEngine.State.PAUSED -> {
                    ui.handlePauseTouch(event, width, height) { action ->
                        pauseCallback?.invoke(action)
                    }
                }
                com.racinggame.engine.GameEngine.State.RACE_COMPLETE -> {
                    ui.handleRaceCompleteTouch(event, width, height) {
                        raceCompleteCallback?.invoke()
                    }
                }
            }
        }

        return handled
    }

    fun pause() {
        // Pause game loop
    }

    fun resume() {
        // Resume game loop
    }

    fun release() {
        // Release resources
    }
}