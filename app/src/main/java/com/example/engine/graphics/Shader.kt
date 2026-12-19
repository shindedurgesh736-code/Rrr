package com.example.engine.graphics

import android.opengl.GLES20
import android.util.Log

class Shader(vertexCode: String, fragmentCode: String) {
    var programId: Int = 0
        private set

    init {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexCode)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentCode)

        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vertexShader)
        GLES20.glAttachShader(programId, fragmentShader)
        GLES20.glLinkProgram(programId)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val error = GLES20.glGetProgramInfoLog(programId)
            GLES20.glDeleteProgram(programId)
            Log.e("Shader", "Error linking shader program: $error")
        }
    }

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)

        val compileStatus = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            val error = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            Log.e("Shader", "Error compiling shader type $type: $error")
            return 0
        }
        return shader
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    fun getUniformLocation(name: String): Int {
        return GLES20.glGetUniformLocation(programId, name)
    }

    fun getAttribLocation(name: String): Int {
        return GLES20.glGetAttribLocation(programId, name)
    }

    companion object {
        val LIT_VERTEX_SHADER = """
            uniform mat4 u_MVPMatrix;
            uniform mat4 u_ModelMatrix;
            uniform vec3 u_CameraPos;

            attribute vec3 a_Position;
            attribute vec3 a_Normal;
            attribute vec4 a_Color;

            varying vec3 v_Normal;
            varying vec3 v_WorldPos;
            varying vec4 v_Color;
            varying float v_Distance;

            void main() {
                vec4 worldPos = u_ModelMatrix * vec4(a_Position, 1.0);
                v_WorldPos = worldPos.xyz;
                // Transform normal with rotation (assuming uniform scale)
                v_Normal = normalize((u_ModelMatrix * vec4(a_Normal, 0.0)).xyz);
                v_Color = a_Color;
                v_Distance = length(u_CameraPos - worldPos.xyz);
                gl_Position = u_MVPMatrix * vec4(a_Position, 1.0);
            }
        """.trimIndent()

        val LIT_FRAGMENT_SHADER = """
            precision mediump float;

            uniform vec3 u_LightDir;
            uniform vec3 u_LightColor;
            uniform vec3 u_AmbientColor;
            uniform vec4 u_Tint;
            uniform vec3 u_FogColor;
            uniform float u_FogStart;
            uniform float u_FogEnd;
            uniform float u_Alpha;

            varying vec3 v_Normal;
            varying vec3 v_WorldPos;
            varying vec4 v_Color;
            varying float v_Distance;

            void main() {
                vec3 norm = normalize(v_Normal);
                vec3 lightDir = normalize(u_LightDir);
                
                // Half-Lambert / Diffuse shading
                float diff = max(dot(norm, lightDir), 0.0) * 0.7 + 0.3;
                vec3 diffuse = diff * u_LightColor;
                vec3 finalLighting = diffuse + u_AmbientColor;

                vec4 baseColor = v_Color * u_Tint;
                vec3 litColor = baseColor.rgb * finalLighting;

                // Atmospheric Distance Fog
                float fogFactor = clamp((v_Distance - u_FogStart) / (u_FogEnd - u_FogStart), 0.0, 1.0);
                vec3 outColor = mix(litColor, u_FogColor, fogFactor);

                gl_FragColor = vec4(outColor, baseColor.a * u_Alpha);
            }
        """.trimIndent()

        val UNLIT_VERTEX_SHADER = """
            uniform mat4 u_MVPMatrix;
            attribute vec3 a_Position;
            attribute vec4 a_Color;
            varying vec4 v_Color;

            void main() {
                v_Color = a_Color;
                gl_Position = u_MVPMatrix * vec4(a_Position, 1.0);
            }
        """.trimIndent()

        val UNLIT_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 u_Tint;
            varying vec4 v_Color;

            void main() {
                gl_FragColor = v_Color * u_Tint;
            }
        """.trimIndent()
    }
}
