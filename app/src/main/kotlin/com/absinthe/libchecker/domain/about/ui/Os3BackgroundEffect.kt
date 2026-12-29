package com.absinthe.libchecker.domain.about.ui

import android.animation.ValueAnimator
import android.view.Choreographer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalConfiguration
import kotlin.math.cos
import kotlin.math.sin
import top.yukonga.miuix.kmp.material.RuntimeShader
import top.yukonga.miuix.kmp.material.asBrush
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal var os3DynamicBackgroundEnabled: Boolean = true

@Composable
internal fun Os3BackgroundEffect(
  modifier: Modifier = Modifier,
  bgModifier: Modifier = Modifier,
  isFullSize: Boolean = true,
  alpha: () -> Float = { 1f },
  content: @Composable BoxScope.() -> Unit
) {
  val shaderSupported = remember { isRuntimeShaderSupported() }
  if (!shaderSupported) {
    Box(modifier = modifier, content = content)
    return
  }
  val dynamic = remember { ValueAnimator.areAnimatorsEnabled() && os3DynamicBackgroundEnabled }
  val surface = MiuixTheme.colorScheme.surface
  val isDarkTheme = MiuixTheme.colorScheme.background.luminance() < 0.5f
  val isPad = LocalConfiguration.current.smallestScreenWidthDp >= 600
  val painter = remember { Os3BgPainter() }
  val preset = remember(isPad, isDarkTheme) { Os3BgConfig.get(isPad, isDarkTheme) }

  Box(modifier = modifier) {
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .then(bgModifier)
        .os3BgDraw(
          painter = painter,
          preset = preset,
          isPad = isPad,
          isDarkTheme = isDarkTheme,
          surface = surface,
          isFullSize = isFullSize,
          playing = dynamic,
          alpha = alpha
        )
    )
    content()
  }
}

private class Os3BgPreset(
  val points: FloatArray,
  val colors1: FloatArray,
  val colors2: FloatArray,
  val colors3: FloatArray,
  val colorInterpPeriod: Float,
  val lightOffset: Float,
  val saturateOffset: Float,
  val pointOffset: Float
)

private object Os3BgConfig {
  private val PHONE_LIGHT = Os3BgPreset(
    points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
    colors1 = floatArrayOf(1.0f, 0.9f, 0.94f, 1.0f, 1.0f, 0.84f, 0.89f, 1.0f, 0.97f, 0.73f, 0.82f, 1.0f, 0.64f, 0.65f, 0.98f, 1.0f),
    colors2 = floatArrayOf(0.58f, 0.74f, 1.0f, 1.0f, 1.0f, 0.9f, 0.93f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.97f, 0.77f, 0.84f, 1.0f),
    colors3 = floatArrayOf(0.98f, 0.86f, 0.9f, 1.0f, 0.6f, 0.73f, 0.98f, 1.0f, 0.92f, 0.93f, 1.0f, 1.0f, 0.56f, 0.69f, 1.0f, 1.0f),
    colorInterpPeriod = 5.0f,
    lightOffset = 0.1f,
    saturateOffset = 0.2f,
    pointOffset = 0.2f
  )

  private val PHONE_DARK = Os3BgPreset(
    points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
    colors1 = floatArrayOf(0.2f, 0.06f, 0.88f, 0.4f, 0.3f, 0.14f, 0.55f, 0.5f, 0.0f, 0.64f, 0.96f, 0.5f, 0.11f, 0.16f, 0.83f, 0.4f),
    colors2 = floatArrayOf(0.07f, 0.15f, 0.79f, 0.5f, 0.62f, 0.21f, 0.67f, 0.5f, 0.06f, 0.25f, 0.84f, 0.5f, 0.0f, 0.2f, 0.78f, 0.5f),
    colors3 = floatArrayOf(0.58f, 0.3f, 0.74f, 0.4f, 0.27f, 0.18f, 0.6f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f, 0.12f, 0.16f, 0.7f, 0.6f),
    colorInterpPeriod = 8.0f,
    lightOffset = 0.0f,
    saturateOffset = 0.17f,
    pointOffset = 0.4f
  )

  private val PAD_LIGHT = Os3BgPreset(
    points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
    colors1 = floatArrayOf(0.99f, 0.77f, 0.86f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.72f, 0.74f, 1.0f, 1.0f, 0.98f, 0.76f, 0.8f, 1.0f),
    colors2 = floatArrayOf(0.66f, 0.75f, 1.0f, 1.0f, 1.0f, 0.86f, 0.91f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.97f, 0.77f, 0.84f, 1.0f),
    colors3 = floatArrayOf(0.97f, 0.79f, 0.85f, 1.0f, 0.65f, 0.68f, 0.98f, 1.0f, 0.66f, 0.77f, 1.0f, 1.0f, 0.72f, 0.73f, 0.98f, 1.0f),
    colorInterpPeriod = 7.0f,
    lightOffset = 0.1f,
    saturateOffset = 0.2f,
    pointOffset = 0.2f
  )

