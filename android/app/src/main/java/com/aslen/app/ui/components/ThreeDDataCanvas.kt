package com.aslen.app.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aslen.app.model.KaggleInsight
import org.json.JSONArray
import org.json.JSONObject

/**
 * Etkileşimli Three.js WebGL 3D Veri Uzayı (parmakla 360° döndürülebilir).
 * İnternet kapalıysa dahili 3D-projeksiyon Canvas yedeğine otomatik geçer.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ThreeDDataCanvas(
    insight: KaggleInsight,
    modifier: Modifier = Modifier
) {
    val payloadJson = JSONObject()
        .put("domain", insight.domain)
        .put("percentile", insight.percentile)
        .put("highlight", insight.highlightBinIndex)
        .put("bins", JSONArray(insight.histogramBins))
        .toString()

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(20.dp)),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.parseColor("#0B1018"))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                setOnTouchListener { v, event ->
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    false
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        view?.evaluateJavascript(
                            "window.renderAslen3D(${JSONObject.quote(payloadJson)});",
                            null
                        )
                    }
                }
                loadUrl("file:///android_asset/three_viz.html")
            }
        },
        update = { webView ->
            webView.evaluateJavascript(
                "if(window.renderAslen3D){window.renderAslen3D(${JSONObject.quote(payloadJson)});}",
                null
            )
        }
    )
}
