package expo.modules.appusage

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView

class BlockingOverlay(private val context: Context) {
  
  private var overlayView: View? = null
  private val windowManager: WindowManager = 
    context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  
  fun show(message: String) {
    if (overlayView != null) {
      hide()
    }

    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.MATCH_PARENT,
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
      },
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
      WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
      WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
      WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
      PixelFormat.TRANSLUCENT
    )

    params.gravity = Gravity.CENTER

    // Crear el layout
    val frameLayout = FrameLayout(context).apply {
      setBackgroundColor(Color.parseColor("#E61A1A1A")) // 90% opacidad
      
      // Bloquear el botón Back
      isFocusableInTouchMode = true
      setOnKeyListener { _, keyCode, event ->
        if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
          true // Consumir el evento
        } else {
          false
        }
      }
    }

    // Crear el TextView central
    val textView = TextView(context).apply {
      text = message
      textSize = 24f
      setTextColor(Color.WHITE)
      gravity = Gravity.CENTER
      setPadding(48, 48, 48, 48)
    }

    val layoutParams = FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.WRAP_CONTENT,
      FrameLayout.LayoutParams.WRAP_CONTENT
    ).apply {
      gravity = Gravity.CENTER
    }

    frameLayout.addView(textView, layoutParams)
    
    overlayView = frameLayout
    windowManager.addView(overlayView, params)
  }

  fun hide() {
    overlayView?.let {
      try {
        windowManager.removeView(it)
      } catch (e: Exception) {
        // Ya fue removido
      }
      overlayView = null
    }
  }

  fun isShowing(): Boolean = overlayView != null
}