  private val PAD_DARK = Os3BgPreset(
    points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
    colors1 = floatArrayOf(0.66f, 0.26f, 0.62f, 0.4f, 0.06f, 0.25f, 0.84f, 0.5f, 0.0f, 0.64f, 0.96f, 0.5f, 0.14f, 0.18f, 0.55f, 0.5f),
    colors2 = floatArrayOf(0.07f, 0.15f, 0.79f, 0.5f, 0.11f, 0.16f, 0.83f, 0.5f, 0.06f, 0.25f, 0.84f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f),
    colors3 = floatArrayOf(0.58f, 0.3f, 0.74f, 0.5f, 0.11f, 0.16f, 0.83f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f, 0.27f, 0.18f, 0.6f, 0.6f),
    colorInterpPeriod = 7.0f,
    lightOffset = 0.0f,
    saturateOffset = 0.0f,
    pointOffset = 0.2f
  )

  fun get(isPad: Boolean, isDark: Boolean): Os3BgPreset = when {
    isPad && isDark -> PAD_DARK
    isPad -> PAD_LIGHT
    isDark -> PHONE_DARK
    else -> PHONE_LIGHT
  }
}

private class Os3BgPainter {
  private val runtimeShader by lazy {
    RuntimeShader(OS3_BG_FRAG).also { shader ->
      shader.setFloatUniform("uTranslateY", 0f)
      shader.setFloatUniform("uNoiseScale", 1.5f)
      shader.setFloatUniform("uPointRadiusMulti", 1f)
      shader.setFloatUniform("uAlphaMulti", 1f)
    }
  }

  val brush: Brush get() = runtimeShader.asBrush()

  private val resolution = FloatArray(2)
  private val bound = FloatArray(4)
  private val colorsBuffer = FloatArray(16)
  private val pointsAnimBuffer = FloatArray(8)

  private var animTime = Float.NaN
  private var isDarkCached: Boolean? = null
  private var isPadCached: Boolean? = null
  private var presetApplied = false
  private var cachedLogoHeight = Float.NaN
  private var cachedTotalHeight = Float.NaN
  private var cachedTotalWidth = Float.NaN
  private var cachedColorStage = Float.NaN
  private var cachedColorsPreset: Os3BgPreset? = null
  private var cachedPointsAnimTime = Float.NaN
  private var cachedPointsAnimPreset: Os3BgPreset? = null

  fun updateResolution(width: Float, height: Float) {
    if (resolution[0] == width && resolution[1] == height) return
    resolution[0] = width
    resolution[1] = height
    runtimeShader.setFloatUniform("uResolution", resolution)
  }

  fun updateAnimTime(time: Float) {
    if (animTime == time) return
    animTime = time
    runtimeShader.setFloatUniform("uAnimTime", animTime)
  }

  fun updatePointsAnim(time: Float, preset: Os3BgPreset) {
    if (cachedPointsAnimTime == time && cachedPointsAnimPreset === preset) return
    val offset = preset.pointOffset
    var i = 0
    while (i < 4) {
      val srcX = preset.points[i * 3]
      val srcY = preset.points[i * 3 + 1]
      val animX = srcX + sin(time + srcY) * offset
      val animY = srcY + cos(time + animX) * offset
      pointsAnimBuffer[i * 2] = animX
      pointsAnimBuffer[i * 2 + 1] = animY
      i++
    }
    runtimeShader.setFloatUniform("uPointsAnim", pointsAnimBuffer)
    cachedPointsAnimTime = time
    cachedPointsAnimPreset = preset
  }

  fun updateColors(preset: Os3BgPreset, stage: Float) {
    if (cachedColorsPreset === preset && cachedColorStage == stage) return
    val base = stage.toInt()
    val raw = stage - base
    val fraction = raw * raw * (3f - 2f * raw)
    val start = colorsForCycleIndex(preset, base)
    val end = colorsForCycleIndex(preset, base + 1)
    for (i in 0 until 16) {
      colorsBuffer[i] = start[i] + (end[i] - start[i]) * fraction
    }
    runtimeShader.setFloatUniform("uColors", colorsBuffer)
    cachedColorsPreset = preset
    cachedColorStage = stage
  }

  private fun colorsForCycleIndex(preset: Os3BgPreset, index: Int): FloatArray = when (index.mod(4)) {
    1 -> preset.colors1
    3 -> preset.colors3
    else -> preset.colors2
  }

