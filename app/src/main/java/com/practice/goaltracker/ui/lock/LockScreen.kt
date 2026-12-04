package com.practice.goaltracker.ui.lock


import android.app.Activity
import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.practice.goaltracker.R

/** Shown while App lock is on. Asks for the phone's PIN, pattern or fingerprint. */
@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val keyguard = remember { context.getSystemService(KeyguardManager::class.java) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) onUnlocked()
    }
    val prompting = remember { BooleanArray(1) }
    fun askKeyguard() {
        val intent = keyguard.createConfirmDeviceCredentialIntent(context.getString(R.string.lock_prompt), null)
        // No screen lock on the phone any more: nothing to ask, so let the user in.
        if (intent == null) onUnlocked() else launcher.launch(intent)
    }
    fun ask() {
        if (Build.VERSION.SDK_INT >= 30 && !prompting[0]) {
            prompting[0] = true
            val prompt = BiometricPrompt.Builder(context)
                .setTitle(context.getString(R.string.lock_prompt))
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                )
                .build()
            prompt.authenticate(
                CancellationSignal(),
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        prompting[0] = false
                        onUnlocked()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        // Cancelled or no lock set up: stay on this screen; the Unlock button tries again.
                        prompting[0] = false
                    }
                },
            )
        } else if (Build.VERSION.SDK_INT < 30) {
            askKeyguard()
        }
    }
    LaunchedEffect(Unit) { ask() }

    // The fingerprint sheet covers the lower half, so the jar and the app name sit higher up
    // and stay in sight behind it.
    val colors = com.practice.goaltracker.ui.theme.GoalTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.55f))
        Box(
            Modifier
                .size(width = 96.dp, height = 108.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.tint(com.practice.goaltracker.ui.theme.JarTintKey.Sage).background),
            contentAlignment = Alignment.Center,
        ) {
            com.practice.goaltracker.ui.components.Jar(
                fill = 0.55f,
                tint = com.practice.goaltracker.ui.theme.JarTintKey.Sage,
                width = 58.dp,
                bodyHeight = 64.dp,
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 32.sp),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier
                .width(200.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.primary)
                .clickable(role = Role.Button) { ask() }
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.lock_unlock),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(Modifier.weight(1.45f))
    }
}
