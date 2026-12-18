package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.components.rememberKlsLogoPainter
import com.example.ui.theme.KlsBorder
import com.example.ui.theme.KlsCrimson
import com.example.ui.theme.KlsCrimsonTint
import com.example.ui.theme.KlsMuted
import com.example.ui.theme.KlsNavy
import com.example.ui.theme.KlsSlateBg
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    isBusy: Boolean,
    authMessage: String?,
    onSetBusy: (Boolean) -> Unit,
    onAuthError: (String) -> Unit,
    onGoogleIdToken: (String) -> Unit,
    onDismissMessage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var autoSignInJob by remember { mutableStateOf<Job?>(null) }

    // Silent One-Tap check for previously authorized Google accounts
    LaunchedEffect(Unit) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
            ?: return@LaunchedEffect
        if (clientId.isBlank()) return@LaunchedEffect

        autoSignInJob = scope.launch {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                val token = when {
                    cred is GoogleIdTokenCredential -> cred.idToken
                    cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL ->
                        GoogleIdTokenCredential.createFrom(cred.data).idToken
                    else -> null
                }
                if (token != null) {
                    onGoogleIdToken(token)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Silent check; user can sign in interactively below
            }
        }
    }

    fun launchInteractiveGoogleSignIn() {
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("Unable to start Google Sign-In from current screen")
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            ""
        }
        if (clientId.isBlank()) {
            onAuthError("Google Sign-In is not configured (missing default_web_client_id)")
            return
        }

        onDismissMessage()
        onSetBusy(true)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                autoSignInJob?.cancelAndJoin()
                autoSignInJob = null
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                Log.d("Auth", "CredentialManager returned credential type=${cred.type}")
                val token = when {
                    cred is GoogleIdTokenCredential -> cred.idToken
                    cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL ->
                        GoogleIdTokenCredential.createFrom(cred.data).idToken
                    else -> null
                }?.takeIf { it.isNotBlank() }
                if (token != null) {
                    onGoogleIdToken(token)
                } else {
                    Log.w("Auth", "Unsupported or empty credential returned: type=${cred.type}")
                    onSetBusy(false)
                    onAuthError("Google returned an unsupported credential (${cred.type}).")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onSetBusy(false)
                val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                onAuthError(
                    if (detail != null) {
                        "Google Sign-In did not complete ($detail)."
                    } else {
                        "Google Sign-In was cancelled or failed to complete."
                    }
                )
            } catch (e: NoCredentialException) {
                Log.w("Auth", "No Google credentials available: ${e.message}", e)
                onSetBusy(false)
                onAuthError("No Google account credentials available on this device.")
            } catch (e: GetCredentialException) {
                Log.e("Auth", "Google Sign-In credential error: ${e.type} - ${e.errorMessage}", e)
                onSetBusy(false)
                val msg = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: e.localizedMessage
                    ?: "Google Sign-In failed (${e.type})"
                onAuthError(msg)
            } catch (e: CancellationException) {
                onSetBusy(false)
                throw e
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onSetBusy(false)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KlsSlateBg)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, KlsBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = rememberKlsLogoPainter(),
                        contentDescription = stringResource(id = R.string.cd_kls_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = KlsNavy
                    )
                    Text(
                        text = stringResource(id = R.string.company_full_name),
                        style = MaterialTheme.typography.labelMedium,
                        color = KlsMuted,
                        textAlign = TextAlign.Center
                    )

                    if (!authMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = KlsCrimsonTint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = authMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KlsCrimson,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissMessage) {
                                    Text("OK", color = KlsCrimson)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Button(
                        onClick = { launchInteractiveGoogleSignIn() },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = KlsNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Continue with Google")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Sign in with your KLS Google account to access operations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KlsMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
