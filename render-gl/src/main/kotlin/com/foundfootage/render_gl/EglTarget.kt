package com.foundfootage.render_gl

import android.opengl.EGL14.*
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.view.Surface
import com.foundfootage.render_core.Size

/** One target per render thread. Window surfaces always remain owned by the caller. */
internal class EglTarget(target: Size, window: Surface?, encoder: Boolean) : AutoCloseable {
    private val display = eglGetDisplay(EGL_DEFAULT_DISPLAY)
    private var context = EGL_NO_CONTEXT
    private var surface = EGL_NO_SURFACE
    private val thread = Thread.currentThread()

    init {
        check(display != EGL_NO_DISPLAY && eglInitialize(display, null, 0, null, 0)) {
            "OpenGL display is unavailable."
        }
        try {
            val attributes = mutableListOf(
                EGL_RENDERABLE_TYPE, 0x40, // EGL_OPENGL_ES3_BIT
                EGL_SURFACE_TYPE, if (window == null) EGL_PBUFFER_BIT else EGL_WINDOW_BIT,
                EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8,
            )
            if (encoder) attributes.addAll(listOf(0x3142, 1)) // EGL_RECORDABLE_ANDROID
            attributes.add(EGL_NONE)
            val configs = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            check(eglChooseConfig(display, attributes.toIntArray(), 0, configs, 0, 1, count, 0) &&
                count[0] > 0) { "No suitable OpenGL ES 3 configuration." }
            context = eglCreateContext(display, configs[0], EGL_NO_CONTEXT,
                intArrayOf(EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE), 0)
            check(context != EGL_NO_CONTEXT) { "OpenGL ES 3 is unavailable." }
            surface = if (window == null) {
                eglCreatePbufferSurface(display, configs[0],
                    intArrayOf(EGL_WIDTH, target.width, EGL_HEIGHT, target.height, EGL_NONE), 0)
            } else {
                eglCreateWindowSurface(display, configs[0], window, intArrayOf(EGL_NONE), 0)
            }
            check(surface != EGL_NO_SURFACE && eglMakeCurrent(display, surface, surface, context)) {
                "The graphics surface is unavailable."
            }
        } catch (failure: Throwable) {
            close()
            throw failure
        }
    }

    fun checkThread() = check(thread == Thread.currentThread()) { "The renderer changed threads." }

    fun present(outputUs: Long?) {
        if (outputUs != null) check(EGLExt.eglPresentationTimeANDROID(display, surface, outputUs * 1000)) {
            "Could not timestamp the video frame."
        }
        check(eglSwapBuffers(display, surface)) { "Could not present the frame." }
    }

    override fun close() {
        checkThread()
        eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT)
        if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface)
        if (context != EGL_NO_CONTEXT) eglDestroyContext(display, context)
        eglReleaseThread()
        eglTerminate(display)
    }
}
