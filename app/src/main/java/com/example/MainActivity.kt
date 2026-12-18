package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import com.example.auth.isFirebaseInitialized
import com.example.auth.signOutAdmin
import com.example.data.AdminWorkspaceRepository
import com.example.ui.AdminConsoleShell
import com.example.ui.AuthScreen
import com.example.ui.UnauthorizedAccessScreen
import com.example.ui.theme.AdminPanelTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AdminPanelTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val firebaseReady = remember(context) { isFirebaseInitialized(context) }

    var currentUser by remember {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    if (!firebaseReady || user == null) {
        AuthScreen(
            isFirebaseConfigured = firebaseReady,
            onAuthSuccess = {
                if (firebaseReady) {
                    currentUser = Firebase.auth.currentUser
                }
            }
        )
    } else {
        val email = user.email.orEmpty()
        val isVerifiedAdmin = user.isEmailVerified &&
            email.equals(AdminWorkspaceRepository.AUTHORIZED_ADMIN_EMAIL, ignoreCase = true)

        if (!isVerifiedAdmin) {
            UnauthorizedAccessScreen(
                signedInEmail = user.email,
                isEmailVerified = user.isEmailVerified,
                onSignOut = {
                    signOutAdmin(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        } else {
            key(user.uid) {
                AdminConsoleShell(
                    currentUserId = user.uid,
                    adminEmail = email,
                    onSignOut = {
                        signOutAdmin(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentUser = null }
                        )
                    }
                )
            }
        }
    }
}
