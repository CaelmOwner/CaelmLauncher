package com.caelm.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.io.File

enum class AssetCat(val onDir: String, val offDir: String, val label: String) {
    MODS("mods", "mods_off", "Mods"),
    PACKS("resourcepacks", "resourcepacks_off", "Texture Pack"),
    SHADERS("shaderpacks", "shaderpacks_off", "Shader")
}

data class AssetItem(val name: String, val file: File, val cat: AssetCat, val active: Boolean)

class CaelmRepo(private val ctx: Context) {
    val root = File(ctx.getExternalFilesDir(null), "caelm_26_3").apply { mkdirs() }
    private val cfgFile = File(root, "rust_perf.json")

    fun dir(cat: AssetCat, active: Boolean) =
        File(root, if (active) cat.onDir else cat.offDir).apply { mkdirs() }

    fun list(cat: AssetCat): List<AssetItem> {
        val out = mutableListOf<AssetItem>()
        dir(cat, true).listFiles()?.filter { it.isFile }?.forEach { out.add(AssetItem(it.name, it, cat, true)) }
        dir(cat, false).listFiles()?.filter { it.isFile }?.forEach { out.add(AssetItem(it.name, it, cat, false)) }
        return out.sortedBy { it.name.lowercase() }
    }

    fun toggle(item: AssetItem) {
        item.file.renameTo(File(dir(item.cat, !item.active), item.file.name))
    }

    fun delete(item: AssetItem) { item.file.delete() }

    fun importUri(uri: Uri, cat: AssetCat): Boolean {
        var name = uri.path?.substringAfterLast('/') ?: "imported_asset"
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0) name = c.getString(i)
            }
        }
        val dest = File(dir(cat, true), name)
        ctx.contentResolver.openInputStream(uri)?.use { inp -> dest.outputStream().use { inp.copyTo(it) } }
        return dest.exists() && dest.length() > 0L
    }

    fun saveConfig(cull: Boolean, cullDist: Int, chunks: Int, fps: Int, fastUi: Boolean) {
        val json = JSONObject().apply {
            put("version", "26.3")
            put("entityCulling", cull)
            put("entityCullDistance", cullDist)
            put("renderDistance", chunks)
            put("targetFps", fps)
            put("fastUi", fastUi)
        }
        cfgFile.writeText(json.toString(2))
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CaelmApp() }
    }
}

@Composable
fun CaelmApp() {
    val ctx = LocalContext.current
    val repo = remember { CaelmRepo(ctx) }
    var tab by remember { mutableStateOf("MODS") }
    var items by remember { mutableStateOf(repo.list(AssetCat.MODS)) }

    var entityCulling by remember { mutableStateOf(true) }
    var cullDist by remember { mutableStateOf(36f) }
    var chunks by remember { mutableStateOf(6f) }
    var targetFps by remember { mutableStateOf(90) }
    var fastUi by remember { mutableStateOf(true) }

    fun reload() {
        items = when (tab) {
            "PACKS" -> repo.list(AssetCat.PACKS)
            "SHADERS" -> repo.list(AssetCat.SHADERS)
            else -> repo.list(AssetCat.MODS)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            val cat = when (tab) {
                "PACKS" -> AssetCat.PACKS
                "SHADERS" -> AssetCat.SHADERS
                else -> AssetCat.MODS
            }
            if (repo.importUri(it, cat)) {
                reload()
                Toast.makeText(ctx, "Berhasil diimpor!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val panel = if (fastUi) Color(0xFF141A24) else Color(0xCC141A24)

    Row(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0B0F17)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.width(175.dp).fillMaxHeight().background(panel, RoundedCornerShape(14.dp))
                .border(1.dp, Color(0x2600E5FF), RoundedCornerShape(14.dp)).padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CaelmLauncher", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Rust 26.3 • Helio G85", color = Color.Gray, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                listOf("MODS" to "Mods", "PACKS" to "Texture Pack", "SHADERS" to "Shader", "RUST" to "Rust Settings").forEach { (id, title) ->
                    Button(
                        onClick = { tab = id; if (id != "RUST") reload() },
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (tab == id) Color(0xFF7C4DFF) else Color(0xFF1F2736)),
                        shape = RoundedCornerShape(8.dp)
                    ) { Text(title, fontSize = 12.sp, color = Color.White) }
                }
            }
            Text("Culling: ${if (entityCulling) "ON (${cullDist.toInt()}m)" else "OFF"}", color = Color(0xFF64FFDA), fontSize = 11.sp)
        }

        Column(
            modifier = Modifier.weight(1.5f).fillMaxHeight().background(panel, RoundedCornerShape(14.dp))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp)).padding(14.dp)
        ) {
            if (tab != "RUST") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("$tab (${items.count { it.active }}/${items.size} Aktif)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Button(onClick = { picker.launch(arrayOf("*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF))) {
                        Text("+ Import", color = Color.White, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items) { item ->
                        Row(
                            Modifier.fillMaxWidth().background(Color(0xFF1D2534), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.name, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { repo.delete(item); reload() }) { Text("Hapus", color = Color(0xFFFF6E6E), fontSize = 11.sp) }
                            Switch(checked = item.active, onCheckedChange = { repo.toggle(item); reload() })
                        }
                    }
                }
            } else {
                Text("RUST 26.3 PERFORMANCE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120).forEach { fps ->
                        Button(
                            onClick = { targetFps = fps },
                            colors = ButtonDefaults.buttonColors(containerColor = if (targetFps == fps) Color(0xFF00BFA5) else Color(0xFF232C3D))
                        ) { Text("$fps FPS", fontSize = 11.sp, color = Color.White) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Render Distance: ${chunks.toInt()} Chunks", color = Color.White, fontSize = 12.sp)
                Slider(value = chunks, onValueChange = { chunks = it }, valueRange = 4f..12f, steps = 7)
                Text("Entity Culling Distance: ${cullDist.toInt()}m", color = Color.White, fontSize = 12.sp)
                Slider(value = cullDist, onValueChange = { cullDist = it }, valueRange = 16f..64f, steps = 11)
            }
        }

        Column(
            modifier = Modifier.width(195.dp).fillMaxHeight().background(panel, RoundedCornerShape(14.dp))
                .border(1.dp, Color(0x2664FFDA), RoundedCornerShape(14.dp)).padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ENGINE 26.3", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("$targetFps FPS • ${chunks.toInt()} Chunks", color = Color(0xFF64FFDA), fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Entity Culling", color = Color.White, fontSize = 12.sp)
                    Switch(checked = entityCulling, onCheckedChange = { entityCulling = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Fast UI", color = Color.White, fontSize = 12.sp)
                    Switch(checked = fastUi, onCheckedChange = { fastUi = it })
                }
            }
            Button(
                onClick = {
                    repo.saveConfig(entityCulling, cullDist.toInt(), chunks.toInt(), targetFps, fastUi)
                    val lib = File(ctx.applicationInfo.nativeLibraryDir, "libhorizon.so")
                    if (!lib.exists()) {
                        Toast.makeText(ctx, "Config tersimpan! Pasang libhorizon.so di jniLibs/arm64-v8a untuk masuk game.", Toast.LENGTH_LONG).show()
                    } else {
                        ctx.startActivity(Intent(ctx, android.app.NativeActivity::class.java))
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                shape = RoundedCornerShape(12.dp)
            ) { Text("PLAY 26.3", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) }
        }
    }
}
