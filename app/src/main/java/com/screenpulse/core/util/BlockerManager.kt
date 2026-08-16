package com.screenpulse.core.util

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import com.screenpulse.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BlockerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val layoutInflater = context.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
    private var blockerView: View? = null
    
    private var ignoredPackage: String? = null

    fun showBlocker(
        title: String,
        message: String,
        packageName: String,
        onContinue: () -> Unit
    ) {
        if (blockerView != null || ignoredPackage == packageName) return

        blockerView = layoutInflater.inflate(R.layout.layout_blocker, null).apply {
            findViewById<TextView>(R.id.tvBlockTitle).text = title
            findViewById<TextView>(R.id.tvBlockMessage).text = message
            
            findViewById<Button>(R.id.btnBack).setOnClickListener {
                hideBlocker()
                val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(homeIntent)
            }
            
            findViewById<Button>(R.id.btnContinue).setOnClickListener {
                ignoredPackage = packageName
                hideBlocker()
                onContinue()
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        try {
            windowManager.addView(blockerView, params)
        } catch (e: Exception) {
            blockerView = null
        }
    }

    fun hideBlocker() {
        blockerView?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {
                // Ignore
            }
            blockerView = null
        }
    }
    
    fun resetIgnoredPackage(packageName: String) {
        if (ignoredPackage != packageName) {
            ignoredPackage = null
        }
    }
}
