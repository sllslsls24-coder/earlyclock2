package com.example.earlyclock

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF6750A4))) {
            AlarmHome(
                onSave = { alarms ->
                    // 이전 예약을 모두 취소한 뒤 저장된 알람만 다시 예약해 삭제/끄기 상태가 남지 않게 함
                    AlarmStore.getAlarms(this).forEach { AlarmScheduler.cancel(this, it.id) }
                    AlarmStore.saveAlarms(this, alarms)
                    AlarmScheduler.scheduleAll(this)
                },
                onPermissions = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val am = getSystemService(ALARM_SERVICE) as AlarmManager
                        if (!am.canScheduleExactAlarms()) {
                            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                        }
                    }
                    if (Build.VERSION.SDK_INT >= 33) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            )
        } }
    }
}

@Composable
fun AlarmHome(onSave: (List<AlarmItem>) -> Unit, onPermissions: () -> Unit) {
    var alarms by remember { mutableStateOf(emptyList<AlarmItem>()) }
    var offset by remember { mutableIntStateOf(AlarmStore.randomOffset(AppContextHolder.context!!)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hour by remember { mutableStateOf("7") }
    var minute by remember { mutableStateOf("00") }
    var days by remember { mutableStateOf(setOf(2,3,4,5,6)) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        alarms = AlarmStore.getAlarms(AppContextHolder.context!!)
        while (true) {
            now = System.currentTimeMillis()
            offset = AlarmStore.randomOffset(AppContextHolder.context!!)
            delay(1000)
        }
    }
    val shown = SimpleDateFormat("a h:mm:ss", Locale.KOREA).format(Date(now + offset * 60_000L))
    val context = AppContextHolder.context!!

    Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color(0xFFF7F4FC)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("지각 방지 알람", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("매일 달라지는 가상 시계로 여유 있게 준비해요.", color = androidx.compose.ui.graphics.Color.Gray)
                Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFF30264A))) {
                    Column(Modifier.fillMaxWidth().padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("현재 시간", color = androidx.compose.ui.graphics.Color(0xFFDCD4EF))
                        Text(shown, color = androidx.compose.ui.graphics.Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                        Text("오늘의 가상 시간은 비공개로 무작위 설정됩니다.", color = androidx.compose.ui.graphics.Color(0xFFDCD4EF), fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("알람 추가", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(hour, { hour = it.filter(Char::isDigit).take(2) }, label = { Text("시") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            OutlinedTextField(minute, { minute = it.filter(Char::isDigit).take(2) }, label = { Text("분") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        }
                        Text("반복 요일", fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("일","월","화","수","목","금","토").forEachIndexed { index, label ->
                                val day = index + 1
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Checkbox(checked = day in days, onCheckedChange = { checked ->
                                        days = if (checked) days + day else days - day
                                    })
                                    Text(label, fontSize = 11.sp)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { days = setOf(2,3,4,5,6) }) { Text("평일") }
                            TextButton(onClick = { days = setOf(1,7) }) { Text("주말") }
                            TextButton(onClick = { days = setOf(1,2,3,4,5,6,7) }) { Text("매일") }
                        }
                        Button(onClick = {
                            val h = hour.toIntOrNull()
                            val m = minute.toIntOrNull()
                            if (h == null || h !in 0..23 || m == null || m !in 0..59 || days.isEmpty()) {
                                status = "시간과 반복 요일을 확인해 주세요."
                            } else {
                                val nextId = (alarms.maxOfOrNull { it.id } ?: 0) + 1
                                val updated = alarms + AlarmItem(nextId, h, m, true, days)
                                alarms = updated
                                onSave(updated)
                                status = "알람을 저장했어요."
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("알람 추가하기") }
                        OutlinedButton(onClick = onPermissions, modifier = Modifier.fillMaxWidth()) { Text("알림·정확한 알람 권한 확인") }
                        if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item { Text("저장된 알람", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            if (alarms.isEmpty()) item { Text("아직 등록된 알람이 없어요.", color = androidx.compose.ui.graphics.Color.Gray) }
            items(alarms, key = { it.id }) { alarm ->
                Card {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(String.format(Locale.KOREA, "%02d:%02d", alarm.hour, alarm.minute), fontSize = 25.sp, fontWeight = FontWeight.Bold)
                            Text(daysLabel(alarm.days), color = androidx.compose.ui.graphics.Color.Gray, fontSize = 12.sp)
                        }
                        Switch(checked = alarm.enabled, onCheckedChange = { enabled ->
                            val updated = alarms.map { if (it.id == alarm.id) it.copy(enabled = enabled) else it }
                            alarms = updated
                            onSave(updated)
                        })
                        IconButton(onClick = {
                            val updated = alarms.filterNot { it.id == alarm.id }
                            alarms = updated
                            onSave(updated)
                        }) { Text("삭제") }
                    }
                }
            }
            item {
                Text("앱 안의 시계만 앞당겨 표시합니다. 휴대폰 상단 시계나 다른 앱의 시간은 변경되지 않습니다.", color = androidx.compose.ui.graphics.Color.Gray, fontSize = 11.sp)
                Text("재부팅 후 저장된 알람은 자동으로 다시 예약됩니다.", color = androidx.compose.ui.graphics.Color.Gray, fontSize = 11.sp)
            }
        }
    }
}

private fun daysLabel(days: Set<Int>): String {
    val names = listOf("일","월","화","수","목","금","토")
    if (days.size == 7) return "매일"
    return names.filterIndexed { i, _ -> i + 1 in days }.joinToString(" · ")
}

// Compose 함수에서 application context를 안정적으로 사용하기 위한 간단한 holder
object AppContextHolder {
    var context: android.content.Context? = null
}
