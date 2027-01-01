package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.SeedData
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.ElectricViolet

private enum class SurfingMode(val title: String) {
    YOUTUBE("YouTube"),
    TIKTOK("TikTok"),
    PR_SOCIAL("PR.Social")
}

private fun classifyVideoTarget(rawUrl: String): SurfingMode? {
    val lower = rawUrl.lowercase()
    return when {
        lower.contains("youtube.com") || lower.contains("youtu.be") -> SurfingMode.YOUTUBE
        lower.contains("tiktok.com") -> SurfingMode.TIKTOK
        else -> null
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createSafeWebView(
    context: android.content.Context,
    enableMultiWindow: Boolean = false
): WebView {
    return WebView(context).apply {
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.setSupportMultipleWindows(enableMultiWindow)
        settings.javaScriptCanOpenWindowsAutomatically = enableMultiWindow
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
    }
}

@Composable
fun SurfingScreen(
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Default to PR.Social or switch automatically when "Open the video" is tapped inside PR.Social
    var mode by remember { mutableStateOf(SurfingMode.PR_SOCIAL) }
    var progressMap by remember { mutableStateOf(mapOf<SurfingMode, Int>()) }
    var canGoBackMap by remember { mutableStateOf(mapOf<SurfingMode, Boolean>()) }
    var hasLoadedYouTube by remember { mutableStateOf(false) }
    var hasLoadedTikTok by remember { mutableStateOf(false) }

    // Keep 3 completely separate persistent WebView instances alive so PR.Social NEVER loses its task!
    val prSocialWebView = remember { createSafeWebView(context, enableMultiWindow = true) }
    val youtubeWebView = remember { createSafeWebView(context, enableMultiWindow = false) }
    val tiktokWebView = remember { createSafeWebView(context, enableMultiWindow = false) }

    fun webViewFor(target: SurfingMode): WebView = when (target) {
        SurfingMode.PR_SOCIAL -> prSocialWebView
        SurfingMode.YOUTUBE -> youtubeWebView
        SurfingMode.TIKTOK -> tiktokWebView
    }

    fun routeVideoUrl(target: SurfingMode, url: String) {
        if (!url.startsWith("https://", ignoreCase = true) && !url.startsWith("http://", ignoreCase = true)) {
            return
        }
        val safeUrl = if (url.startsWith("http://", ignoreCase = true)) {
            "https://" + url.substringAfter("://")
        } else {
            url
        }
        when (target) {
            SurfingMode.YOUTUBE -> {
                hasLoadedYouTube = true
                youtubeWebView.loadUrl(safeUrl)
                mode = SurfingMode.YOUTUBE
            }
            SurfingMode.TIKTOK -> {
                hasLoadedTikTok = true
                tiktokWebView.loadUrl(safeUrl)
                mode = SurfingMode.TIKTOK
            }
            SurfingMode.PR_SOCIAL -> {
                prSocialWebView.loadUrl(safeUrl)
                mode = SurfingMode.PR_SOCIAL
            }
        }
    }

    // Configure clients once for all 3 persistent WebViews
    val containerRef = remember { mutableStateOf<FrameLayout?>(null) }
    val tempCatchers = remember { mutableListOf<WebView>() }

    DisposableEffect(Unit) {
        fun attachProgressClients(target: SurfingMode, webView: WebView) {
            webView.webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressMap = progressMap + (target to newProgress)
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    if (target != SurfingMode.PR_SOCIAL || resultMsg == null) return false

                    // Hidden temporary catcher intercepts "Open the video" (target="_blank" / window.open)
                    // and routes YouTube -> YouTube tab, TikTok -> TikTok tab while PR.Social stays untouched!
                    val catcher = createSafeWebView(context, enableMultiWindow = false)
                    var handled = false
                    var destroyed = false

                    fun cleanupCatcher() {
                        if (destroyed) return
                        destroyed = true
                        tempCatchers.remove(catcher)
                        containerRef.value?.removeView(catcher)
                        runCatching {
                            catcher.stopLoading()
                            catcher.destroy()
                        }
                    }

                    fun tryRoute(candidateUrl: String?): Boolean {
                        if (handled || candidateUrl.isNullOrBlank() || candidateUrl == "about:blank") return false
                        val dest = classifyVideoTarget(candidateUrl)
                        if (dest != null) {
                            handled = true
                            routeVideoUrl(dest, candidateUrl)
                            catcher.post { cleanupCatcher() }
                            return true
                        }
                        return false
                    }

                    catcher.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            v: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val reqUrl = request?.url?.toString() ?: return true
                            val scheme = request.url?.scheme?.lowercase()
                            if (scheme != "https" && scheme != "http") {
                                catcher.post { cleanupCatcher() }
                                return true
                            }
                            if (tryRoute(reqUrl)) return true
                            return false
                        }

                        override fun onPageStarted(v: WebView?, url: String?, favicon: Bitmap?) {
                            if (url.isNullOrBlank() || url == "about:blank") return
                            if (tryRoute(url)) return
                            if (!handled && !url.contains("pr.social", ignoreCase = true)) {
                                // Non-video external popup: load safely in PR.Social tab and clean up catcher
                                handled = true
                                prSocialWebView.loadUrl(url)
                                catcher.post { cleanupCatcher() }
                            }
                        }

                        override fun onPageFinished(v: WebView?, url: String?) {
                            if (url.isNullOrBlank() || url == "about:blank") return
                            if (!handled) {
                                if (!tryRoute(url)) {
                                    handled = true
                                    prSocialWebView.loadUrl(url)
                                    catcher.post { cleanupCatcher() }
                                }
                            }
                        }
                    }

                    tempCatchers.add(catcher)
                    containerRef.value?.addView(
                        catcher,
                        FrameLayout.LayoutParams(1, 1)
                    )
                    catcher.visibility = View.INVISIBLE

                    val transport = resultMsg.obj as? WebView.WebViewTransport ?: run {
                        cleanupCatcher()
                        return false
                    }
                    transport.webView = catcher
                    resultMsg.sendToTarget()
                    return true
                }
            }

            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val reqUrl = request?.url?.toString() ?: return true
                    val scheme = request.url?.scheme?.lowercase()
                    if (scheme != "https" && scheme != "http") {
                        return true
                    }
                    // Direct same-tab link interception inside PR.Social: route YouTube/TikTok to their own tabs!
                    if (target == SurfingMode.PR_SOCIAL) {
                        val dest = classifyVideoTarget(reqUrl)
                        if (dest != null) {
                            routeVideoUrl(dest, reqUrl)
                            return true
                        }
                    }
                    return false
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    canGoBackMap = canGoBackMap + (target to (view?.canGoBack() == true))
                    if (target == SurfingMode.PR_SOCIAL && !url.isNullOrBlank()) {
                        val dest = classifyVideoTarget(url)
                        if (dest != null) {
                            view?.stopLoading()
                            if (view?.canGoBack() == true) {
                                view.goBack()
                            }
                            routeVideoUrl(dest, url)
                        }
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    canGoBackMap = canGoBackMap + (target to (view?.canGoBack() == true))
                    progressMap = progressMap + (target to 100)
                }
            }
        }

        attachProgressClients(SurfingMode.PR_SOCIAL, prSocialWebView)
        attachProgressClients(SurfingMode.YOUTUBE, youtubeWebView)
        attachProgressClients(SurfingMode.TIKTOK, tiktokWebView)

        if (prSocialWebView.url.isNullOrBlank()) {
            prSocialWebView.loadUrl(SeedData.PR_SOCIAL_URL)
        }

        onDispose {
            tempCatchers.toList().forEach {
                it.stopLoading()
                it.destroy()
            }
            tempCatchers.clear()
            listOf(prSocialWebView, youtubeWebView, tiktokWebView).forEach {
                it.stopLoading()
                it.destroy()
            }
        }
    }

    // Lazy-load YouTube or TikTok home only if the user taps those tabs manually before a video routes there
    fun selectTab(target: SurfingMode) {
        mode = target
        when (target) {
            SurfingMode.YOUTUBE -> {
                if (!hasLoadedYouTube) {
                    hasLoadedYouTube = true
                    youtubeWebView.loadUrl(SeedData.YOUTUBE_URL)
                }
            }
            SurfingMode.TIKTOK -> {
                if (!hasLoadedTikTok) {
                    hasLoadedTikTok = true
                    tiktokWebView.loadUrl(SeedData.TIKTOK_URL)
                }
            }
            SurfingMode.PR_SOCIAL -> Unit
        }
    }

    val activeWebView = webViewFor(mode)
    val activeProgress = progressMap[mode] ?: 0
    val activeCanGoBack = canGoBackMap[mode] == true

    BackHandler(enabled = activeCanGoBack || mode != SurfingMode.PR_SOCIAL) {
        if (activeWebView.canGoBack()) {
            activeWebView.goBack()
        } else if (mode != SurfingMode.PR_SOCIAL) {
            mode = SurfingMode.PR_SOCIAL
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Clean Top Surfing Header: ONLY YouTube | TikTok | PR.Social (no Auto Watch button, no URL bar!)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.surfingTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = AquaCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SurfModeButton(
                        label = strings.surfingTabYoutube,
                        icon = Icons.Filled.PlayCircle,
                        selected = mode == SurfingMode.YOUTUBE,
                        accent = Color(0xFFFF4D4F),
                        onClick = { selectTab(SurfingMode.YOUTUBE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("surfing_tab_youtube")
                    )
                    SurfModeButton(
                        label = strings.surfingTabTiktok,
                        icon = Icons.Filled.MusicNote,
                        selected = mode == SurfingMode.TIKTOK,
                        accent = AquaCyan,
                        onClick = { selectTab(SurfingMode.TIKTOK) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("surfing_tab_tiktok")
                    )
                    SurfModeButton(
                        label = strings.surfingTabPrSocial,
                        icon = Icons.Filled.Public,
                        selected = mode == SurfingMode.PR_SOCIAL,
                        accent = ElectricViolet,
                        onClick = { selectTab(SurfingMode.PR_SOCIAL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("surfing_tab_pr_social")
                    )
                }
            }
        }

        // Hidden-URL Clean Toolbar (Back · Tab Name · Reload)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (activeWebView.canGoBack()) {
                            activeWebView.goBack()
                        } else if (mode != SurfingMode.PR_SOCIAL) {
                            mode = SurfingMode.PR_SOCIAL
                        }
                    },
                    enabled = activeCanGoBack || mode != SurfingMode.PR_SOCIAL
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.surfingBack,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                )
                IconButton(onClick = { activeWebView.reload() }) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = strings.surfingReload,
                        tint = AquaCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = activeProgress in 1..99) {
            LinearProgressIndicator(
                progress = { activeProgress / 100f },
                color = when (mode) {
                    SurfingMode.YOUTUBE -> Color(0xFFFF4D4F)
                    SurfingMode.TIKTOK -> AquaCyan
                    SurfingMode.PR_SOCIAL -> ElectricViolet
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Persistent 3-WebView Container: all 3 stay alive simultaneously in memory!
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    (prSocialWebView.parent as? ViewGroup)?.removeView(prSocialWebView)
                    (youtubeWebView.parent as? ViewGroup)?.removeView(youtubeWebView)
                    (tiktokWebView.parent as? ViewGroup)?.removeView(tiktokWebView)

                    addView(prSocialWebView)
                    addView(youtubeWebView)
                    addView(tiktokWebView)
                    containerRef.value = this
                }
            },
            update = { frame ->
                prSocialWebView.visibility = if (mode == SurfingMode.PR_SOCIAL) View.VISIBLE else View.INVISIBLE
                youtubeWebView.visibility = if (mode == SurfingMode.YOUTUBE) View.VISIBLE else View.INVISIBLE
                tiktokWebView.visibility = if (mode == SurfingMode.TIKTOK) View.VISIBLE else View.INVISIBLE

                val active = when (mode) {
                    SurfingMode.PR_SOCIAL -> prSocialWebView
                    SurfingMode.YOUTUBE -> youtubeWebView
                    SurfingMode.TIKTOK -> tiktokWebView
                }
                if (frame.indexOfChild(active) != frame.childCount - 1) {
                    active.bringToFront()
                }
            }
        )
    }
}

@Composable
private fun SurfModeButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
