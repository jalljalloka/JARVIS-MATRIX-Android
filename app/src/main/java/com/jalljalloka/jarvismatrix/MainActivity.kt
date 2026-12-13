package com.jalljalloka.jarvismatrix

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

private val MatrixGreen = Color(0xFF35FF75)
private val DeepGreen = Color(0xFF06351A)
private val Panel = Color(0xDD020907)
private val Muted = Color(0xFF78A88A)

enum class JarvisLanguage(val label: String, val speechTag: String, val locale: Locale) {
    ENGLISH("English", "en-GB", Locale.UK),
    SORANI("کوردی سۆرانی", "ku-IQ", Locale("ku", "IQ"))
}

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentLanguage = JarvisLanguage.ENGLISH
    private var ttsStatus by mutableStateOf("INITIALISING VOICE ENGINE")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            JarvisTheme {
                JarvisDashboard(
                    ttsStatus = ttsStatus,
                    onSpeak = { speak(it) },
                    onCommand = { command, language -> runCommand(command, language) }
                )
            }
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (!ttsReady) {
            ttsStatus = "VOICE ENGINE UNAVAILABLE"
            return
        }
        selectLanguage(JarvisLanguage.ENGLISH)
    }

    private fun selectLanguage(language: JarvisLanguage): Boolean {
        currentLanguage = language
        val engine = tts ?: return false
        val result = engine.isLanguageAvailable(language.locale)
        return if (result >= TextToSpeech.LANG_AVAILABLE) {
            engine.setLanguage(language.locale)
            if (language == JarvisLanguage.ENGLISH) {
                val britishVoice = engine.voices?.firstOrNull {
                    it.locale.language == "en" && it.locale.country == "GB"
                }
                if (britishVoice != null) engine.voice = britishVoice
            }
            ttsStatus = if (language == JarvisLanguage.ENGLISH) "BRITISH ENGLISH READY" else "SORANI VOICE AVAILABLE"
            true
        } else {
            ttsStatus = if (language == JarvisLanguage.SORANI) {
                "SORANI TTS NOT INSTALLED — PROVIDER NEEDED"
            } else "ENGLISH VOICE DATA UNAVAILABLE"
            false
        }
    }

    private fun speak(text: String) {
        if (!ttsReady) return
        if (!selectLanguage(currentLanguage)) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-${System.currentTimeMillis()}")
    }

    private fun runCommand(raw: String, language: JarvisLanguage): String {
        selectLanguage(language)
        val q = raw.lowercase(Locale.ROOT)
        val response = when {
            listOf("time", "what time", "کاتژمێر").any { q.contains(it) } -> {
                val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                if (language == JarvisLanguage.ENGLISH) "The time is $now, Sir."
                else "کاتژمێر $now ـە، بەڕێز."
            }
            listOf("date", "today", "بەروار").any { q.contains(it) } -> {
                val today = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.UK).format(Date())
                if (language == JarvisLanguage.ENGLISH) "Today is $today, Sir."
                else "ئەمڕۆ $today ـە، بەڕێز."
            }
            listOf("settings", "open settings", "ڕێکخستن").any { q.contains(it) } -> {
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                    if (language == JarvisLanguage.ENGLISH) "Opening Android Settings, Sir."
                    else "ڕێکخستنەکانی ئەندرۆید دەکەمەوە، بەڕێز."
                } catch (_: Exception) {
                    if (language == JarvisLanguage.ENGLISH) "I couldn't open Settings."
                    else "نەتوانیم ڕێکخستنەکان بکەمەوە."
                }
            }
            listOf("alarm", "set alarm", "ئاگادارکەرەوە").any { q.contains(it) } -> {
                try {
                    startActivity(Intent(AlarmClock.ACTION_SET_ALARM).apply {
                        putExtra(AlarmClock.EXTRA_MESSAGE, "JARVIS reminder")
                        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    })
                    if (language == JarvisLanguage.ENGLISH) "Opening the alarm screen so you can choose the time, Sir."
                    else "شاشەی ئاگادارکەرەوە دەکەمەوە بۆ دیاریکردنی کات، بەڕێز."
                } catch (_: ActivityNotFoundException) {
                    if (language == JarvisLanguage.ENGLISH) "No compatible alarm app was found."
                    else "هیچ ئەپێکی گونجاوی ئاگادارکەرەوەم نەدۆزییەوە."
                }
            }
            else -> if (language == JarvisLanguage.ENGLISH) {
                "I heard you, Sir. This command is not connected yet. Add an approved action to the command router."
            } else {
                "گوێم لێتە، بەڕێز. ئەم فەرمانە هێشتا پەیوەست نەکراوە."
            }
        }
        if (selectLanguage(language)) speak(response)
        return response
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MatrixGreen,
            background = Color.Black,
            surface = Panel,
            onPrimary = Color.Black,
            onBackground = MatrixGreen,
            onSurface = MatrixGreen
        ),
        content = content
    )
}

