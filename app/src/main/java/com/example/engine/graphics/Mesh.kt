package com.example.engine.graphics

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer

class Mesh(
    val vertexBuffer: FloatBuffer,
    val indexBuffer: ShortBuffer?,
    val vertexCount: Int,
    val indexCount: Int,
    val hasNormals: Boolean = true,
    val hasColors: Boolean = true
) {
    // Stride calculation: pos(3) + normal(3 if true) + color(4 if true)
    val floatStride = 3 + (if (hasNormals) 3 else 0) + (if (hasColors) 4 else 0)
    val byteStride = floatStride * 4

    fun draw(shader: Shader) {
        val aPosition = shader.getAttribLocation("a_Position")
        val aNormal = if (hasNormals) shader.getAttribLocation("a_Normal") else -1
        val aColor = if (hasColors) shader.getAttribLocation("a_Color") else -1

        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, byteStride, vertexBuffer)

        var offset = 3
        if (hasNormals && aNormal >= 0) {
            vertexBuffer.position(offset)
            GLES20.glEnableVertexAttribArray(aNormal)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, byteStride, vertexBuffer)
            offset += 3
        }

        if (hasColors && aColor >= 0) {
            vertexBuffer.position(offset)
            GLES20.glEnableVertexAttribArray(aColor)
            GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, byteStride, vertexBuffer)
        }

        if (indexBuffer != null && indexCount > 0) {
            indexBuffer.position(0)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
        } else {
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        }

        GLES20.glDisableVertexAttribArray(aPosition)
        if (hasNormals && aNormal >= 0) GLES20.glDisableVertexAttribArray(aNormal)
        if (hasColors && aColor >= 0) GLES20.glDisableVertexAttribArray(aColor)
    }

    companion object {
        fun createDirectFloatBuffer(floats: FloatArray): FloatBuffer {
            return ByteBuffer.allocateDirect(floats.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .apply {
                    put(floats)
                    position(0)
                }
        }

        fun createDirectShortBuffer(shorts: ShortArray): ShortBuffer {
            return ByteBuffer.allocateDirect(shorts.size * 2)
                .order(ByteOrder.nativeOrder())
                .asShortBuffer()
                .apply {
                    put(shorts)
                    position(0)
                }
        }
    }
}
