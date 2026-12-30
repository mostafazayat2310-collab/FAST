package com.editfastpro.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.editfastpro.app.ui.theme.ElectricCyan
import com.editfastpro.app.ui.theme.ObsidianBg
import com.editfastpro.app.ui.theme.TextSecondary
import com.editfastpro.app.ui.viewmodel.EditorViewModel

@Composable
fun BrandSettingsScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    val savedKit by viewModel.brandKit.collectAsState()
    var handle by remember(savedKit) { mutableStateOf(savedKit.brandHandle) }
    var primaryColor by remember(savedKit) { mutableStateOf(savedKit.primaryColorHex) }
    var secondaryColor by remember(savedKit) { mutableStateOf(savedKit.secondaryColorHex) }
    var dialect by remember(savedKit) { mutableStateOf(savedKit.defaultDialect) }
    var aiApiKey by remember(savedKit) { mutableStateOf(savedKit.aiApiKey) }
    var sttProvider by remember(savedKit) { mutableStateOf(savedKit.sttProvider) }
    var sttApiKey by remember(savedKit) { mutableStateOf(savedKit.sttApiKey) }

    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importCustomFont(it) } }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.importBrandLogo(it) } }

    Scaffold(containerColor = ObsidianBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                }
                Text("الهوية البصرية وإعدادات AI / Whisper", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it },
                label = { Text("اسم الحساب (Watermark / Handle)") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = primaryColor,
                    onValueChange = { primaryColor = it },
                    label = { Text("اللون الأساسي") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = secondaryColor,
                    onValueChange = { secondaryColor = it },
                    label = { Text("اللون الثانوي") },
                    modifier = Modifier.weight(1f)
                )
            }

            // Real Custom TTF/OTF Font Picker & Brand Logo Picker
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "*/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FontDownload, contentDescription = null, tint = ElectricCyan)
                    Text(" رفع خط TTF", fontSize = 12.sp, color = Color.White)
                }
                OutlinedButton(
                    onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = ElectricCyan)
                    Text(" رفع شعار Logo", fontSize = 12.sp, color = Color.White)
                }
            }
            Text(
                "الخط الحالي: ${savedKit.customFontName} • الشعار: ${if (savedKit.logoUri != null) "مرفوع ✅" else "غير مرفوع"}",
                color = TextSecondary,
                fontSize = 11.sp
            )

            Text("اللهجة الافتراضية لتفريغ الكابشن:", color = TextSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ar-EG" to "مصري", "ar-SA" to "خليجي", "ar-LB" to "شامي", "en-US" to "English").forEach { (code, label) ->
                    FilterChip(
                        selected = dialect == code,
                        onClick = { dialect = code },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }

            Text("مزود التفريغ الصوتي (Whisper STT):", color = TextSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sttProvider != "openai",
                    onClick = { sttProvider = "groq" },
                    label = { Text("Groq Whisper (سريع)") }
                )
                FilterChip(
                    selected = sttProvider == "openai",
                    onClick = { sttProvider = "openai" },
                    label = { Text("OpenAI Whisper") }
                )
            }

            OutlinedTextField(
                value = sttApiKey,
                onValueChange = { sttApiKey = it },
                label = { Text("مفتاح ${if (sttProvider == "openai") "OpenAI" else "Groq"} API للتفريغ كلمة بكلمة") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = aiApiKey,
                onValueChange = { aiApiKey = it },
                label = { Text("مفتاح Gemini API (للمونتاج الذكي والترجمة)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    viewModel.saveBrandKit(
                        savedKit.copy(
                            brandHandle = handle,
                            primaryColorHex = primaryColor,
                            secondaryColorHex = secondaryColor,
                            defaultDialect = dialect,
                            aiApiKey = aiApiKey,
                            sttProvider = sttProvider,
                            sttApiKey = sttApiKey
                        )
                    )
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("حفظ الإعدادات", fontWeight = FontWeight.Bold)
            }
        }
    }
}
