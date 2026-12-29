package com.x200t.cam

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.FrameLayout

class MainActivity : Activity(), TextureView.SurfaceTextureListener {
    private lateinit var view: TextureView
    private var camera: CameraDevice? = null
    private var opening = false
    private var active = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        view = TextureView(this)
        view.surfaceTextureListener = this
        val width = resources.displayMetrics.widthPixels
        val root = FrameLayout(this)
        root.addView(view, FrameLayout.LayoutParams(width, width * 16 / 9, Gravity.CENTER))
        setContentView(root)
        if (!allowed()) requestPermissions(arrayOf(Manifest.permission.CAMERA), 1)
    }

    private fun allowed() =
        checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    override fun onResume() { super.onResume(); active = true; openCamera() }

    override fun onPause() {
        active = false
        camera?.close()
        camera = null
        super.onPause()
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        openCamera()
    }

    private fun openCamera() {
        if (!active || !allowed() || !view.isAvailable || camera != null || opening) return
        opening = true
        val manager = getSystemService(CameraManager::class.java)
        manager.openCamera("0", object : CameraDevice.StateCallback() {
            override fun onOpened(c: CameraDevice) {
                opening = false
                if (!active) { c.close(); return }
                camera = c
                startPreview(c)
            }
            override fun onDisconnected(c: CameraDevice) { opening = false; c.close(); camera = null }
            override fun onError(c: CameraDevice, e: Int) { opening = false; c.close(); camera = null }
        }, handler)
    }

    private fun startPreview(c: CameraDevice) {
        val texture = view.surfaceTexture ?: return
        texture.setDefaultBufferSize(1920, 1080)
        val surface = Surface(texture)
        val request = c.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
        request.addTarget(surface)
        c.createCaptureSession(listOf(surface), object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(s: CameraCaptureSession) {
                if (camera == c) s.setRepeatingRequest(request.build(), null, handler)
            }
            override fun onConfigureFailed(s: CameraCaptureSession) {}
        }, handler)
    }

    override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) { openCamera() }
    override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) {}
    override fun onSurfaceTextureDestroyed(s: SurfaceTexture) = true
    override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
}
