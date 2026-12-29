package com.example

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.IOException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.BanyanDeep
import com.example.ui.theme.BanyanSurface
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SacredGold
import com.example.ui.theme.SacredGoldLight

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        // Subtle immersive experience while still allowing swipe-to-reveal system bars
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }

        setContent {
            MyApplicationTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                KushinagarGameScreen(
                    state = state,
                    viewModel = viewModel,
                    onToggleOrientation = {
                        val lockLandscape = viewModel.toggleLandscapeLocked()
                        requestedOrientation = if (lockLandscape) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                    },
                )
            }
        }
    }
}

private class AndroidWorldBridge(
    private val onStatus: (source: String, roads: Int, buildings: Int, statusText: String) -> Unit,
) {
    @JavascriptInterface
    fun onWorldStatus(source: String, roads: Int, buildings: Int, statusText: String) {
        onStatus(source, roads, buildings, statusText)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KushinagarGameScreen(
    state: WorldUiState,
    viewModel: MainViewModel,
    onToggleOrientation: () -> Unit,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeInsets = WindowInsets.safeDrawing
    val safeTopDp = (safeInsets.getTop(density) / density.density).toInt() + 12
    val safeLeftDp = (safeInsets.getLeft(density, layoutDirection) / density.density).toInt() + 12
    val safeRightDp = (safeInsets.getRight(density, layoutDirection) / density.density).toInt() + 12
    val safeBottomDp = (safeInsets.getBottom(density) / density.density).toInt() + 16

    BackHandler(enabled = state.showControlsSheet) {
        viewModel.setControlsSheetVisible(false)
    }

    LaunchedEffect(state.isLoadingPage, safeTopDp, safeLeftDp, safeRightDp, safeBottomDp, webViewRef) {
        if (!state.isLoadingPage) {
            webViewRef?.evaluateJavascript(
                "document.documentElement.style.setProperty('--safe-top','${safeTopDp}px');" +
                    "document.documentElement.style.setProperty('--safe-left','${safeLeftDp}px');" +
                    "document.documentElement.style.setProperty('--safe-right','${safeRightDp}px');" +
                    "document.documentElement.style.setProperty('--safe-bottom','${safeBottomDp}px');",
                null,
            )
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("AndroidBridge")
                destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BanyanDeep),
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_webview"),
            factory = { ctx ->
                buildConfiguredWebView(
                    context = ctx,
                    onPageLoaded = { viewModel.onPageFinished() },
                    onMainError = { viewModel.onPageError() },
                    onStatus = { src, roads, bldgs, label ->
                        (ctx as? Activity)?.runOnUiThread {
                            viewModel.onWorldStatusUpdate(src, roads, bldgs, label)
                        }
                    },
                ).also { webViewRef = it }
            },
        )

        // Compact floating top-right utility toolbar (3 x 48dp buttons never overlap minimap on narrow phones)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolbarIconButton(
                onClick = { webViewRef?.evaluateJavascript("window.KushinagarAPI && window.KushinagarAPI.respawnAtTemple();", null) },
                contentDescription = "Return to Golden Temple",
                testTag = "temple_button",
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
            ToolbarIconButton(
                onClick = onToggleOrientation,
                contentDescription = stringResource(R.string.cd_toggle_orientation),
                testTag = "rotate_button",
                tint = if (state.isLandscapeLocked) SacredGoldLight else IvoryText,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ScreenRotation,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
            ToolbarIconButton(
                onClick = { viewModel.setControlsSheetVisible(true) },
                contentDescription = stringResource(R.string.cd_controls_info),
                testTag = "help_button",
            ) {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Brief loading backdrop while WebView parses the local asset
        AnimatedVisibility(
            visible = state.isLoadingPage,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1A3D29), BanyanDeep),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = SacredGold,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.loading_engine),
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.hud_coordinates),
                        style = MaterialTheme.typography.bodySmall,
                        color = SacredGoldLight.copy(alpha = 0.8f),
                    )
                }
            }
        }

        // Error fallback state if main local HTML failed to load
        if (state.hasLoadError) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BanyanDeep),
                color = BanyanDeep,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = SacredGold,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.error_load_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            viewModel.onRetryRequested()
                            webViewRef?.loadUrl(ASSET_GAME_URL)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SacredGold,
                            contentColor = BanyanDeep,
                        ),
                        modifier = Modifier.testTag("retry_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.error_load_retry),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Controls & Map Info Sheet
        if (state.showControlsSheet) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.setControlsSheetVisible(false) },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = BanyanSurface,
                contentColor = IvoryText,
            ) {
                ControlsInfoSheetContent(
                    state = state,
                    onCycleCamera = {
                        webViewRef?.evaluateJavascript("window.KushinagarAPI && window.KushinagarAPI.cycleCamera();", null)
                    },
                    onReloadMap = {
                        webViewRef?.evaluateJavascript("window.KushinagarAPI && window.KushinagarAPI.reloadMap();", null)
                        viewModel.setControlsSheetVisible(false)
                    },
                    onToggleTouch = {
                        webViewRef?.evaluateJavascript("window.KushinagarAPI && window.KushinagarAPI.toggleTouchControls();", null)
                    },
                    onDismiss = { viewModel.setControlsSheetVisible(false) },
                )
            }
        }
    }
}

