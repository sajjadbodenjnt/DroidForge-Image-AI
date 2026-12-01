package com.droidforge.imageai

import android.net.Uri
import android.app.DownloadManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContent { ImageAiScreen() }
 }
}

@Composable
private fun ImageAiScreen() {
 var prompt by remember { mutableStateOf("") }
 var style by remember { mutableStateOf("Cinematic") }
 var svg by remember { mutableStateOf<String?>(null) }
 var status by remember { mutableStateOf("আপনার বর্ণনা লিখে Generate চাপুন") }
 val context = LocalContext.current
 var downloadId by remember { mutableLongStateOf(0L) }
 var modelProgress by remember { mutableIntStateOf(0) }
 var modelDownloaded by remember { mutableStateOf(ModelManager.isDownloaded(context)) }
 var modelDownloading by remember { mutableStateOf(false) }
 var modelLoaded by remember { mutableStateOf(false) }
 var modelLoading by remember { mutableStateOf(false) }
 val scope = rememberCoroutineScope()

 LaunchedEffect(downloadId) {
  if (downloadId != 0L) {
   modelDownloading = true
   while (true) {
    val progress = ModelManager.query(context, downloadId)
    if (progress == null) {
     modelDownloading = false
     status = "ডাউনলোডের অবস্থা পাওয়া যায়নি"
     break
    }
    modelProgress = progress.percent
    when (progress.status) {
     DownloadManager.STATUS_SUCCESSFUL -> {
      modelDownloaded = ModelManager.isDownloaded(context)
      modelDownloading = false
      status = if (modelDownloaded) "Qwen model ডাউনলোড সম্পন্ন" else "Model file অসম্পূর্ণ"
      break
     }
     DownloadManager.STATUS_FAILED -> {
      modelDownloading = false
      status = "Model download failed (code " + progress.reason + ")"
      break
     }
     else -> delay(1000)
    }
   }
  }
 }
 val svgSaveLauncher = rememberLauncherForActivityResult(
  ActivityResultContracts.CreateDocument("image/svg+xml")
 ) { uri: Uri? ->
  if (uri != null && svg != null) saveFile(context, uri, statusSetter = { status = it }) {
   it.write(svg!!.toByteArray())
  }
 }
 val pngSaveLauncher = rememberLauncherForActivityResult(
  ActivityResultContracts.CreateDocument("image/png")
 ) { uri: Uri? ->
  if (uri != null && svg != null) saveFile(context, uri, statusSetter = { status = it }) {
   ImageExporter.writePng(svg!!, it)
  }
 }
 val webpSaveLauncher = rememberLauncherForActivityResult(
  ActivityResultContracts.CreateDocument("image/webp")
 ) { uri: Uri? ->
  if (uri != null && svg != null) saveFile(context, uri, statusSetter = { status = it }) {
   ImageExporter.writeWebp(svg!!, it)
  }
 }
 MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF9B8CFF))) {
  Scaffold(containerColor = Color(0xFF0B0D16)) { padding ->
   Column(
    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
   ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
     Image(
      painter = painterResource(id = R.drawable.ic_droidforge_logo),
      contentDescription = "DroidForge Image AI logo",
      modifier = Modifier.size(64.dp)
     )
     Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text("DROIDFORGE", color = Color(0xFFB7AEFF), style = MaterialTheme.typography.titleMedium)
      Text("IMAGE AI", color = Color.White, style = MaterialTheme.typography.headlineLarge)
      Text("Offline creative studio", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
     }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF171A28))) {
     Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("OFFLINE AI MODEL", color = Color(0xFF9B8CFF), style = MaterialTheme.typography.labelLarge)
      Text("Qwen2.5-Coder-1.5B-Instruct · Q4_K_M", color = Color.White)
      Text("Model size: প্রায় 1.12 GB", color = Color.LightGray)
      when {
       modelDownloaded && modelLoaded -> Text("Qwen model loaded · Offline AI ready", color = Color(0xFF9BE0B0))
      modelDownloaded && modelLoading -> {
       LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
       Text("ফোনের RAM-এ Qwen model লোড হচ্ছে…", color = Color.LightGray)
      }
      modelDownloaded -> Button(onClick = {
       modelLoading = true
       scope.launch(Dispatchers.IO) {
        val result = runCatching { NativeLlama.loadModel(ModelManager.modelFile(context).absolutePath) }
        withContext(Dispatchers.Main) {
         modelLoading = false
         modelLoaded = result.getOrDefault(false)
         status = if (modelLoaded) "Qwen offline inference engine চালু হয়েছে" else "Model load ব্যর্থ: RAM/ফাইল/Native build পরীক্ষা করুন"
        }
       }
      }, modifier = Modifier.fillMaxWidth()) { Text("Load AI Model") }
       modelDownloading -> {
        LinearProgressIndicator(progress = { modelProgress / 100f }, modifier = Modifier.fillMaxWidth())
        Text("Downloading: $modelProgress%", color = Color.LightGray)
       }
       else -> Button(onClick = {
        runCatching {
         downloadId = ModelManager.startDownload(context)
         status = "Qwen model download শুরু হয়েছে"
        }.onFailure { status = "ডাউনলোড শুরু করা যায়নি: " + it.message }
       }, modifier = Modifier.fillMaxWidth()) { Text("Download Qwen Model") }
      }
      Text("প্রথমবার ডাউনলোডের জন্য ইন্টারনেট লাগবে; ফাইলটি ডাউনলোডের পরে ফোনে থাকবে।", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
     }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF171A28))) {
     Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("আপনি কী ছবি তৈরি করতে চান?", color = Color.White)
      OutlinedTextField(
       value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(),
       minLines = 3, placeholder = { Text("যেমন: পাহাড়ের পেছনে সূর্যাস্ত, সামনে একটি ছোট ঘর...") }
      )
      Text("শৈলী", color = Color.LightGray)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
       listOf("Cinematic", "Minimal", "Fantasy").forEach { item ->
        FilterChip(selected = style == item, onClick = { style = item }, label = { Text(item) })
       }
      }
      Button(onClick = {
       if (prompt.isBlank()) status = "আগে ছবির বর্ণনা লিখুন"
       else if (modelLoaded) {
        status = "Qwen AI SVG তৈরি করছে…"
        val request = "Style: $style. Description: $prompt"
        scope.launch(Dispatchers.IO) {
         val result = runCatching { NativeLlama.generateSvg(request) }
         withContext(Dispatchers.Main) {
          val generated = result.getOrDefault("")
          if (isSafeGeneratedSvg(generated)) {
           svg = generated
           status = "Qwen offline AI দিয়ে SVG তৈরি হয়েছে"
          } else {
           status = "AI output নিরাপদ/সঠিক SVG নয়; আবার চেষ্টা করুন অথবা template mode ব্যবহার করুন"
          }
         }
        }
       } else {
        svg = OfflineVectorEngine.generate(prompt, style)
        status = "Template mode: offline vector illustration তৈরি হয়েছে (AI model load করা নেই)"
       }
      }, modifier = Modifier.fillMaxWidth()) { Text(if (modelLoaded) "✦ Generate with Qwen AI" else "✦ Generate Vector") }
     }
    }
    Text("PREVIEW", color = Color(0xFF9B8CFF))
    Card(Modifier.fillMaxWidth().height(280.dp),
     colors = CardDefaults.cardColors(containerColor = Color(0xFF171A28))) {
     if (svg == null) {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
       Text("আপনার তৈরি ছবি এখানে দেখা যাবে", color = Color.Gray)
      }
     } else {
      AndroidView(
       modifier = Modifier.fillMaxSize(),
       factory = { ctx -> WebView(ctx).apply {
        settings.javaScriptEnabled = false
        webViewClient = WebViewClient()
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
       } },
       update = { it.loadDataWithBaseURL(null, svg!!, "image/svg+xml", "UTF-8", null) }
      )
     }
    }
    Text("EXPORT", color = Color(0xFF9B8CFF))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
     Button(onClick = { svgSaveLauncher.launch("droidforge-artwork.svg") }, enabled = svg != null) { Text("SVG") }
     OutlinedButton(onClick = { pngSaveLauncher.launch("droidforge-artwork.png") }, enabled = svg != null) { Text("PNG") }
     OutlinedButton(onClick = { webpSaveLauncher.launch("droidforge-artwork.webp") }, enabled = svg != null) { Text("WebP") }
    }
    OutlinedButton(onClick = { svg = null; status = "Preview মুছে ফেলা হয়েছে" }, enabled = svg != null) { Text("Clear Preview") }
    Text(status, color = Color(0xFFB9B6D2))
    Text(
     "Qwen model loaded থাকলে llama.cpp native engine দিয়ে SVG code generation চেষ্টা করে। Model download করলেই হবে না—প্রথমে Load AI Model চাপুন। Model ছাড়া Generate Vector template mode ব্যবহার করে। এটি diffusion/photo-realistic generator নয়; Qwen একটি code model, তাই ফলাফল vector SVG.",
     color = Color.Gray, style = MaterialTheme.typography.bodySmall
    )
   }
  }
 }
}

 
private fun saveFile(
 context: android.content.Context,
 uri: Uri,
 statusSetter: (String) -> Unit,
 writer: (java.io.OutputStream) -> Unit
) {
 runCatching {
  context.contentResolver.openOutputStream(uri)?.use(writer) ?: error("ফাইল লেখা যায়নি")
  statusSetter("ফাইল সফলভাবে সংরক্ষণ হয়েছে")
 }.onFailure { statusSetter("সংরক্ষণ ব্যর্থ: " + it.message) }
}

