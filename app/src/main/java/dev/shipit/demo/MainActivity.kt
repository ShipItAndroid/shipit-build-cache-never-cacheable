package dev.shipit.demo

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Properties

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    DemoScreen()
                }
            }
        }
    }
}

/**
 * Reads the file that the flavor's Gradle task generated and AGP
 * packaged into the APK's assets.
 */
fun Context.readBuildInfo(): List<Pair<String, String>> {
    val properties = Properties()
    assets.open("build_info.properties").use { stream ->
        properties.load(stream)
    }
    return properties
        .stringPropertyNames()
        .sorted()
        .map { key -> key to properties.getProperty(key) }
}

@Composable
fun DemoScreen() {
    var showVerdict by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = "Build cache demo (${Variant.LABEL})",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Task class: ${Variant.TASK_CLASS}",
            fontSize = 22.sp,
        )
        if (showVerdict) {
            VerdictCard()
            Button(onClick = { showVerdict = false }) {
                Text("Back to build info", fontSize = 22.sp)
            }
        } else {
            BuildInfoCard()
            Button(onClick = { showVerdict = true }) {
                Text(Variant.VERDICT_BUTTON, fontSize = 22.sp)
            }
        }
    }
}

@Composable
fun BuildInfoCard() {
    val context = LocalContext.current
    val entries = remember { context.readBuildInfo() }
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "build_info.properties",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            for ((key, value) in entries) {
                Column {
                    Text(text = key, fontSize = 20.sp)
                    Text(
                        text = value,
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
fun VerdictCard() {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = Variant.VERDICT_TITLE,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            for ((index, reason) in Variant.reasons.withIndex()) {
                Text(
                    text = "${index + 1}. $reason",
                    fontSize = 22.sp,
                )
            }
        }
    }
}
