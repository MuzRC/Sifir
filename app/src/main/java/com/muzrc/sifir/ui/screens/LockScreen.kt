package com.muzrc.sifir.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.sifir.data.UnlockResult
import com.muzrc.sifir.i18n.SifirStrings
import com.muzrc.sifir.ui.components.FrostedGlassCard
import com.muzrc.sifir.ui.components.GlossyPrimaryButton
import com.muzrc.sifir.ui.components.GlossySecondaryButton
import com.muzrc.sifir.ui.theme.SapphireBg
import com.muzrc.sifir.ui.theme.SapphireBorder
import com.muzrc.sifir.ui.theme.SapphireCyan
import com.muzrc.sifir.ui.theme.SapphireDanger
import com.muzrc.sifir.ui.theme.SapphireDeep
import com.muzrc.sifir.ui.theme.SapphireElectric
import com.muzrc.sifir.ui.theme.SapphireWarning
import com.muzrc.sifir.ui.theme.TextPrimary
import com.muzrc.sifir.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun LockScreen(
    strings: SifirStrings,
    isSetupMode: Boolean,
    biometricAvailable: Boolean,
    initialLockoutSeconds: Long,
    externalError: String?,
    onSetupComplete: (String) -> Boolean,
    onUnlockMaster: (String) -> UnlockResult,
    onTriggerBiometric: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember(externalError) { mutableStateOf(externalError) }
    var lockoutSeconds by remember { mutableLongStateOf(initialLockoutSeconds) }

    // Auto-naikkan prompt Biometrik (Cap Jari / Muka) sebaik skrin kunci dibuka
    LaunchedEffect(isSetupMode, biometricAvailable) {
        if (!isSetupMode && biometricAvailable && lockoutSeconds <= 0L) {
            delay(250)
            onTriggerBiometric()
        }
    }

    // Kiraan undur sekatan brute-force
    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0L) {
            delay(1000)
            lockoutSeconds = (lockoutSeconds - 1L).coerceAtLeast(0L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SapphireBg)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Ikon Perisai / Mangga Glossy
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(SapphireElectric, SapphireDeep))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSetupMode) Icons.Rounded.Shield else Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (isSetupMode) strings.setupTitle else strings.unlockTitle,
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isSetupMode) strings.setupSubtitle else strings.unlockSubtitle,
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        FrostedGlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    pinInput = it
                    errorMsg = null
                },
                label = { Text(strings.masterPinLabel, fontSize = 13.sp) },
                singleLine = true,
                visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPin = !showPin }) {
                        Icon(
                            imageVector = if (showPin) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = SapphireCyan
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SapphireCyan,
                    unfocusedBorderColor = SapphireBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = Color(0x88060B18),
                    unfocusedContainerColor = Color(0x88060B18)
                )
            )

            if (isSetupMode) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = {
                        confirmInput = it
                        errorMsg = null
                    },
                    label = { Text(strings.confirmMasterPinLabel, fontSize = 13.sp) },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SapphireCyan,
                        unfocusedBorderColor = SapphireBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = Color(0x88060B18),
                        unfocusedContainerColor = Color(0x88060B18)
                    )
                )
            }

            if (lockoutSeconds > 0L) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${strings.errLockedOutPrefix} ${lockoutSeconds}s",
                    color = SapphireDanger,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else if (!errorMsg.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMsg ?: "",
                    color = SapphireDanger,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (isSetupMode) {
                GlossyPrimaryButton(
                    text = strings.btnCreateVault,
                    icon = Icons.Rounded.LockOpen,
                    onClick = {
                        when {
                            pinInput.length < 6 -> errorMsg = strings.errMinLength
                            pinInput != confirmInput -> errorMsg = strings.errMismatch
                            else -> {
                                val ok = onSetupComplete(pinInput)
                                if (!ok) errorMsg = strings.errMinLength
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.setupZeroKnowledgeNote,
                    color = SapphireWarning,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            } else {
                GlossyPrimaryButton(
                    text = strings.btnUnlock,
                    icon = Icons.Rounded.LockOpen,
                    onClick = {
                        if (lockoutSeconds > 0L) return@GlossyPrimaryButton
                        when (val res = onUnlockMaster(pinInput)) {
                            UnlockResult.Success -> {
                                pinInput = ""
                                errorMsg = null
                            }
                            UnlockResult.WrongSecret -> {
                                errorMsg = strings.errWrongMaster
                            }
                            is UnlockResult.LockedOut -> {
                                lockoutSeconds = res.remainingSeconds
                                errorMsg = null
                            }
                            UnlockResult.BiometricInvalidated -> {
                                errorMsg = strings.errBioInvalidated
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (biometricAvailable) {
                    Spacer(modifier = Modifier.height(12.dp))
                    GlossySecondaryButton(
                        text = strings.btnUnlockBiometric,
                        icon = Icons.Rounded.Fingerprint,
                        onClick = {
                            if (lockoutSeconds <= 0L) {
                                onTriggerBiometric()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
