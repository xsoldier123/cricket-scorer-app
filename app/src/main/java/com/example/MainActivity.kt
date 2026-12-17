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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LocalGuestStore
import com.example.ui.MainScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.CricketScorerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CricketScorerTheme(darkTheme = true) {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val guestStore = remember(context) { LocalGuestStore(context.applicationContext) }
    val guestSnapshot by guestStore.observeMatches().collectAsStateWithLifecycle(initialValue = null)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }
    var activeMatchId by rememberSaveable { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                MainScreen(
                    currentUserId = user.uid,
                    guestStore = guestStore,
                    initialOpenMatchId = activeMatchId,
                    onOpenMatchIdChange = { activeMatchId = it }
                )
            }
        }

        isGuestMode -> {
            key("guest") {
                MainScreen(
                    currentUserId = null,
                    guestStore = guestStore,
                    initialOpenMatchId = activeMatchId,
                    onOpenMatchIdChange = { activeMatchId = it },
                    onExitGuestMode = {
                        activeMatchId = null
                        isGuestMode = false
                    }
                )
            }
        }

        else -> {
            AuthScreen(
                pendingGuestMatchCount = guestSnapshot?.matches?.size ?: 0,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isGuestMode = false
                },
                onContinueAsGuest = {
                    isGuestMode = true
                }
            )
        }
    }
}
