package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.data.model.RecoveryMethod
import com.example.data.model.SecuritySettings
import com.example.ui.components.FooterCredit
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFonts
import kotlinx.coroutines.launch

fun canUseBiometrics(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    val res = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
    return res == BiometricManager.BIOMETRIC_SUCCESS
}

fun launchBiometricPrompt(
    activity: FragmentActivity,
    title: String = "Unlock My Little Diary",
    subtitle: String = "Verify your fingerprint or face to open your journal",
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                ) {
                    onError(errString.toString())
                }
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText("Use PIN / Password")
        .setConfirmationRequired(false)
        .build()
    prompt.authenticate(info)
}

@Composable
fun SecuritySetupScreen(
    onGenerateRecoveryKey: () -> String,
    onCompleteSetup: (
        pin: String?,
        password: String?,
        biometricEnabled: Boolean,
        recoveryMethod: RecoveryMethod,
        recoveryQuestion: String,
        recoverySecret: String?
    ) -> Unit,
    onSkip: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val context = LocalContext.current
    val bioAvailable = remember { canUseBiometrics(context) }

    var pinLength by remember { mutableIntStateOf(4) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var masterPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var biometricEnabled by remember { mutableStateOf(bioAvailable) }
    var recoveryMethod by remember { mutableStateOf(RecoveryMethod.KEY) }
    var recoveryQuestion by remember { mutableStateOf("What is the name of my favorite comfort place?") }
    var recoveryAnswer by remember { mutableStateOf("") }
    var generatedKey by remember { mutableStateOf(onGenerateRecoveryKey()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(diaryColors.cream, diaryColors.softPink.copy(alpha = 0.45f), diaryColors.lavender.copy(alpha = 0.45f))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_lock_charm),
                contentDescription = "Diary locket illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .border(3.dp, diaryColors.softPink, CircleShape)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Keep Your Diary Private",
                fontFamily = fonts.display,
                style = MaterialTheme.typography.headlineMedium,
                color = diaryColors.darkText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Set up an optional lock with a PIN, password, biometrics, and recovery method. Everything stays safely on your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = diaryColors.softBrown,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = diaryColors.cream),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("1. Choose PIN Length", style = MaterialTheme.typography.titleSmall, color = diaryColors.darkText)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(4, 6).forEach { len ->
                            FilterChip(
                                selected = pinLength == len,
                                onClick = {
                                    pinLength = len
                                    pin = pin.take(len)
                                    confirmPin = confirmPin.take(len)
                                },
                                label = { Text("$len-Digit PIN") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = diaryColors.softPink,
                                    selectedLabelColor = diaryColors.darkText
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = pin,
                        onValueChange = { value ->
                            if (value.all { it.isDigit() } && value.length <= pinLength) pin = value
                        },
                        label = { Text("PIN ($pinLength digits, optional if setting password)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("setup_pin_input")
                    )

                    if (pin.isNotEmpty()) {
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { value ->
                                if (value.all { it.isDigit() } && value.length <= pinLength) confirmPin = value
                            },
                            label = { Text("Confirm PIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setup_confirm_pin_input")
                        )
                    }

                    OutlinedTextField(
                        value = masterPassword,
                        onValueChange = { masterPassword = it },
                        label = { Text("Master Password (optional)") },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("setup_password_input")
                    )

                    if (bioAvailable) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = diaryColors.softBrown)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Enable Fingerprint / Face Unlock", style = MaterialTheme.typography.bodyMedium, color = diaryColors.darkText)
                            }
                            Switch(checked = biometricEnabled, onCheckedChange = { biometricEnabled = it })
                        }
                    }

                    Text("2. Recovery Option", style = MaterialTheme.typography.titleSmall, color = diaryColors.darkText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RecoveryMethod.entries.forEach { method ->
                            FilterChip(
                                selected = recoveryMethod == method,
                                onClick = { recoveryMethod = method },
                                label = { Text(method.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = diaryColors.lavender,
                                    selectedLabelColor = diaryColors.darkText
                                )
                            )
                        }
                    }

                    if (recoveryMethod == RecoveryMethod.QUESTION) {
                        OutlinedTextField(
                            value = recoveryQuestion,
                            onValueChange = { recoveryQuestion = it },
                            label = { Text("Security Question") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = recoveryAnswer,
                            onValueChange = { recoveryAnswer = it },
                            label = { Text("Security Answer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (recoveryMethod == RecoveryMethod.KEY) {
                        Surface(
                            color = diaryColors.lavender.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Save this one-time recovery key safely:", style = MaterialTheme.typography.labelMedium, color = diaryColors.softBrown)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = generatedKey,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = diaryColors.darkText
                                    )
                                    Row {
                                        IconButton(onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Recovery Key", generatedKey))
                                            Toast.makeText(context, "Recovery key copied", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy recovery key")
                                        }
                                        IconButton(onClick = { generatedKey = onGenerateRecoveryKey() }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate recovery key")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = errorText != null) {
                        Text(
                            text = errorText.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = {
                            errorText = null
                            if (pin.isEmpty() && masterPassword.isBlank()) {
                                errorText = "Please enter a PIN or a Master Password, or tap Skip for Now."
                                return@Button
                            }
                            if (pin.isNotEmpty() && pin.length != pinLength) {
                                errorText = "PIN must be $pinLength digits."
                                return@Button
                            }
                            if (pin.isNotEmpty() && pin != confirmPin) {
                                errorText = "PINs do not match."
                                return@Button
                            }
                            if (masterPassword.isNotBlank() && masterPassword.length < 4) {
                                errorText = "Master password should be at least 4 characters."
                                return@Button
                            }
                            if (recoveryMethod == RecoveryMethod.QUESTION &&
                                (recoveryQuestion.isBlank() || recoveryAnswer.isBlank())
                            ) {
                                errorText = "Please enter both a security question and answer."
                                return@Button
                            }
                            val recSecret = when (recoveryMethod) {
                                RecoveryMethod.KEY -> generatedKey
                                RecoveryMethod.QUESTION -> recoveryAnswer
                                RecoveryMethod.NONE -> null
                            }
                            onCompleteSetup(
                                pin.ifEmpty { null },
                                masterPassword.ifBlank { null },
                                biometricEnabled,
                                recoveryMethod,
                                recoveryQuestion,
                                recSecret
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = diaryColors.softPink,
                            contentColor = diaryColors.darkText
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_security_button")
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Protect My Diary", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onSkip,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("skip_security_button")
                    ) {
                        Text("Skip for Now", color = diaryColors.softBrown)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            FooterCredit()
        }
    }
}

@Composable
fun LockScreen(
    security: SecuritySettings,
    onVerifyPin: suspend (String) -> Boolean,
    onVerifyPassword: suspend (String) -> Boolean,
    onBiometricUnlocked: () -> Unit,
    onRecoverAccess: suspend (secret: String, newPin: String?) -> Boolean
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bioAvailable = remember { canUseBiometrics(context) }

    var usePasswordMode by remember(security) { mutableStateOf(!security.hasPin && security.hasPassword) }
    var enteredPin by remember { mutableStateOf("") }
    var enteredPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(security.biometricEnabled) {
        if (security.biometricEnabled && bioAvailable && context is FragmentActivity) {
            launchBiometricPrompt(
                activity = context,
                onSuccess = onBiometricUnlocked,
                onError = { msg -> errorMsg = msg }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(diaryColors.cream, diaryColors.softPink.copy(alpha = 0.55f), diaryColors.lavender.copy(alpha = 0.55f))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.img_lock_charm),
                    contentDescription = "Diary locked",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, diaryColors.softPink, CircleShape)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "My Little Diary",
                    fontFamily = fonts.cursive,
                    fontSize = 32.sp,
                    color = diaryColors.darkText
                )
                Text(
                    text = "Locked for your privacy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = diaryColors.softBrown
                )

                if (security.hasPin && security.hasPassword) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = !usePasswordMode,
                            onClick = {
                                usePasswordMode = false
                                errorMsg = null
                            },
                            label = { Text("PIN") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.softPink)
                        )
                        FilterChip(
                            selected = usePasswordMode,
                            onClick = {
                                usePasswordMode = true
                                errorMsg = null
                            },
                            label = { Text("Password") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.lavender)
                        )
                    }
                }
            }

            if (!usePasswordMode && security.hasPin) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        repeat(security.pinLength) { idx ->
                            val filled = idx < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) diaryColors.softBrown else diaryColors.cream)
                                    .border(2.dp, diaryColors.softBrown, CircleShape)
                            )
                        }
                    }

                    AnimatedVisibility(visible = errorMsg != null) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("BIO", "0", "DEL")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                row.forEach { key ->
                                    when (key) {
                                        "BIO" -> {
                                            if (security.biometricEnabled && bioAvailable && context is FragmentActivity) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = diaryColors.lavender,
                                                    modifier = Modifier
                                                        .size(68.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            launchBiometricPrompt(
                                                                activity = context,
                                                                onSuccess = onBiometricUnlocked,
                                                                onError = { errorMsg = it }
                                                            )
                                                        }
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Rounded.Fingerprint, contentDescription = "Biometric unlock", tint = diaryColors.darkText, modifier = Modifier.size(30.dp))
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.size(68.dp))
                                            }
                                        }
                                        "DEL" -> {
                                            Surface(
                                                shape = CircleShape,
                                                color = diaryColors.peach,
                                                modifier = Modifier
                                                    .size(68.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        if (enteredPin.isNotEmpty()) {
                                                            enteredPin = enteredPin.dropLast(1)
                                                            errorMsg = null
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete digit", tint = diaryColors.darkText)
                                                }
                                            }
                                        }
                                        else -> {
                                            Surface(
                                                shape = CircleShape,
                                                color = diaryColors.cream,
                                                shadowElevation = 2.dp,
                                                modifier = Modifier
                                                    .size(68.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        if (enteredPin.length < security.pinLength) {
                                                            val next = enteredPin + key
                                                            enteredPin = next
                                                            errorMsg = null
                                                            if (next.length == security.pinLength) {
                                                                scope.launch {
                                                                    val ok = onVerifyPin(next)
                                                                    if (!ok) {
                                                                        enteredPin = ""
                                                                        errorMsg = "Incorrect PIN. Please try again."
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = key,
                                                        style = MaterialTheme.typography.headlineSmall,
                                                        color = diaryColors.darkText
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = enteredPassword,
                        onValueChange = {
                            enteredPassword = it
                            errorMsg = null
                        },
                        label = { Text("Master Password") },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("lock_password_input")
                    )

                    AnimatedVisibility(visible = errorMsg != null) {
                        Text(text = errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                val ok = onVerifyPassword(enteredPassword)
                                if (!ok) {
                                    errorMsg = "Incorrect password."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = diaryColors.softPink,
                            contentColor = diaryColors.darkText
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("unlock_password_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock Diary")
                    }

                    if (security.biometricEnabled && bioAvailable && context is FragmentActivity) {
                        OutlinedButton(
                            onClick = {
                                launchBiometricPrompt(
                                    activity = context,
                                    onSuccess = onBiometricUnlocked,
                                    onError = { errorMsg = it }
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unlock with Biometrics")
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (security.recoveryMethod != RecoveryMethod.NONE) {
                    TextButton(onClick = { showRecoveryDialog = true }) {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Forgot PIN / Password?")
                    }
                }
                FooterCredit()
            }
        }
    }

    if (showRecoveryDialog) {
        var secretInput by remember { mutableStateOf("") }
        var newPinInput by remember { mutableStateOf("") }
        var recError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            title = { Text("Recover Diary Access") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (security.recoveryMethod == RecoveryMethod.QUESTION) {
                        Text(security.recoveryQuestion, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = secretInput,
                            onValueChange = { secretInput = it },
                            label = { Text("Your Answer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text("Enter your saved Recovery Key (e.g., MLD-XXXX-XXXX-XXXX).", style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(
                            value = secretInput,
                            onValueChange = { secretInput = it },
                            label = { Text("Recovery Key") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= 6) newPinInput = v },
                        label = { Text("Optional New 4 or 6-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (recError != null) {
                        Text(recError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val validPin = newPinInput.isEmpty() || newPinInput.length == 4 || newPinInput.length == 6
                        if (!validPin) {
                            recError = "New PIN must be 4 or 6 digits."
                            return@launch
                        }
                        val ok = onRecoverAccess(secretInput, newPinInput.ifEmpty { null })
                        if (ok) {
                            showRecoveryDialog = false
                        } else {
                            recError = "Recovery verification failed."
                        }
                    }
                }) {
                    Text("Verify & Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PrivacyCurtainOverlay() {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(diaryColors.cream, diaryColors.softPink, diaryColors.lavender)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Privacy curtain active",
                tint = diaryColors.softBrown,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "My Little Diary",
                fontFamily = fonts.cursive,
                fontSize = 32.sp,
                color = diaryColors.darkText
            )
            Text(
                text = "Protected in background",
                style = MaterialTheme.typography.bodyMedium,
                color = diaryColors.softBrown
            )
        }
    }
}
