package com.aslen.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aslen.app.ui.AslenViewModel
import com.aslen.app.web.AslenWebViewScreen
import com.aslen.app.web.WebAppBridge
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF101012.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF101012.toInt())
        )
        setContent {
            val vm: AslenViewModel = viewModel()
            AslenWebViewScreen(
                vm = vm,
                onShareFile = { file, mimeType -> shareFile(file, mimeType) },
                onOpenExternalUrl = { url -> openExternalUrl(url) },
                onExitApp = { finish() }
            )
        }
    }

    private fun shareFile(file: File, mimeType: String): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Paylaş"))
        true
    }.getOrDefault(false)

    private fun openExternalUrl(url: String) {
        if (!WebAppBridge.isAllowedExternalUrl(url)) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
    }
}
