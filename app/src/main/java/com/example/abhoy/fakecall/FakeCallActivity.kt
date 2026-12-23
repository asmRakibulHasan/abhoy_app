package com.example.abhoy.fakecall

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.R
import com.example.abhoy.ui.theme.AbhoyTheme
import kotlinx.coroutines.delay

private val Background = Color(0xFF14202B)
private val Decline = Color(0xFFD93025)
private val Answer = Color(0xFF1E8E3E)

/** The call screen. It must not look like Abhoy, because someone may be watching. */
class FakeCallActivity : AppCompatActivity() {
    private val fakeCall get() = (application as AbhoyApplication).fakeCall

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        handle(intent)
        setContent {
            AbhoyTheme(darkTheme = true) {
                val call by fakeCall.call.collectAsStateWithLifecycle()
                val current = call
                if (current == null) {
                    LaunchedEffect(Unit) { finishAndRemoveTask() }
                } else {
                    CallScreen(current, onAnswer = fakeCall::answer, onEnd = fakeCall::end)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        if (intent.action == ACTION_ANSWER) fakeCall.answer()
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        const val ACTION_ANSWER = "answer"
    }
}

@Composable
private fun CallScreen(call: FakeCall, onAnswer: () -> Unit, onEnd: () -> Unit) {
    val answered = call.phase == FakeCall.Phase.Answered
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(call) {
        while (true) {
            now = System.currentTimeMillis()
            // An unanswered call stops by itself, like a real one.
            if (!answered && now - call.sinceMillis > RING_MILLIS) onEnd()
            delay(500)
        }
    }
    // A real call does not end with the back button.
    BackHandler {}

    Surface(color = Background, contentColor = Color.White, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.safeDrawingPadding().padding(horizontal = 32.dp, vertical = 48.dp)
        ) {
            Text(
                if (answered) {
                    DateUtils.formatElapsedTime((now - call.sinceMillis).coerceAtLeast(0) / 1000)
                } else {
                    stringResource(R.string.incoming_call)
                },
                fontSize = 18.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
            Text(call.name, fontSize = 38.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
            Spacer(Modifier.weight(1f))
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f), contentColor = Color.White) {
                Icon(painterResource(R.drawable.ic_profile), null, Modifier.padding(32.dp).size(88.dp))
            }
            Spacer(Modifier.weight(1f))
            Row(
                horizontalArrangement = if (answered) Arrangement.Center else Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                CallButton(if (answered) R.string.end_call else R.string.decline, Decline, hangUp = true, onEnd)
                if (!answered) CallButton(R.string.answer, Answer, hangUp = false, onAnswer)
            }
        }
    }
}

@Composable
private fun CallButton(@StringRes label: Int, color: Color, hangUp: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val name = stringResource(label)
        Surface(onClick = onClick, shape = CircleShape, color = color, contentColor = Color.White, modifier = Modifier.size(76.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_handset), name, Modifier.size(34.dp).rotate(if (hangUp) 135f else 0f))
            }
        }
        Text(name)
    }
}