@Composable
private fun JarvisDashboard(
    ttsStatus: String,
    onSpeak: (String) -> Unit,
    onCommand: (String, JarvisLanguage) -> String
) {
    val context = LocalContext.current
    var language by remember { mutableStateOf(JarvisLanguage.ENGLISH) }
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("AWAITING YOUR COMMAND") }
    var transcript by remember { mutableStateOf(listOf("JARVIS > Good day, Sir. Systems are standing by.")) }
    var listening by remember { mutableStateOf(false) }
    var speechError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecognition(
            context,
            language,
            onResult = { heard ->
                transcript = transcript + "YOU > $heard"
                val answer = onCommand(heard, language)
                transcript = transcript + "JARVIS > $answer"
                status = "AWAITING YOUR COMMAND"
            },
            onError = { error ->
                speechError = error
                status = "VOICE INPUT ERROR"
                listening = false
            },
            onStarted = { listening = true; status = "LISTENING..." }
        ) else {
            speechError = "Microphone permission is required for voice input."
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF010503))) {
        MatrixRain(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("J.A.R.V.I.S.", fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, color = MatrixGreen)
                    Text("MATRIX PERSONAL AI", fontSize = 9.sp, letterSpacing = 2.sp, color = Muted)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("● SYSTEM ONLINE", fontSize = 10.sp, color = MatrixGreen)
                    Text(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()), fontSize = 11.sp, color = Muted)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusTile("CORE", "ONLINE", Modifier.weight(1f))
                StatusTile("VOICE", if (listening) "LISTENING" else "READY", Modifier.weight(1f))
                StatusTile("LANGUAGE", if (language == JarvisLanguage.ENGLISH) "EN-GB" else "KU-IQ", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Reactor(listening)
            Text(if (listening) "LISTENING FOR YOUR COMMAND" else status, color = MatrixGreen, fontSize = 11.sp, letterSpacing = 2.sp)
            Text("“Yes, Sir. How may I assist you?”", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JarvisButton("🎙  SPEAK", Modifier.weight(1f), enabled = !listening) {
                    speechError = null
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        startRecognition(
                            context, language,
                            onResult = { heard ->
                                transcript = transcript + "YOU > $heard"
                                val answer = onCommand(heard, language)
                                transcript = transcript + "JARVIS > $answer"
                                status = "AWAITING YOUR COMMAND"
                                listening = false
                            },
                            onError = { speechError = it; listening = false; status = "VOICE INPUT ERROR" },
                            onStarted = { listening = true; status = "LISTENING..." }
                        )
                    } else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                JarvisButton("STOP", Modifier.weight(.65f), enabled = listening) {
                    listening = false
                    status = "AWAITING YOUR COMMAND"
                }
            }
            Spacer(Modifier.height(12.dp))
            PanelCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LANGUAGE / زمان", fontSize = 10.sp, letterSpacing = 1.sp, color = Muted)
                    TextButton(onClick = {
                        language = if (language == JarvisLanguage.ENGLISH) JarvisLanguage.SORANI else JarvisLanguage.ENGLISH
                        val label = if (language == JarvisLanguage.ENGLISH) "English selected" else "کوردی سۆرانی هەڵبژێردرا"
                        transcript = transcript + "JARVIS > $label"
                    }) {
                        Text(if (language == JarvisLanguage.ENGLISH) "ENGLISH ▾" else "کوردی ▾", color = MatrixGreen)
                    }
                }
                Text("VOICE ENGINE: $ttsStatus", fontSize = 9.sp, color = Muted)
            }
            Spacer(Modifier.height(10.dp))
            PanelCard(Modifier.weight(1f).fillMaxWidth()) {
                Text("COMMUNICATION TERMINAL", fontSize = 10.sp, letterSpacing = 1.5.sp, color = Muted)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true) {
                    items(transcript.asReversed()) { line ->
                        Text(line, color = if (line.startsWith("YOU")) Color(0xFFB5FFD0) else MatrixGreen, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f).background(Color(0xFF07130C), RoundedCornerShape(8.dp)).padding(12.dp),
                        textStyle = TextStyle(color = MatrixGreen, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                        singleLine = true,
                        decorationBox = { inner ->
                            if (input.isEmpty()) Text(if (language == JarvisLanguage.ENGLISH) "Type a command, Sir..." else "فەرمانێک بنووسە، بەڕێز...", color = Muted, fontSize = 11.sp)
                            inner()
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    JarvisButton("SEND", Modifier) {
                        if (input.isNotBlank()) {
                            val command = input.trim()
                            transcript = transcript + "YOU > $command"
                            val answer = onCommand(command, language)
                            transcript = transcript + "JARVIS > $answer"
                            input = ""
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickAction("TIME", Modifier.weight(1f)) {
                    val answer = onCommand(if (language == JarvisLanguage.ENGLISH) "time" else "کاتژمێر", language)
                    transcript = transcript + "JARVIS > $answer"
                }
                QuickAction("SETTINGS", Modifier.weight(1f)) {
                    val answer = onCommand(if (language == JarvisLanguage.ENGLISH) "open settings" else "ڕێکخستن", language)
                    transcript = transcript + "JARVIS > $answer"
                }
                QuickAction("ALARM", Modifier.weight(1f)) {
                    val answer = onCommand(if (language == JarvisLanguage.ENGLISH) "set alarm" else "ئاگادارکەرەوە", language)
                    transcript = transcript + "JARVIS > $answer"
                }
            }
            speechError?.let {
                Text(it, color = Color(0xFFFF8585), fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))
            }
            Text("JARVIS MATRIX • ANDROID 16 • PROTOTYPE 0.1", color = Color(0xFF39744B), fontSize = 8.sp, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

@Composable
private fun MatrixRain(modifier: Modifier = Modifier) {
    val symbols = remember { List(120) { Random.nextInt(0x30A0, 0x30FF).toChar().toString() } }
    val transition = rememberInfiniteTransition(label = "matrix")
    val progress by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000), RepeatMode.Restart),
        label = "rain"
    )
    Canvas(modifier) {
        val colWidth = 17.dp.toPx()
        val columns = (size.width / colWidth).toInt().coerceAtLeast(1)
        for (col in 0 until columns) {
            val offset = (col * 37 % 100) / 100f
            val head = ((progress + offset) % 1.25f) * (size.height + 100f)
            for (trail in 0..9) {
                val y = head - trail * 18.dp.toPx()
                if (y in 0f..size.height) {
                    drawContext.canvas.nativeCanvas.drawText(
                        symbols[(col * 11 + trail) % symbols.size],
                        col * colWidth, y,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.argb((180 - trail * 15).coerceAtLeast(15), 0, 255, 85)
                            textSize = 12.dp.toPx()
                            typeface = android.graphics.Typeface.MONOSPACE
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun Reactor(active: Boolean) {
    val pulse by rememberInfiniteTransition(label = "reactor").animateFloat(
        0.88f, 1.06f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pulse"
    )
    Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(MatrixGreen.copy(alpha = .12f), radius = size.minDimension * .47f * pulse)
            drawCircle(MatrixGreen.copy(alpha = .65f), radius = size.minDimension * .45f, style = Stroke(1.5.dp.toPx()))
            drawCircle(MatrixGreen.copy(alpha = .45f), radius = size.minDimension * .36f, style = Stroke(1.dp.toPx()))
            drawCircle(MatrixGreen.copy(alpha = .7f), radius = size.minDimension * .27f, style = Stroke(2.dp.toPx()))
            for (i in 0..35) {
                val angle = Math.toRadians(i * 10.0)
                val r1 = size.minDimension * .39f
                val r2 = if (i % 3 == 0) size.minDimension * .47f else size.minDimension * .43f
                drawLine(MatrixGreen.copy(alpha = .7f), Offset(size.width/2 + kotlin.math.cos(angle).toFloat()*r1, size.height/2 + kotlin.math.sin(angle).toFloat()*r1), Offset(size.width/2 + kotlin.math.cos(angle).toFloat()*r2, size.height/2 + kotlin.math.sin(angle).toFloat()*r2), 1.dp.toPx())
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (active) "◉" else "J", color = MatrixGreen, fontSize = 48.sp, fontWeight = FontWeight.Light)
            Text("JARVIS CORE", color = MatrixGreen, fontSize = 9.sp, letterSpacing = 2.sp)
        }
    }
}

@Composable
private fun StatusTile(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.border(1.dp, DeepGreen, RoundedCornerShape(10.dp)).background(Panel, RoundedCornerShape(10.dp)).padding(10.dp)) {
        Text(title, color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
        Text(value, color = MatrixGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PanelCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Panel).border(1.dp, DeepGreen, RoundedCornerShape(12.dp)).padding(12.dp), content = content)
}

@Composable
private fun JarvisButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.height(44.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF07371B), contentColor = MatrixGreen, disabledContainerColor = Color(0xFF101A13), disabledContentColor = Muted),
        shape = RoundedCornerShape(9.dp),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) { Text(text, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun QuickAction(label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.height(40.dp), border = androidx.compose.foundation.BorderStroke(1.dp, DeepGreen), colors = ButtonDefaults.outlinedButtonColors(contentColor = MatrixGreen), contentPadding = PaddingValues(4.dp)) {
        Text(label, fontSize = 9.sp, letterSpacing = 1.sp)
    }
}

private fun startRecognition(
    context: android.content.Context,
    language: JarvisLanguage,
    onResult: (String) -> Unit,
    onError: (String) -> Unit,
    onStarted: () -> Unit
) {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        onError("No speech recognition service is available on this device.")
        return
    }
    val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = onStarted()
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onError(error: Int) {
            recognizer.destroy()
            onError("Speech recognition failed (code $error). Check language support and microphone permission.")
        }
        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            recognizer.destroy()
            if (text.isNullOrBlank()) onError("No speech was recognised.") else onResult(text)
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    })
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechTag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.speechTag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        putExtra(RecognizerIntent.EXTRA_PROMPT, if (language == JarvisLanguage.ENGLISH) "Speak to JARVIS" else "قسە لەگەڵ JARVIS بکە")
    }
    try {
        recognizer.startListening(intent)
    } catch (e: Exception) {
        recognizer.destroy()
        onError("Could not start speech recognition: ${e.message ?: "unknown error"}")
    }
}
