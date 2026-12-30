package com.rimnova.rimpilot.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.rimnova.rimpilot.a11y.AppLauncher
import com.rimnova.rimpilot.rimPilot
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.rimPilot
    val scope = rememberCoroutineScope()
    val hasKey by app.prefs.hasApiKey.collectAsState()
    val model by app.prefs.selectedModel.collectAsState()
    val blocked by app.prefs.blockedPackages.collectAsState()
    val disclosureAccepted by app.prefs.disclosureAccepted.collectAsState()
    val voiceDisclosureAccepted by app.prefs.voiceDisclosureAccepted.collectAsState()
    val saveConversationHistory by app.prefs.saveConversationHistory.collectAsState()
    val agentBusy by app.agent.busy.collectAsState()
    val models by app.agent.models.collectAsState()
    val loading by app.agent.loadingModels.collectAsState()
    var apiKey by remember { mutableStateOf("") }
    var modelInput by remember(model) { mutableStateOf(model) }
    var status by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var clearConfirm by remember { mutableStateOf(false) }
    var clearHistoryConfirm by remember { mutableStateOf(false) }
    val installedApps = remember(context) {
        runCatching {
            AppLauncher(context).apps().filterNot { it.packageName == context.packageName }
                .distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    if (clearConfirm) {
        AlertDialog(
            onDismissRequest = { clearConfirm = false },
            title = { Text("حذف کلید") },
            text = { Text("کلید OpenRouter از حافظهٔ رمزگذاری‌شدهٔ این دستگاه حذف شود؟") },
            confirmButton = {
                Button(onClick = {
                    app.agent.stop()
                    app.prefs.clearApiKey()
                    apiKey = ""
                    clearConfirm = false
                    status = "کلید حذف شد."
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { clearConfirm = false }) { Text("انصراف") } }
        )
    }

    if (clearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { clearHistoryConfirm = false },
            title = { Text("پاک‌کردن تاریخچه") },
            text = { Text("همهٔ پیام‌های ذخیره‌شدهٔ RimPilot از این دستگاه حذف شوند؟ این کار قابل بازگشت نیست.") },
            confirmButton = {
                Button(onClick = {
                    app.agent.clearConversation()
                    clearHistoryConfirm = false
                    status = "تاریخچهٔ گفتگو پاک شد."
                }) { Text("پاک‌کردن") }
            },
            dismissButton = { TextButton(onClick = { clearHistoryConfirm = false }) { Text("انصراف") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تنظیمات RimPilot") },
                navigationIcon = { TextButton(onClick = onBack) { Text("بازگشت") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("01 · OpenRouter", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(if (hasKey) "کلید API ذخیره شده است." else "برای اتصال، کلید API خودت را وارد کن.")
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            label = { Text("OpenRouter API Key") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            textStyle = TextStyle(textDirection = TextDirection.Ltr)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                enabled = apiKey.isNotBlank(),
                                onClick = {
                                    runCatching {
                                        app.agent.stop()
                                        app.prefs.saveApiKey(apiKey.trim())
                                        apiKey = ""
                                        status = "کلید به‌صورت رمزگذاری‌شده ذخیره شد."
                                    }.onFailure { status = it.message ?: "ذخیرهٔ کلید ناموفق بود." }
                                }
                            ) { Text("ذخیرهٔ امن") }
                            if (hasKey) OutlinedButton(onClick = { clearConfirm = true }) { Text("حذف کلید") }
                        }
                        Text(
                            "کلید داخل مخزن یا متن گفتگو قرار نمی‌گیرد؛ با AES-GCM و کلید Android Keystore روی همین دستگاه رمزگذاری می‌شود.",
                            Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text("02 · مدل هوش مصنوعی", style = MaterialTheme.typography.titleMedium)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        OutlinedTextField(
                            value = modelInput,
                            onValueChange = { modelInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("شناسهٔ مدل") },
                            singleLine = true,
                            textStyle = TextStyle(textDirection = TextDirection.Ltr)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = {
                                runCatching {
                                    app.prefs.setSelectedModel(modelInput)
                                    status = "مدل انتخاب‌شده ذخیره شد."
                                }.onFailure { status = it.message ?: "شناسهٔ مدل معتبر نیست." }
                            }, enabled = modelInput.isNotBlank()) { Text("ثبت مدل") }
                            OutlinedButton(enabled = hasKey && !loading, onClick = {
                                scope.launch {
                                    status = null
                                    runCatching { app.agent.loadModels() }
                                        .onSuccess { status = "فهرست مدل‌های دارای پشتیبانی ابزار دریافت شد: " + it.size }
                                        .onFailure { status = it.message ?: "دریافت مدل‌ها ناموفق بود." }
                                }
                            }) {
                                if (loading) CircularProgressIndicator(modifier = Modifier.heightIn(max = 18.dp), strokeWidth = 2.dp)
                                else Text("دریافت مدل‌ها")
                            }
                        }
                        if (models.isNotEmpty()) {
                            TextButton(onClick = { menuOpen = true }) {
                                Text("انتخاب از فهرست دریافت‌شده (" + models.size + ")")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                                    models.take(120).forEach { item ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(item.name, style = MaterialTheme.typography.bodyMedium)
                                                    Text(item.id, style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            },
                                            onClick = {
                                                modelInput = item.id
                                                app.prefs.setSelectedModel(item.id)
                                                menuOpen = false
                                                status = "مدل انتخاب شد."
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            "مدل‌ها از API اوپن‌روتر فهرست می‌شوند؛ در این فهرست فقط مدل‌هایی درخواست می‌شوند که پارامتر tools را پشتیبانی می‌کنند.",
                            Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text("03 · دسترس‌پذیری و حریم خصوصی", style = MaterialTheme.typography.titleMedium)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("سرویس Accessibility فقط با فعال‌سازی دستی تو روشن می‌شود. دادهٔ صفحه تنها در پاسخ به درخواست ابزار و پس از پذیرش افشای حریم خصوصی به OpenRouter فرستاده می‌شود. اطلاعات محرمانه را وارد گفتگو نکن.")
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("اجازهٔ اشتراک‌گذاری متن صفحه")
                                Text(
                                    "با خاموش‌کردن این گزینه، ابزار خواندن صفحه دیگر قادر به ارسال محتوای صفحه برای مدل نیست.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = disclosureAccepted,
                                onCheckedChange = { accepted ->
                                    if (!accepted) app.agent.stop()
                                    app.prefs.setDisclosureAccepted(accepted)
                                }
                            )
                        }
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        }) { Text("بازکردن تنظیمات دسترس‌پذیری اندروید") }
                    }
                }
            }

            item {
                Text("04 · ورودی گفتار", style = MaterialTheme.typography.titleMedium)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("میکروفون فقط پس از لمس دکمهٔ گفتار فعال می‌شود. در صورت وجود موتور تشخیص آفلاین فارسی در اندروید، همان استفاده می‌شود؛ در غیر این صورت سرویس گفتار انتخاب‌شده در سیستم ممکن است صدا را بیرون از دستگاه پردازش کند.")
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("اجازهٔ استفاده از ورودی گفتار")
                                Text(
                                    "با خاموش‌کردن این گزینه، استفاده از میکروفون در RimPilot غیرفعال می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = voiceDisclosureAccepted,
                                onCheckedChange = app.prefs::setVoiceDisclosureAccepted
                            )
                        }
                        Text("پخش پاسخ‌ها با صدای فارسی به موتور تبدیل متن به گفتار نصب‌شده در اندروید وابسته است.",
                            Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Text("05 · تاریخچهٔ گفتگو", style = MaterialTheme.typography.titleMedium)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("ذخیرهٔ تاریخچه به‌صورت پیش‌فرض خاموش است. با روشن‌کردن آن، پیام‌های متنی تو و پاسخ‌های نهایی دستیار روی همین دستگاه رمزگذاری می‌شوند. متن صفحه، خروجی ابزارهای گوشی و کلید API ذخیره نمی‌شوند.")
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("ذخیرهٔ رمزگذاری‌شدهٔ گفتگو")
                                Text(
                                    if (saveConversationHistory) "آخرین ۸۰ پیام متنی نگهداری می‌شوند."
                                    else "تاریخچه پس از بسته‌شدن برنامه باقی نمی‌ماند.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = saveConversationHistory,
                                onCheckedChange = app.agent::setConversationPersistence
                            )
                        }
                        OutlinedButton(
                            onClick = { clearHistoryConfirm = true },
                            enabled = !agentBusy,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) { Text("پاک‌کردن تاریخچهٔ گفتگو") }
                    }
                }
            }

            item {
                Text("06 · برنامه‌های مسدودشده", style = MaterialTheme.typography.titleMedium)
                Text("در زمان نمایش هرکدام از این برنامه‌ها، RimPilot نباید متن صفحه را بخواند یا اقدامی انجام دهد.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(installedApps, key = { it.packageName }) { item ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = item.packageName in blocked,
                        onCheckedChange = { enabled ->
                            val updated = if (enabled) blocked + item.packageName else blocked - item.packageName
                            app.prefs.setBlockedPackages(updated)
                        }
                    )
                    Column(Modifier.weight(1f)) {
                        Text(item.label)
                        Text(item.packageName, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Text("این فهرست فقط روی همین دستگاه نگهداری می‌شود.",
                    Modifier.padding(bottom = 24.dp), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (status != null) {
        AlertDialog(
            onDismissRequest = { status = null },
            text = { Text(status ?: "") },
            confirmButton = { TextButton(onClick = { status = null }) { Text("باشه") } }
        )
    }
}