  fun updateBoundIfNeeded(logoHeight: Float, totalHeight: Float, totalWidth: Float) {
    if (cachedLogoHeight == logoHeight && cachedTotalHeight == totalHeight && cachedTotalWidth == totalWidth) return
    val heightRatio = logoHeight / totalHeight
    if (totalWidth <= totalHeight) {
      bound[0] = 0f
      bound[1] = 1f - heightRatio
      bound[2] = 1f
      bound[3] = heightRatio
    } else {
      val aspectRatio = totalWidth / totalHeight
      val contentCenterY = 1f - heightRatio / 2f
      bound[0] = 0f
      bound[1] = contentCenterY - aspectRatio / 2f
      bound[2] = 1f
      bound[3] = aspectRatio
    }
    runtimeShader.setFloatUniform("uBound", bound)
    cachedLogoHeight = logoHeight
    cachedTotalHeight = totalHeight
    cachedTotalWidth = totalWidth
  }

  fun updatePresetIfNeeded(isPad: Boolean, isDark: Boolean) {
    if (presetApplied && isDarkCached == isDark && isPadCached == isPad) return
    val preset = Os3BgConfig.get(isPad, isDark)
    runtimeShader.setFloatUniform("uPoints", preset.points)
    runtimeShader.setFloatUniform("uLightOffset", preset.lightOffset)
    runtimeShader.setFloatUniform("uSaturateOffset", preset.saturateOffset)
    isDarkCached = isDark
    isPadCached = isPad
    presetApplied = true
  }
}

private fun Modifier.os3BgDraw(
  painter: Os3BgPainter,
  preset: Os3BgPreset,
  isPad: Boolean,
  isDarkTheme: Boolean,
  surface: Color,
  isFullSize: Boolean,
  playing: Boolean,
  alpha: () -> Float
): Modifier = this then Os3BgElement(
  painter = painter,
  preset = preset,
  isPad = isPad,
  isDarkTheme = isDarkTheme,
  surface = surface,
  isFullSize = isFullSize,
  playing = playing,
  alpha = alpha
)

private data class Os3BgElement(
  val painter: Os3BgPainter,
  val preset: Os3BgPreset,
  val isPad: Boolean,
  val isDarkTheme: Boolean,
  val surface: Color,
  val isFullSize: Boolean,
  val playing: Boolean,
  val alpha: () -> Float
) : ModifierNodeElement<Os3BgNode>() {
  override fun create(): Os3BgNode = Os3BgNode(
    painter = painter,
    preset = preset,
    isPad = isPad,
    isDarkTheme = isDarkTheme,
    surface = surface,
    isFullSize = isFullSize,
    playing = playing,
    alpha = alpha
  )

  override fun update(node: Os3BgNode) {
    node.update(
      painter = painter,
      preset = preset,
      isPad = isPad,
      isDarkTheme = isDarkTheme,
      surface = surface,
      isFullSize = isFullSize,
      playing = playing,
      alpha = alpha
    )
  }
}

private class Os3BgNode(
  private var painter: Os3BgPainter,
  private var preset: Os3BgPreset,
  private var isPad: Boolean,
  private var isDarkTheme: Boolean,
  private var surface: Color,
  private var isFullSize: Boolean,
  private var playing: Boolean,
  private var alpha: () -> Float
) : Modifier.Node(),
  DrawModifierNode {
  private var animTime: Float = 0f
  private var startOffset: Float = 0f
  private var originNanos: Long = 0L
  private var lastEmitNanos: Long = 0L
  private var running: Boolean = false

  private val frameCallback = object : Choreographer.FrameCallback {
    override fun doFrame(frameTimeNanos: Long) {
      if (!running || !isAttached) return
      if (originNanos == 0L) {
        originNanos = frameTimeNanos
      } else {
        animTime = startOffset + (frameTimeNanos - originNanos) / 1_000_000_000f
        invalidateDraw()
      }
      Choreographer.getInstance().postFrameCallbackDelayed(this, FRAME_DELAY_MS)
    }
  }

  override fun onAttach() {
    if (playing) startAnimation()
  }

  override fun onDetach() {
    stopAnimation()
  }

  fun update(
    painter: Os3BgPainter,
    preset: Os3BgPreset,
    isPad: Boolean,
    isDarkTheme: Boolean,
    surface: Color,
    isFullSize: Boolean,
    playing: Boolean,
    alpha: () -> Float
  ) {
    this.painter = painter
    this.preset = preset
    this.isPad = isPad
    this.isDarkTheme = isDarkTheme
    this.surface = surface
    this.isFullSize = isFullSize
    this.alpha = alpha
    if (this.playing != playing) {
      this.playing = playing
      if (playing) startAnimation() else stopAnimation()
    }
    invalidateDraw()
  }

  private fun startAnimation() {
    if (running) return
    running = true
    startOffset = animTime
    originNanos = 0L
    lastEmitNanos = 0L
    Choreographer.getInstance().postFrameCallbackDelayed(frameCallback, FRAME_DELAY_MS)
  }

  private fun stopAnimation() {
    if (!running) return
    running = false
    Choreographer.getInstance().removeFrameCallback(frameCallback)
  }

  override fun ContentDrawScope.draw() {
    drawRect(surface)
    val alphaValue = alpha()
    if (alphaValue <= 0f) {
      stopAnimation()
    } else if (playing && !running) {
      startAnimation()
    }
    if (alphaValue > 0f && size.width > 0f && size.height > 0f) {
      val drawHeight = if (isFullSize) size.height * 0.8f else size.height * 0.5f
      val colorStage = animTime / preset.colorInterpPeriod.coerceAtLeast(1f)
      painter.updateResolution(size.width, size.height)
      painter.updateBoundIfNeeded(drawHeight, size.height, size.width)
      painter.updatePresetIfNeeded(isPad, isDarkTheme)
      painter.updateColors(preset, colorStage)
      painter.updateAnimTime(animTime)
      painter.updatePointsAnim(animTime, preset)
      drawRect(painter.brush, alpha = alphaValue)
    }
    drawContent()
  }

  private companion object {
    const val FRAME_DELAY_MS = 24L
  }
}

