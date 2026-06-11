package com.example.soillab.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.soillab.R
import com.example.soillab.ui.theme.SoilLabTheme

class FloatingBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var container: FrameLayout
    
    private lateinit var dismissParams: WindowManager.LayoutParams
    private lateinit var dismissContainer: FrameLayout
    
    private val CHANNEL_ID = "floating_bubble_service"

    private val isDragging = mutableStateOf(false)
    private val isOverDismiss = mutableStateOf(false)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SoilMaster Floating Tool")
            .setContentText("Drag to move, drop in trash to close")
            .setSmallIcon(R.drawable.a3)
            .build()
        startForeground(1, notification)
        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Floating Bubble Service Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        
        container = FrameLayout(this)
        dismissContainer = FrameLayout(this)
        
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) 
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY 
            else 
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 100
        }

        dismissParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            300,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) 
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY 
            else 
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }

        val displayMetrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        val screenHeight = displayMetrics.heightPixels
        val screenWidth = displayMetrics.widthPixels

        val composeView = ComposeView(this).apply {
            setContent {
                SoilLabTheme {
                    FloatingBubbleContent(
                        onMove = { dx, dy ->
                            params.x += dx.toInt()
                            params.y += dy.toInt()
                            
                            // Clamp to screen bounds
                            params.x = params.x.coerceIn(0, screenWidth - 150)
                            params.y = params.y.coerceIn(0, screenHeight - 150)
                            
                            windowManager.updateViewLayout(container, params)
                            
                            // Check if over dismiss zone (bottom center)
                            val centerX = params.x + 75
                            val centerY = params.y + 75
                            isOverDismiss.value = centerY > (screenHeight - 400) && 
                                               centerX > (screenWidth / 2 - 200) && 
                                               centerX < (screenWidth / 2 + 200)
                        },
                        onDoubleClick = {
                            val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            if (intent != null) {
                                startActivity(intent)
                            }
                            stopSelf()
                        },
                        onDragStart = { isDragging.value = true },
                        onDragEnd = {
                            isDragging.value = false
                            if (isOverDismiss.value) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    stopForeground(STOP_FOREGROUND_REMOVE)
                                } else {
                                    @Suppress("DEPRECATION")
                                    stopForeground(true)
                                }
                                stopSelf()
                            }
                            isOverDismiss.value = false
                        }
                    )
                }
            }
        }

        val dismissView = ComposeView(this).apply {
            setContent {
                SoilLabTheme {
                    DismissZoneContent(isVisible = isDragging.value, isHighlighted = isOverDismiss.value)
                }
            }
        }

        // Setup owners for bubble
        setupViewTreeOwners(container, composeView)
        // Setup owners for dismiss zone
        setupViewTreeOwners(dismissContainer, dismissView)

        container.addView(composeView)
        dismissContainer.addView(dismissView)
        
        windowManager.addView(dismissContainer, dismissParams)
        windowManager.addView(container, params)
    }

    private fun setupViewTreeOwners(root: FrameLayout, view: ComposeView) {
        val lifecycleOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
        val savedStateRegistryOwner = object : androidx.savedstate.SavedStateRegistryOwner {
            override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
            private val controller = androidx.savedstate.SavedStateRegistryController.create(this)
            override val savedStateRegistry get() = controller.savedStateRegistry
            init { controller.performRestore(null) }
        }
        val viewModelStoreOwner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        root.setViewTreeLifecycleOwner(lifecycleOwner)
        root.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
        root.setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
        (lifecycleOwner.lifecycle as LifecycleRegistry).handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::container.isInitialized) windowManager.removeView(container)
        if (::dismissContainer.isInitialized) windowManager.removeView(dismissContainer)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

@Composable
fun DismissZoneContent(isVisible: Boolean, isHighlighted: Boolean) {
    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val size by animateDpAsState(targetValue = if (isHighlighted) 80.dp else 60.dp, label = "size")
            val color by animateColorAsState(targetValue = if (isHighlighted) Color.Red else Color.Gray.copy(alpha = 0.5f), label = "color")
            
            Surface(
                shape = CircleShape,
                color = color,
                modifier = Modifier.size(size),
                shadowElevation = 8.dp
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Dismiss",
                    tint = Color.White,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingBubbleContent(
    onMove: (Float, Float) -> Unit, 
    onDoubleClick: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(4.dp)
            .size(60.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onMove(dragAmount.x, dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = onDoubleClick) {
            Icon(Icons.Default.Science, contentDescription = "Open App", tint = Color.White)
        }
    }
}
