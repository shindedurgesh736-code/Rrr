package com.example.engine.math

import android.opengl.Matrix

class Mat4 {
    val data = FloatArray(16)

    init {
        identity()
    }

    fun identity(): Mat4 {
        Matrix.setIdentityM(data, 0)
        return this
    }

    fun set(other: Mat4): Mat4 {
        System.arraycopy(other.data, 0, data, 0, 16)
        return this
    }

    fun translate(x: Float, y: Float, z: Float): Mat4 {
        Matrix.translateM(data, 0, x, y, z)
        return this
    }

    fun rotate(angleDeg: Float, x: Float, y: Float, z: Float): Mat4 {
        Matrix.rotateM(data, 0, angleDeg, x, y, z)
        return this
    }

    fun scale(x: Float, y: Float, z: Float): Mat4 {
        Matrix.scaleM(data, 0, x, y, z)
        return this
    }

    fun multiply(other: Mat4): Mat4 {
        val temp = FloatArray(16)
        Matrix.multiplyMM(temp, 0, data, 0, other.data, 0)
        System.arraycopy(temp, 0, data, 0, 16)
        return this
    }

    companion object {
        fun perspective(fovyDeg: Float, aspect: Float, near: Float, far: Float): Mat4 {
            val mat = Mat4()
            Matrix.perspectiveM(mat.data, 0, fovyDeg, aspect, near, far)
            return mat
        }

        fun lookAt(eye: Vec3, center: Vec3, up: Vec3): Mat4 {
            val mat = Mat4()
            Matrix.setLookAtM(
                mat.data, 0,
                eye.x, eye.y, eye.z,
                center.x, center.y, center.z,
                up.x, up.y, up.z
            )
            return mat
        }

        fun ortho(left: Float, right: Float, bottom: Float, top: Float, near: Float, far: Float): Mat4 {
            val mat = Mat4()
            Matrix.orthoM(mat.data, 0, left, right, bottom, top, near, far)
            return mat
        }

        fun multiply(a: Mat4, b: Mat4): Mat4 {
            val result = Mat4()
            Matrix.multiplyMM(result.data, 0, a.data, 0, b.data, 0)
            return result
        }
    }
}
