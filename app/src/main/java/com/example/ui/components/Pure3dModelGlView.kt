package com.example.ui.components

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.engine.Pure3dIsolationMode
import com.example.engine.Pure3dMeshData
import com.example.engine.Pure3dMeshTopology
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs

/**
 * Hardware-accelerated OpenGL ES 2.0 viewer for scanned pure 3D models.
 *
 * Renders the reconstructed [Pure3dMeshData] floating cleanly in empty studio space with:
 * - Zero slab pedestal, zero architectural walls, zero floor grids, zero bounding marks
 * - Hardware Z-buffer depth testing (`GL_DEPTH_TEST`) + alpha-tested cutout for removed backgrounds
 * - Double-sided studio lighting so orbiting 360° keeps every ridge and detail clearly lit
 */
@Composable
fun Pure3dModelGlViewport(
    meshData: Pure3dMeshData,
    textureBitmap: Bitmap,
    isolationMode: Pure3dIsolationMode,
    depthScale: Float,
    yawDeg: Float,
    pitchDeg: Float,
    zoom: Float,
    panOffset: Offset,
    onOrbitTilt: (dx: Float, dy: Float) -> Unit,
    onTransform: (zoomDelta: Float, panDelta: Offset) -> Unit,
    onDoubleTapReset: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scheme = MaterialTheme.colorScheme

    val latestZoom by rememberUpdatedState(zoom)
    val latestOnOrbitTilt by rememberUpdatedState(onOrbitTilt)
    val latestOnTransform by rememberUpdatedState(onTransform)
    val latestOnDoubleTapReset by rememberUpdatedState(onDoubleTapReset)

    val renderer = remember { Pure3dModelGlRenderer() }
    val glSurfaceView = remember(context, renderer) {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        }
    }

    LaunchedEffect(backgroundColor) {
        renderer.updateBackgroundColor(backgroundColor.red, backgroundColor.green, backgroundColor.blue)
        glSurfaceView.requestRender()
    }

    LaunchedEffect(meshData, isolationMode, depthScale) {
        renderer.updateMesh(meshData, isolationMode, depthScale)
        glSurfaceView.requestRender()
    }

    LaunchedEffect(textureBitmap) {
        renderer.updateTexture(textureBitmap)
        glSurfaceView.requestRender()
    }

    LaunchedEffect(yawDeg, pitchDeg, zoom, panOffset) {
        renderer.updateCamera(
            yawDeg = yawDeg,
            pitchDeg = pitchDeg,
            zoom = zoom,
            panX = panOffset.x,
            panY = panOffset.y
        )
        glSurfaceView.requestRender()
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            glSurfaceView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.onPause()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        scheme.surfaceContainer,
                        scheme.surfaceContainerLowest
                    )
                )
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { latestOnDoubleTapReset() }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val isPinching = abs(gestureZoom - 1f) > 0.008f
                    if (!isPinching && latestZoom <= 1.05f) {
                        latestOnOrbitTilt(pan.x, pan.y)
                    } else {
                        latestOnTransform(gestureZoom, pan)
                    }
                }
            }
            .testTag("pure_3d_gl_viewport")
    ) {
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("pure_3d_gl_surface")
        )
    }
}

private class Pure3dModelGlRenderer : GLSurfaceView.Renderer {
    private val dataLock = Any()

    private var meshDirty = false
    private var textureDirty = false

    private var pendingVertices: FloatArray? = null
    private var pendingIndices: ShortArray? = null
    private var pendingBitmap: Bitmap? = null

    private var vertexBuffer: FloatBuffer? = null
    private var indexBuffer: ShortBuffer? = null
    private var activeIndexCount: Int = 0

    private var program = 0
    private var textureId = 0
    private var posAttr = 0
    private var normalAttr = 0
    private var uvAttr = 0
    private var mvpUniform = 0
    private var modelViewUniform = 0
    private var texUniform = 0

    @Volatile private var camYawDeg = -18f
    @Volatile private var camPitchDeg = 10f
    @Volatile private var camZoom = 1f
    @Volatile private var camPanX = 0f
    @Volatile private var camPanY = 0f
    @Volatile private var bgRed = 0.08f
    @Volatile private var bgGreen = 0.08f
    @Volatile private var bgBlue = 0.10f

    private var viewportWidth = 1
    private var viewportHeight = 1

    private val modelMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val mvMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    @Volatile private var wrapTextureHorizontal = false

    fun updateMesh(
        meshData: Pure3dMeshData,
        isolationMode: Pure3dIsolationMode,
        depthScale: Float
    ) {
        val verts = meshData.buildInterleavedVertices(depthScale, isolationMode)
        val indices = meshData.indicesFor(isolationMode)
        wrapTextureHorizontal = meshData.topology == Pure3dMeshTopology.OBJECT_360
        synchronized(dataLock) {
            pendingVertices = verts
            pendingIndices = indices
            meshDirty = true
        }
    }

    fun updateTexture(bitmap: Bitmap) {
        if (bitmap.isRecycled) return
        synchronized(dataLock) {
            pendingBitmap = bitmap
            textureDirty = true
        }
    }

    fun updateCamera(
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
        panX: Float,
        panY: Float
    ) {
        camYawDeg = yawDeg
        camPitchDeg = pitchDeg.coerceIn(-82f, 82f)
        camZoom = zoom.coerceIn(0.6f, 4.2f)
        camPanX = panX
        camPanY = panY
    }

