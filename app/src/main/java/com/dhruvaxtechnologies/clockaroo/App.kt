package com.dhruvaxtechnologies.clockaroo

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Saves the details of any crash so the next launch can show and share them. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val report = "Clockaroo ${BuildInfo.VERSION} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · " +
                    "${Build.MANUFACTURER} ${Build.MODEL}\n\n" + Log.getStackTraceString(error)
                getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE).edit().putString("report", report).commit()
            }
            previous?.uncaughtException(thread, error)
        }
    }

    companion object {
        const val CRASH_PREFS = "clockaroo_crash"
    }
}

object BuildInfo {
    const val VERSION = "2.2"
}

@Composable
fun CrashScreen(report: String, onShare: () -> Unit, onContinue: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF2B2250))
            .safeDrawingPadding()
            .padding(16.dp),
    ) {
        Text("😟 The app closed unexpectedly last time", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(6.dp))
        Text("Please share these details with the developer so it can be fixed.", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("📤 Share details", onShare, height = 48.dp, fontSize = 16)
            PillButton("▶ Continue", onContinue, colors = listOf(Color(0xFF00A884), Mint), height = 48.dp, fontSize = 16)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            report,
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black.copy(alpha = 0.35f))
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(10.dp),
            color = Color(0xFF7CFFCB), fontFamily = FontFamily.Monospace, fontSize = 11.sp,
        )
    }
}

fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, "Clockaroo crash details")
        .putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share crash details").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
