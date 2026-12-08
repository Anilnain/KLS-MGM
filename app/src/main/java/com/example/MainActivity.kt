package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.KlsRepository
import com.example.ui.navigation.KlsMgmRoot
import com.example.ui.theme.KlsMgmTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = KlsRepository(this)

        setContent {
            KlsMgmTheme {
                KlsMgmRoot(repository = repository)
            }
        }
    }
}
