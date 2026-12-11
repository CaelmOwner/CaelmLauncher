 package com.caelm.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.io.File

class MainActivity : ComponentActivity() {

    external fun prepareGame263(instanceDir: String): String

    private var nativeReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        nativeReady = try {
            System.loadLibrary("caelm_core")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }

        val baseDir = getExternalFilesDir(null) ?: filesDir
        val instance263Dir = File(baseDir, "instances/26.3")

        setContent {
            var logText by remember {
                mutableStateOf(
                    "Folder 26.3:\n${instance263Dir.absolutePath}\n\nTekan PLAY untuk cek kesiapan."
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E131F))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "CaelmLauncher • 26.3 (arm64-v8a)",
                        color = Color.White
                    )
                    Text(
                        text = logText,
                        color = Color(0xFFD1D5DB)
                    )
                    Button(
                        onClick = {
                            if (!instance263Dir.exists()) {
                                instance263Dir.mkdirs()
                            }
                            logText = if (nativeReady) {
                                prepareGame263(instance263Dir.absolutePath)
                            } else {
                                "Gagal memuat libcaelm_core.so (arm64-v8a)"
                            }
                        }
                    ) {
                        Text(text = "PLAY")
                    }
                }
            }
        }
    }
}
