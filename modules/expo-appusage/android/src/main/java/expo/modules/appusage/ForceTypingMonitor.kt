package expo.modules.appusage

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.accessibilityservice.AccessibilityService
import java.util.LinkedList

class ForceTypingMonitor(
  private val context: Context,
  private val threshold: Float,
  private val onStressDetected: (Float) -> Unit
) {
  
  private val pressureHistory = LinkedList<Float>()
  private val maxHistorySize = 5
  private var enabled = false
  
  fun enable() {
    enabled = true
    // Registrar listener global si es posible
    // En la práctica, esto requiere AccessibilityService
  }
  
  fun disable() {
    enabled = false
    pressureHistory.clear()
  }
  
  fun isEnabled(): Boolean = enabled
  
  fun processTouchEvent(event: MotionEvent) {
    if (!enabled) return
    
    when (event.action) {
      MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
        val pressure = event.pressure
        
        // Agregar a la historia
        pressureHistory.add(pressure)
        if (pressureHistory.size > maxHistorySize) {
          pressureHistory.removeFirst()
        }
        
        // Calcular promedio
        if (pressureHistory.size == maxHistorySize) {
          val avgPressure = pressureHistory.average().toFloat()
          
          if (avgPressure > threshold) {
            onStressDetected(avgPressure)
          }
        }
      }
    }
  }
}