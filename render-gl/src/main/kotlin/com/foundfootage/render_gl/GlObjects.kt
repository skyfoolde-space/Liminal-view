package com.foundfootage.render_gl

import android.content.res.AssetManager
import android.opengl.GLES30.*
import com.foundfootage.render_core.Size
import java.nio.Buffer

internal fun glCheck(stage: String) {
    val error = glGetError()
    check(error == GL_NO_ERROR) { "Graphics failure in $stage (code $error)." }
}

internal fun makeTexture(target: Int = GL_TEXTURE_2D, mipmaps: Boolean = false): Int {
    val handles = IntArray(1)
    glGenTextures(1, handles, 0)
    glBindTexture(target, handles[0])
    glTexParameteri(target, GL_TEXTURE_MIN_FILTER, if (mipmaps) GL_LINEAR_MIPMAP_LINEAR else GL_LINEAR)
    glTexParameteri(target, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
    glTexParameteri(target, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
    glTexParameteri(target, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
    return handles[0]
}

internal class Target(size: Size, mipmaps: Boolean = false) : AutoCloseable {
    val texture = makeTexture(mipmaps = mipmaps)
    private val buffer = IntArray(1)

    init {
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, size.width, size.height, 0, GL_RGBA, GL_UNSIGNED_BYTE, null as Buffer?)
        glGenFramebuffers(1, buffer, 0)
        bind()
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0)
        check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) {
            "Could not allocate the render target."
        }
    }

    fun bind() = glBindFramebuffer(GL_FRAMEBUFFER, buffer[0])

    fun generateMipmaps() {
        glBindTexture(GL_TEXTURE_2D, texture)
        glGenerateMipmap(GL_TEXTURE_2D)
    }

    override fun close() {
        glDeleteFramebuffers(1, buffer, 0)
        glDeleteTextures(1, intArrayOf(texture), 0)
    }
}

internal class Program(assets: AssetManager, fragment: String) {
    private val handle = glCreateProgram()
    private val locations = mutableMapOf<String, Int>()

    init {
        fun load(type: Int, name: String) {
            val code = assets.open("shaders/$name").bufferedReader().use { it.readText() }
            val shader = glCreateShader(type)
            glShaderSource(shader, code)
            glCompileShader(shader)
            val status = IntArray(1)
            glGetShaderiv(shader, GL_COMPILE_STATUS, status, 0)
            check(status[0] == GL_TRUE) { "Error in $name: " + glGetShaderInfoLog(shader) }
            glAttachShader(handle, shader)
            glDeleteShader(shader)
        }
        load(GL_VERTEX_SHADER, "screen.vert")
        load(GL_FRAGMENT_SHADER, "$fragment.frag")
        glLinkProgram(handle)
        val status = IntArray(1)
        glGetProgramiv(handle, GL_LINK_STATUS, status, 0)
        check(status[0] == GL_TRUE) { "Could not link $fragment: " + glGetProgramInfoLog(handle) }
    }

    private fun index(name: String) = locations.getOrPut(name) {
        glGetUniformLocation(handle, name).also { check(it >= 0) { "Missing shader input $name" } }
    }

    fun use() = glUseProgram(handle)
    fun set(name: String, value: Float) = glUniform1f(index(name), value)
    fun pair(name: String, a: Float, b: Float) = glUniform2f(index(name), a, b)
    fun quad(name: String, a: Float, b: Float, c: Float, d: Float) = glUniform4f(index(name), a, b, c, d)
    fun transform(matrix: FloatArray) = glUniformMatrix3fv(index("uMap"), 1, false, matrix, 0)
    fun texture(name: String, id: Int, unit: Int = 0, target: Int = GL_TEXTURE_2D) {
        glActiveTexture(GL_TEXTURE0 + unit)
        glBindTexture(target, id)
        glUniform1i(index(name), unit)
    }
    fun draw() = glDrawArrays(GL_TRIANGLES, 0, 3)
}
