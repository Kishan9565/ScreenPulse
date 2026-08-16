package com.screenpulse.core.designsystem.components

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.screenpulse.R
import com.screenpulse.data.preferences.UserPreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class OverlayView(
    private val context: Context,
    private val preferencesManager: UserPreferencesManager
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val layoutInflater = context.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
    private var view: View? = null
    private var params: WindowManager.LayoutParams? = null

    private val scope = CoroutineScope(Dispatchers.Main)

    fun show(appName: String, duration: String, initialX: Float, initialY: Float) {
        if (view == null) {
            view = layoutInflater.inflate(R.layout.layout_overlay, null)
            
            params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = if (initialX >= 0) initialX.toInt() else 100
                y = if (initialY >= 0) initialY.toInt() else 100
            }

            view?.setOnTouchListener(object : View.OnTouchListener {
                private var initialXPos = 0
                private var initialYPos = 0
                private var initialTouchX = 0f
                private var initialTouchY = 0f

                override fun onTouch(v: View, event: MotionEvent): Boolean {
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            initialXPos = params?.x ?: 0
                            initialYPos = params?.y ?: 0
                            initialTouchX = event.rawX
                            initialTouchY = event.rawY
                            return true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            params?.x = initialXPos + (event.rawX - initialTouchX).toInt()
                            params?.y = initialYPos + (event.rawY - initialTouchY).toInt()
                            windowManager.updateViewLayout(view, params)
                            return true
                        }
                        MotionEvent.ACTION_UP -> {
                            scope.launch {
                                preferencesManager.saveOverlayPosition(params?.x?.toFloat() ?: 0f, params?.y?.toFloat() ?: 0f)
                            }
                            return true
                        }
                    }
                    return false
                }
            })

            windowManager.addView(view, params)
        }

        updateData(appName, duration)
    }

    fun updateData(appName: String, duration: String) {
        view?.findViewById<TextView>(R.id.tvAppName)?.text = appName
        view?.findViewById<TextView>(R.id.tvDuration)?.text = duration
    }

    fun hide() {
        if (view != null) {
            windowManager.removeView(view)
            view = null
            params = null
        }
    }
}