    fun updateBackgroundColor(r: Float, g: Float, b: Float) {
        bgRed = r.coerceIn(0f, 1f)
        bgGreen = g.coerceIn(0f, 1f)
        bgBlue = b.coerceIn(0f, 1f)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(bgRed, bgGreen, bgBlue, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        posAttr = GLES20.glGetAttribLocation(program, "aPosition")
        normalAttr = GLES20.glGetAttribLocation(program, "aNormal")
        uvAttr = GLES20.glGetAttribLocation(program, "aTexCoord")
        mvpUniform = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        modelViewUniform = GLES20.glGetUniformLocation(program, "uMvMatrix")
        texUniform = GLES20.glGetUniformLocation(program, "uTexture")

        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        textureId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        synchronized(dataLock) {
            meshDirty = pendingVertices != null
            textureDirty = pendingBitmap != null
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClearColor(bgRed, bgGreen, bgBlue, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        var vertsToUpload: FloatArray? = null
        var idxToUpload: ShortArray? = null
        var bmpToUpload: Bitmap? = null

        synchronized(dataLock) {
            if (meshDirty) {
                vertsToUpload = pendingVertices
                idxToUpload = pendingIndices
                meshDirty = false
            }
            if (textureDirty) {
                bmpToUpload = pendingBitmap
                textureDirty = false
            }
        }

        if (vertsToUpload != null && idxToUpload != null) {
            val v = vertsToUpload!!
            val idx = idxToUpload!!
            vertexBuffer = ByteBuffer.allocateDirect(v.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .apply {
                    put(v)
                    position(0)
                }
            indexBuffer = ByteBuffer.allocateDirect(idx.size * 2)
                .order(ByteOrder.nativeOrder())
                .asShortBuffer()
                .apply {
                    put(idx)
                    position(0)
                }
            activeIndexCount = idx.size
        }

        bmpToUpload?.let { bmp ->
            if (!bmp.isRecycled && textureId != 0) {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            }
        }

        val vBuf = vertexBuffer ?: return
        val iBuf = indexBuffer ?: return
        if (activeIndexCount <= 0 || program == 0 || textureId == 0) return

        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 40f, aspect, 0.2f, 24f)

        val panWorldX = (camPanX / viewportWidth.toFloat()) * 1.8f / camZoom
        val panWorldY = -(camPanY / viewportHeight.toFloat()) * 1.8f / camZoom
        Matrix.setLookAtM(
            viewMatrix, 0,
            -panWorldX, -panWorldY, 3.05f / camZoom,
            -panWorldX, -panWorldY, 0f,
            0f, 1f, 0f
        )

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, camPitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, camYawDeg, 0f, 1f, 0f)

        Matrix.multiplyMM(mvMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, mvMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(mvpUniform, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(modelViewUniform, 1, false, mvMatrix, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_WRAP_S,
            if (wrapTextureHorizontal) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glUniform1i(texUniform, 0)

        val strideBytes = Pure3dMeshData.STRIDE_FLOATS * 4
        vBuf.position(0)
        GLES20.glEnableVertexAttribArray(posAttr)
        GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, strideBytes, vBuf)

        vBuf.position(3)
        GLES20.glEnableVertexAttribArray(normalAttr)
        GLES20.glVertexAttribPointer(normalAttr, 3, GLES20.GL_FLOAT, false, strideBytes, vBuf)

        vBuf.position(6)
        GLES20.glEnableVertexAttribArray(uvAttr)
        GLES20.glVertexAttribPointer(uvAttr, 2, GLES20.GL_FLOAT, false, strideBytes, vBuf)

        iBuf.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, activeIndexCount, GLES20.GL_UNSIGNED_SHORT, iBuf)

        GLES20.glDisableVertexAttribArray(posAttr)
        GLES20.glDisableVertexAttribArray(normalAttr)
        GLES20.glDisableVertexAttribArray(uvAttr)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun buildProgram(vs: String, fs: String): Int {
        val v = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        return GLES20.glCreateProgram().also { p ->
            GLES20.glAttachShader(p, v)
            GLES20.glAttachShader(p, f)
            GLES20.glLinkProgram(p)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uMvMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            varying vec3 vNormalEye;
            void main() {
                vTexCoord = aTexCoord;
                vNormalEye = normalize((uMvMatrix * vec4(aNormal, 0.0)).xyz);
                gl_Position = uMvpMatrix * aPosition;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            varying vec2 vTexCoord;
            varying vec3 vNormalEye;
            void main() {
                vec4 texColor = texture2D(uTexture, vTexCoord);
                if (texColor.a < 0.08) discard;
                vec3 n = normalize(vNormalEye);
                if (!gl_FrontFacing) n = -n;
                vec3 viewDir = vec3(0.0, 0.0, 1.0);
                vec3 keyDir = normalize(vec3(-0.35, 0.72, 0.60));
                vec3 fillDir = normalize(vec3(0.55, -0.25, 0.50));
                float keyDiff = max(dot(n, keyDir), 0.0);
                float fillDiff = max(dot(n, fillDir), 0.0);
                vec3 halfVec = normalize(keyDir + viewDir);
                float spec = pow(max(dot(n, halfVec), 0.0), 28.0) * 0.16;
                float rim = pow(1.0 - max(abs(n.z), 0.0), 2.4) * 0.14;
                float shade = clamp(0.60 + keyDiff * 0.38 + fillDiff * 0.14 + rim, 0.50, 1.15);
                vec3 lit = clamp(texColor.rgb * shade + vec3(spec), 0.0, 1.0);
                gl_FragColor = vec4(lit, texColor.a);
            }
        """
    }
}