private object OfflineVectorEngine {
 fun generate(prompt: String, style: String): String {
  val p = prompt.lowercase()
  val night = p.contains("night") || p.contains("রাত") || p.contains("চাঁদ")
  val flower = p.contains("flower") || p.contains("ফুল") || p.contains("গোলাপ")
  val city = p.contains("city") || p.contains("শহর") || p.contains("building") || p.contains("বিল্ডিং")
  val robot = p.contains("robot") || p.contains("রোবট")
  val background = if (night) "#101735" else if (style == "Minimal") "#F2EBDD" else "#F6B978"
  val art = when {
   flower -> """
    <path d="M512 850 Q490 650 520 430" stroke="#2F7953" stroke-width="25" fill="none"/>
    <path d="M510 680 Q340 530 285 630 Q390 740 510 680Z" fill="#4E9B69"/>
    <g transform="translate(520 380)">
    <ellipse rx="72" ry="155" cy="-105" fill="#E84D75"/>
    <ellipse rx="72" ry="155" cy="105" fill="#F06B8C"/>
    <ellipse rx="155" ry="72" cx="-105" fill="#F45C82"/>
    <ellipse rx="155" ry="72" cx="105" fill="#D93E6C"/>
    <circle r="78" fill="#F7C64B"/></g>
   """
   city -> """
    <circle cx="790" cy="210" r="92" fill="#FFD27C"/>
    <path d="M0 820V450H150V820 M170 820V330H340V820 M365 820V500H510V820 M540 820V270H730V820 M760 820V400H900V820 M920 820V520H1024V820" fill="#33435D"/>
    <path d="M0 820H1024V1024H0Z" fill="#202D43"/>
   """
   robot -> """
    <circle cx="512" cy="420" r="270" fill="#A7B7FF" opacity=".22"/>
    <rect x="330" y="300" width="364" height="390" rx="92" fill="#D9E2F2" stroke="#6677A8" stroke-width="18"/>
    <rect x="385" y="390" width="255" height="145" rx="54" fill="#202D4C"/>
    <circle cx="455" cy="460" r="24" fill="#79F4E3"/><circle cx="570" cy="460" r="24" fill="#79F4E3"/>
    <path d="M465 590 Q512 630 560 590" fill="none" stroke="#6677A8" stroke-width="16"/>
    <path d="M420 690V820 M605 690V820" stroke="#AAB9D6" stroke-width="70" stroke-linecap="round"/>
   """
   else -> """
    <circle cx="760" cy="270" r="112" fill="#FFD27C"/>
    <path d="M0 650 L180 380 330 600 520 320 760 650 900 430 1024 590 V1024 H0Z" fill="#6B718C"/>
    <path d="M0 720 L240 500 420 710 660 460 1024 740 V1024 H0Z" fill="#384D63"/>
    <path d="M0 790 Q250 650 500 790 T1024 760 V1024 H0Z" fill="#244E4A"/>
    <path d="M0 870 Q250 760 520 870 T1024 850 V1024 H0Z" fill="#173C39"/>
   """
  }
  val title = prompt.take(60).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
  val stars = if (night) (0..24).joinToString("") { i ->
   val x = 90 + (i * 137 % 840)
   val y = 80 + (i * 71 % 420)
   "<circle cx=\"$x\" cy=\"$y\" r=\"3\" fill=\"white\"/>"
  } else ""
  val titleColor = if (night) "#FFFFFF" else "#302B3D"
  return """
   <svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">
   <defs><linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
   <stop stop-color="$background"/><stop offset="1" stop-color="#F7C98B"/></linearGradient></defs>
   <rect width="1024" height="1024" fill="url(#sky)"/>$stars $art
   <rect x="38" y="38" width="948" height="948" rx="34" fill="none" stroke="#FFFFFF" stroke-opacity=".5" stroke-width="3"/>
   <text x="512" y="960" text-anchor="middle" font-family="sans-serif" font-size="26" fill="$titleColor">$title</text>
   </svg>
  """.trimIndent()
 }
}


private fun isSafeGeneratedSvg(source: String): Boolean {
 if (!source.trimStart().startsWith("<svg", ignoreCase = true)) return false
 if (!source.contains("</svg>", ignoreCase = true)) return false
 val blocked = listOf(
  "<script", "<foreignObject", "javascript:", "onload=", "onclick=",
  "onerror=", "onmouseover=", "http://", "https://", "file://"
 )
 val lower = source.lowercase()
 return blocked.none { lower.contains(it.lowercase()) } &&
  source.length in 80..500_000
}