@Composable
private fun ToolbarIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    tint: Color = IvoryText,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color(0xAA101A14),
        border = BorderStroke(1.dp, SacredGold.copy(alpha = 0.32f)),
    ) {
        IconButton(
            onClick = onClick,
            colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
            modifier = Modifier.testTag(testTag),
        ) {
            content()
        }
    }
}

@Composable
private fun ControlsInfoSheetContent(
    state: WorldUiState,
    onCycleCamera: () -> Unit,
    onReloadMap: () -> Unit,
    onToggleTouch: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isLive = state.mapSource == "geojson"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
    ) {
        Text(
            text = stringResource(R.string.controls_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = SacredGoldLight,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.controls_sheet_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = IvoryMuted,
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Live data chip
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF14231A),
            border = BorderStroke(1.dp, (if (isLive) EmeraldLive else SacredGold).copy(alpha = 0.4f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(if (isLive) EmeraldLive else SacredGold, CircleShape),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${state.statusLabel} · ${state.roadCount} roads · ${state.buildingCount} buildings",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onCycleCamera,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF243F2F),
                    contentColor = IvoryText,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("camera_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Camera", maxLines = 1)
            }
            Button(
                onClick = onReloadMap,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF243F2F),
                    contentColor = IvoryText,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("refresh_map_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Reload Map", maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.controls_touch_header),
            style = MaterialTheme.typography.titleSmall,
            color = SacredGold,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.controls_touch_body),
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryText,
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.controls_desktop_header),
            style = MaterialTheme.typography.titleSmall,
            color = SacredGold,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.controls_desktop_body),
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryText,
        )

        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onToggleTouch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF243F2F),
                    contentColor = IvoryText,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("toggle_touch_button"),
            ) {
                Text(text = "Toggle Touch")
            }
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SacredGold,
                    contentColor = BanyanDeep,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("sheet_close_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_got_it),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun buildConfiguredWebView(
    context: android.content.Context,
    onPageLoaded: () -> Unit,
    onMainError: () -> Unit,
    onStatus: (String, Int, Int, String) -> Unit,
): WebView {
    return WebView(context).apply {
        setBackgroundColor(AndroidColor.parseColor("#14241B"))
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
        }

        addJavascriptInterface(AndroidWorldBridge(onStatus), "AndroidBridge")
        webChromeClient = WebChromeClient()
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
            ): WebResourceResponse? {
                val uri = request?.url ?: return null
                if (uri.scheme == "https" && uri.host == ASSET_HOST) {
                    val rawPath = uri.path ?: return null
                    if (rawPath.startsWith("/assets/")) {
                        val assetPath = rawPath.removePrefix("/assets/")
                        if (assetPath.isEmpty() || assetPath.contains("..")) return null
                        return try {
                            val stream = context.assets.open(assetPath)
                            WebResourceResponse(
                                guessMimeType(assetPath),
                                "UTF-8",
                                stream,
                            )
                        } catch (_: IOException) {
                            WebResourceResponse(
                                "text/plain",
                                "UTF-8",
                                404,
                                "Not Found",
                                emptyMap(),
                                "".byteInputStream(),
                            )
                        }
                    }
                }
                return null
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                onPageLoaded()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    onMainError()
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
            ): Boolean {
                onMainError()
                return true
            }
        }

        loadUrl(ASSET_GAME_URL)
    }
}

private fun guessMimeType(assetPath: String): String = when {
    assetPath.endsWith(".html", ignoreCase = true) -> "text/html"
    assetPath.endsWith(".geojson", ignoreCase = true) -> "application/geo+json"
    assetPath.endsWith(".json", ignoreCase = true) -> "application/json"
    assetPath.endsWith(".glb", ignoreCase = true) -> "model/gltf-binary"
    assetPath.endsWith(".gltf", ignoreCase = true) -> "model/gltf+json"
    assetPath.endsWith(".js", ignoreCase = true) -> "application/javascript"
    assetPath.endsWith(".css", ignoreCase = true) -> "text/css"
    assetPath.endsWith(".svg", ignoreCase = true) -> "image/svg+xml"
    assetPath.endsWith(".png", ignoreCase = true) -> "image/png"
    assetPath.endsWith(".jpg", ignoreCase = true) || assetPath.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
    else -> "application/octet-stream"
}

private const val ASSET_HOST = "appassets.androidplatform.net"
private const val ASSET_GAME_URL = "https://$ASSET_HOST/assets/kushinagar_world.html"
