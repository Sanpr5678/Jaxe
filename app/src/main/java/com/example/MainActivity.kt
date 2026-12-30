package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.ui.IndusAppRoot
import com.example.ui.theme.IndusTheme
import com.google.firebase.FirebaseApp

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // FirebaseAuth is accessed as soon as IndusAppRoot is composed. Make sure
        // the default Firebase app exists before the first composition.
        val firebaseReady = try {
            FirebaseApp.initializeApp(applicationContext) != null ||
                FirebaseApp.getApps(applicationContext).isNotEmpty()
        } catch (_: Exception) {
            false
        }

        setContent {
            IndusTheme {
                if (firebaseReady) {
                    IndusAppRoot()
                } else {
                    FirebaseSetupError()
                }
            }
        }
    }
}

@Composable
private fun FirebaseSetupError() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("IndusPay could not start")
            Text(
                "Firebase configuration is missing or invalid. Check app/google-services.json and rebuild.",
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}
