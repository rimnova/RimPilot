package com.rimnova.rimpilot.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.rimnova.rimpilot.rimPilot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onSettings: () -> Unit) {
    val context = LocalContext.current
    val app = context.rimPilot
    val agent = app.agent
    val messages by agent.messages.collectAsState()
    val busy by agent.busy.collectAsState()
    val error by agent.error.collectAsState()
    val pending by agent.pending.collectAsState()
    val hasKey by app.prefs.hasApiKey.collectAsState()
    val accepted by app.prefs.disclosureAccepted.collectAsState()
    val accessibility by app.accessibilityEnabled.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    if (pending != null) {
        val request = pending!!
        AlertDialog(
            onDismissRequest = { agent.decidePending(false) },
            title = { Text("تأیید دسترسی") },
            text = { Text(request.summary) },
            confirmButton = { Button(onClick = { agent.decidePending(true) }) { Text("تأیید می‌کنم") } },
            dismissButton = { TextButton(onClick = { agent.decidePending(false) }) { Text("لغو") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("RimPilot", fontWeight = FontWeight.Bold)
                        Text("Your Phone. Your AI. Your Rules.", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = { TextButton(onClick = onSettings) { Text("تنظیمات") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .padding(padding).padding(horizontal = 12.dp)) {
            if (!hasKey) InfoCard(
                title = "اتصال به OpenRouter",
                body = "برای شروع، کلید API را از صفحهٔ تنظیمات ذخیره کن.",
                action = "رفتن به تنظیمات",
                onAction = onSettings
            )
            if (!accessibility) InfoCard(
                title = "کنترل گوشی غیرفعال است",
                body = "برای استفاده از ابزارهای محلی گوشی، سرویس دسترس‌پذیری RimPilot را خودت در تنظیمات اندروید روشن کن. گفت‌وگوی متنی بدون آن هم کار می‌کند.",
                action = "تنظیم دسترس‌پذیری",
                onAction = { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
            )
            if (!accepted) InfoCard(
                title = "حریم خصوصی صفحه‌نمایش",
                body = "متن صفحه فقط پس از پذیرش این توضیح و زمانی که دستیار ابزار خواندن صفحه را فراخوانی کند، برای پاسخ‌گویی به OpenRouter ارسال می‌شود. گذرواژه‌ها از خواندن و ورود متن مستثنا هستند. برنامه عمداً محتوای صفحه را در تاریخچهٔ محلی ذخیره نمی‌کند.",
                action = "متوجه شدم و می‌پذیرم",
                onAction = { app.prefs.setDisclosureAccepted(true) }
            )
            if (error != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(error ?: "", Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = agent::dismissError) { Text("بستن") }
                    }
                }
            }

            if (messages.isEmpty()) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("سلام! من RimPilot هستم.", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    Text(
                        "می‌توانم به پرسش‌ها پاسخ بدهم و با اجازهٔ تو از ابزارهای محدود اندروید برای انجام کارها استفاده کنم.",
                        Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { message -> ChatBubble(message.role, message.content) }
                    if (busy) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier, strokeWidth = 2.dp)
                                Text("  در حال پردازش…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("پیامت را بنویس…") },
                    maxLines = 5,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        val value = input
                        input = ""
                        agent.send(value)
                    })
                )
                if (busy) OutlinedButton(onClick = agent::stop) { Text("توقف") }
                else Button(enabled = input.isNotBlank(), onClick = {
                    val value = input
                    input = ""
                    agent.send(value)
                }) { Text("ارسال") }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String, action: String, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onAction, modifier = Modifier.align(Alignment.End)) { Text(action) }
        }
    }
}

@Composable
private fun ChatBubble(role: String, content: String) {
    val user = role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(18.dp),
            color = if (user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 1.dp
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                Text(if (user) "شما" else "RimPilot", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Text(content, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
