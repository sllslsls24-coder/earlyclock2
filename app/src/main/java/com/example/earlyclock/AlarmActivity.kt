package com.example.earlyclock

import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

class AlarmActivity : ComponentActivity() {
    private var ringtone: Ringtone? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        try {
            ringtone = RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            ringtone?.play()
        } catch (_: Exception) {}
        setContent {
            MaterialTheme {
                var a by remember { mutableIntStateOf(Random.nextInt(12, 49)) }
                var b by remember { mutableIntStateOf(Random.nextInt(2, 9)) }
                var answer by remember { mutableStateOf("") }
                var error by remember { mutableStateOf(false) }
                val correct = a + b
                Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color(0xFF30264A)) {
                    Column(
                        Modifier.fillMaxSize().padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("좋은 아침이에요!", color = androidx.compose.ui.graphics.Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Text("알람을 끄려면 간단한 문제를 풀어주세요.", color = androidx.compose.ui.graphics.Color(0xFFDCD4EF), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(36.dp))
                        Text("$a + $b = ?", color = androidx.compose.ui.graphics.Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = answer, onValueChange = { answer = it.filter(Char::isDigit).take(3); error = false },
                            label = { Text("정답 입력") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        if (error) Text("정답이 아니에요. 다시 풀어보세요.", color = androidx.compose.ui.graphics.Color(0xFFFFB4AB))
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = {
                            if (answer.toIntOrNull() == correct) {
                                ringtone?.stop()
                                finish()
                            } else {
                                error = true
                                answer = ""
                                a = Random.nextInt(12, 49)
                                b = Random.nextInt(2, 9)
                            }
                        }, shape = RoundedCornerShape(18.dp)) {
                            Text("정답 확인", modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        ringtone?.stop()
        super.onDestroy()
    }
}
