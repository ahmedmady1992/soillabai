package com.example.soillab.ui.auth

import android.widget.Toast
import android.util.Log
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.*

import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image

import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onAuthSuccess: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    
    // Web Client ID
    val webClientId = "440614161926-mrqljrcnpd3nfq9fhqjhfe6oic23vq3m.apps.googleusercontent.com"
    
    var isLoginMode by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    
    // Animation States
    var isAnyFieldFocused by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    
    // Shake animation for errors
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(state) {
        if (state is AuthState.Error) {
            repeat(6) { index ->
                val target = if (index % 2 == 0) 10f else -10f
                shakeAnim.animateTo(target, spring(stiffness = Spring.StiffnessHigh))
            }
            shakeAnim.animateTo(0f)
        }
    }

    // Infinite rotation for "Drilling" effect
    val infiniteTransition = rememberInfiniteTransition(label = "drilling")
    val rotation by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation"
    )

    LaunchedEffect(state) {
        if (state is AuthState.Success) {
            onAuthSuccess()
        }
        if (state is AuthState.PasswordResetSent) {
            Toast.makeText(context, "إرشادات إعادة التعيين أرسلت إلى بريدك الإلكتروني", Toast.LENGTH_LONG).show()
            viewModel.resetState()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Parallax Background Image
        Image(
            painter = painterResource(id = R.drawable.background2),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = scrollState.value * 0.3f
                    scaleX = 1.1f + (scrollState.value * 0.0001f)
                    scaleY = 1.1f + (scrollState.value * 0.0001f)
                },
            contentScale = ContentScale.Crop
        )
        
        // Dark Overlay for better contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.3f),
                            Color.Black.copy(alpha = 0.7f)
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                        AnimatedContent(
                            targetState = isLoginMode,
                            transitionSpec = {
                                (slideInVertically { height -> height } + fadeIn() togetherWith
                                 slideOutVertically { height -> -height } + fadeOut())
                                    .using(SizeTransform(clip = false))
                            },
                            label = "title"
                        ) { targetMode ->
                            Text(
                                if (targetMode) stringResource(R.string.login_title) else stringResource(R.string.signup_title),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = Color.White
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationX = shakeAnim.value },
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White.copy(alpha = 0.9f),
                    tonalElevation = 12.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Animated Icon (Drilling Effect)
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .graphicsLayer {
                                    if (isAnyFieldFocused) {
                                        rotationZ = rotation
                                        scaleX = 1.1f
                                        scaleY = 1.1f
                                    }
                                }
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLoginMode) Icons.Default.Login else Icons.Default.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        Spacer(Modifier.height(32.dp))

                        AnimatedContent(
                            targetState = isLoginMode,
                            transitionSpec = {
                                (slideInHorizontally { width -> width } + fadeIn() togetherWith
                                 slideOutHorizontally { width -> -width } + fadeOut())
                                    .using(SizeTransform(clip = false))
                            },
                            label = "form"
                        ) { targetMode ->
                            Column {
                                if (!targetMode) {
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text(stringResource(R.string.name_label)) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { isAnyFieldFocused = it.isFocused },
                                        leadingIcon = { Icon(Icons.Default.Person, null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    Spacer(Modifier.height(16.dp))
                                }

                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text(stringResource(R.string.email_label)) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isAnyFieldFocused = it.isFocused },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    leadingIcon = { Icon(Icons.Default.Email, null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp)
                                )

                                Spacer(Modifier.height(16.dp))

                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(stringResource(R.string.password_label)) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isAnyFieldFocused = it.isFocused },
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    leadingIcon = { Icon(Icons.Default.Lock, null) },
                                    trailingIcon = {
                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Icon(if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, null)
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp)
                                )

                                if (targetMode) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        TextButton(onClick = { showForgotPasswordDialog = true }) {
                                            Text(
                                                "Forgot Password?",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state is AuthState.Error) {
                            Text(
                                text = (state as AuthState.Error).message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }

                        Spacer(Modifier.height(32.dp))

                        Button(
                            onClick = {
                                if (isLoginMode) viewModel.signIn(email, password)
                                else viewModel.signUp(email, password, name)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            enabled = state !is AuthState.Loading,
                            shape = RoundedCornerShape(16.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                        ) {
                            if (state is AuthState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text(
                                    if (isLoginMode) stringResource(R.string.login_button) else stringResource(R.string.signup_button),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        TextButton(
                            onClick = { isLoginMode = !isLoginMode },
                            modifier = Modifier.animateContentSize()
                        ) {
                            Text(
                                if (isLoginMode) stringResource(R.string.switch_to_signup) else stringResource(R.string.switch_to_login),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(24.dp))

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                stringResource(R.string.or_divider),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        Spacer(Modifier.height(24.dp))

                        // Professional Google Button (Fix for No Response)
                        OutlinedButton(
                            onClick = {
                                val activity = context.findActivity()
                                if (activity == null) {
                                    Toast.makeText(context, "Activity not found", Toast.LENGTH_SHORT).show()
                                    return@OutlinedButton
                                }
                                scope.launch {
                                    try {
                                        // Generate a secure nonce for Supabase validation
                                        val rawNonce = UUID.randomUUID().toString()
                                        val bytes = rawNonce.toByteArray()
                                        val md = MessageDigest.getInstance("SHA-256")
                                        val digest = md.digest(bytes)
                                        val hashedNonce = digest.fold("") { str, it -> str + "%02x".format(it) }

                                        val googleIdOption = GetGoogleIdOption.Builder()
                                            .setFilterByAuthorizedAccounts(false) 
                                            .setServerClientId(webClientId)
                                            .setAutoSelectEnabled(false) 
                                            .setNonce(hashedNonce)
                                            .build()

                                        val request = GetCredentialRequest.Builder()
                                            .addCredentialOption(googleIdOption)
                                            .build()

                                        val result = credentialManager.getCredential(
                                            request = request,
                                            context = activity 
                                        )
                                        val credential = result.credential
                                        
                                        if (credential is CustomCredential && 
                                            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                            
                                            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                            val token = googleIdTokenCredential.idToken
                                            
                                            if (token.isNotEmpty()) {
                                                Toast.makeText(context, "جاري تسجيل دخول جوجل...", Toast.LENGTH_SHORT).show()
                                                viewModel.signInWithGoogle(token, hashedNonce)
                                            }
                                        }
                                    } catch (e: Exception) {
                                        Log.e("AuthScreen", "Google Sign-In failed", e)
                                        Toast.makeText(context, "فشل دخول جوجل: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            enabled = state !is AuthState.Loading
                        ) {
                            if (state is AuthState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.primary)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    stringResource(R.string.sign_in_google),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Enter your email address to receive a password reset link.")
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetPassword(resetEmail)
                        showForgotPasswordDialog = false
                    },
                    enabled = resetEmail.isNotBlank()
                ) {
                    Text("Send Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