private const val OS3_BG_FRAG = """
    uniform vec2 uResolution;
    uniform float uAnimTime;
    uniform vec4 uBound;
    uniform float uTranslateY;
    uniform vec3 uPoints[4];
    uniform vec2 uPointsAnim[4];
    uniform vec4 uColors[4];
    uniform float uAlphaMulti;
    uniform float uNoiseScale;
    uniform float uPointRadiusMulti;
    uniform float uSaturateOffset;
    uniform float uLightOffset;

    vec3 rgb2hsv(vec3 c) {
        vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
        vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
        vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
        float d = q.x - min(q.w, q.y);
        float e = 1.0e-10;
        return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
    }

    vec3 hsv2rgb(vec3 c) {
        vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
        vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
        return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
    }

    float hash(vec2 p) {
        vec3 p3 = fract(vec3(p.xyx) * 0.13);
        p3 += dot(p3, p3.yzx + 3.333);
        return fract((p3.x + p3.y) * p3.z);
    }

    float perlin(vec2 x) {
        vec2 i = floor(x); vec2 f = fract(x);

        float a = hash(i); float b = hash(i + vec2(1.0, 0.0));
        float c = hash(i + vec2(0.0, 1.0)); float d = hash(i + vec2(1.0, 1.0));

        vec2 u = f * f * (3.0 - 2.0 * f);
        return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
    }

    float gradientNoise(in vec2 uv) {
        return fract(52.9829189 * fract(dot(uv, vec2(0.06711056, 0.00583715))));
    }

    vec4 main(vec2 fragCoord){
        vec2 vUv = fragCoord/uResolution;
        vUv.y = 1.0-vUv.y;
        vec2 uv = vUv;
        uv -= vec2(0., uTranslateY);
        uv.xy -= uBound.xy;
        uv.xy /= uBound.zw;

        vec4 color = vec4(0.0);
        float noiseValue = perlin(vUv * uNoiseScale + vec2(-uAnimTime, -uAnimTime));

        for (int i = 0; i < 4; i++){
            vec4 pointColor = uColors[i];
            pointColor.rgb *= pointColor.a;
            vec2 point = uPointsAnim[i];
            float rad = uPoints[i].z * uPointRadiusMulti;

            float d = distance(uv, point);
            float pct = smoothstep(rad, 0., d);
            color.rgb = mix(color.rgb, pointColor.rgb, pct);
            color.a = mix(color.a, pointColor.a, pct);
        }

        float oppositeNoise = smoothstep(0., 1., noiseValue);
        color.rgb /= color.a;
        vec3 hsv = rgb2hsv(color.rgb);
        hsv.y = mix(hsv.y, 0.0, oppositeNoise * uSaturateOffset);
        color.rgb = hsv2rgb(hsv);
        color.rgb += oppositeNoise * uLightOffset;

        color.a = clamp(color.a, 0., 1.);
        color.a *= uAlphaMulti;

        color += (10.0 / 255.0) * gradientNoise(fragCoord.xy) - (5.0 / 255.0);
        return vec4(color.rgb * color.a, color.a);
    }
"""
