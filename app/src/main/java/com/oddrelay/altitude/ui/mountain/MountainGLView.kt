package com.oddrelay.altitude.ui.mountain

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun MountainGLView(
    renderState: MountainRenderState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val renderer = remember(context) {
        MountainGLRenderer(context.applicationContext)
    }

    val glView = remember(context, renderer) {
        InteractiveMountainGLSurfaceView(context, renderer)
    }

    DisposableEffect(lifecycleOwner, glView, renderer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            renderer.release()
        }
    }

    AndroidView(
        factory = { glView },
        update = {
            renderer.state = renderState
        },
        modifier = modifier
    )
}

@SuppressLint("ViewConstructor")
private class InteractiveMountainGLSurfaceView(
    context: Context,
    private val mountainRenderer: MountainGLRenderer
) : GLSurfaceView(context) {

    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var lastX = 0f
    private var lastY = 0f

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                mountainRenderer.onUserPinch(detector.scaleFactor)
                return true
            }
        }
    )

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        preserveEGLContextOnPause = true
        setRenderer(mountainRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        scaleDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                mountainRenderer.setInteracting(true)
                activePointerId = event.getPointerId(0)
                lastX = event.x
                lastY = event.y
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                // Multi-touch pinch started; stop single-finger orbit drag
                activePointerId = MotionEvent.INVALID_POINTER_ID
            }

            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && event.pointerCount == 1) {
                    val idx = event.findPointerIndex(activePointerId)
                    if (idx >= 0) {
                        val x = event.getX(idx)
                        val y = event.getY(idx)
                        mountainRenderer.onUserDrag(x - lastX, y - lastY)
                        lastX = x
                        lastY = y
                    } else {
                        activePointerId = event.getPointerId(0)
                        lastX = event.getX(0)
                        lastY = event.getY(0)
                    }
                }
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val upIndex = event.actionIndex
                val upId = event.getPointerId(upIndex)
                if (event.pointerCount == 2) {
                    val remainingIdx = if (upIndex == 0) 1 else 0
                    activePointerId = event.getPointerId(remainingIdx)
                    lastX = event.getX(remainingIdx)
                    lastY = event.getY(remainingIdx)
                } else if (upId == activePointerId) {
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activePointerId = MotionEvent.INVALID_POINTER_ID
                mountainRenderer.setInteracting(false)
            }
        }
        return true
    }
}

