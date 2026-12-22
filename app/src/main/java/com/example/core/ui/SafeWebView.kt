package com.example.core.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

fun isSafeWebUrl(url: String): Boolean {
    val scheme = runCatching { Uri.parse(url.trim()).scheme?.lowercase() }.getOrNull()
    return scheme == "http" || scheme == "https"
}

fun buildOfflineFallbackHtml(url: String, errorText: String): String {
    val safeUrl = htmlEscape(url)
    val safeErr = htmlEscape(errorText)
    return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width,initial-scale=1.0" />
          <style>
            body { margin:0; font-family: system-ui, sans-serif; background:#141923; color:#eef2f7; display:flex; align-items:center; justify-content:center; min-height:100vh; padding:24px; box-sizing:border-box; }
            .box { max-width:460px; background:#1e2635; border:1px solid rgba(255,255,255,.12); border-radius:16px; padding:24px; }
            h2 { margin:0 0 8px; font-size:20px; color:#60cdff; }
            p { margin:6px 0; font-size:13px; line-height:1.5; opacity:.85; word-break:break-word; }
            a { display:inline-block; margin-top:14px; background:#0067c0; color:#fff; text-decoration:none; padding:10px 18px; border-radius:8px; font-weight:600; font-size:13px; }
          </style>
        </head>
        <body>
          <div class="box">
            <h2>Unable to reach page</h2>
            <p><strong>Address:</strong> $safeUrl</p>
            <p><strong>Reason:</strong> $safeErr</p>
            <p>Check your internet connection or try again.</p>
            <a href="$safeUrl">Retry</a>
          </div>
        </body>
        </html>
    """.trimIndent()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SafeWebView(
    url: String? = null,
    htmlContent: String? = null,
    baseUrl: String = "https://local.winpocket/",
    reloadNonce: Int = 0,
    modifier: Modifier = Modifier,
    onWebViewReady: (WebView) -> Unit = {},
    onProgressChanged: (Int) -> Unit = {},
    onPageLoaded: (url: String, title: String) -> Unit = { _, _ -> }
) {
    val contentKey = when {
        htmlContent != null -> "html:${htmlContent.hashCode()}:$reloadNonce"
        !url.isNullOrBlank() -> "url:$url:$reloadNonce"
        else -> "blank:$reloadNonce"
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    cacheMode = WebSettings.LOAD_DEFAULT
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onProgressChanged(newProgress)
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val reqUrl = request?.url?.toString() ?: return true
                        return !isSafeWebUrl(reqUrl)
                    }

                    override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                        super.onPageStarted(view, pageUrl, favicon)
                    }

                    override fun onPageFinished(view: WebView?, pageUrl: String?) {
                        super.onPageFinished(view, pageUrl)
                        if (pageUrl.isNullOrBlank()) return
                        if (pageUrl.startsWith("about:blank") || pageUrl.startsWith("data:")) return
                        onPageLoaded(pageUrl, view?.title ?: "")
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            val badUrl = request.url?.toString() ?: ""
                            val desc = error?.description?.toString() ?: "Network error"
                            if (badUrl.startsWith("http://") || badUrl.startsWith("https://")) {
                                val html = buildOfflineFallbackHtml(badUrl, desc)
                                view?.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                            }
                        }
                    }
                }
                onWebViewReady(this)
            }
        },
        update = { webView ->
            if (webView.tag != contentKey) {
                webView.tag = contentKey
                when {
                    htmlContent != null -> {
                        webView.loadDataWithBaseURL(baseUrl, htmlContent, "text/html", "UTF-8", null)
                    }
                    !url.isNullOrBlank() && isSafeWebUrl(url) -> {
                        webView.loadUrl(url)
                    }
                    else -> {
                        webView.loadUrl("about:blank")
                    }
                }
            }
        },
        onRelease = { webView ->
            runCatching {
                webView.stopLoading()
                webView.clearHistory()
                webView.removeAllViews()
                webView.destroy()
            }
        }
    )
}
