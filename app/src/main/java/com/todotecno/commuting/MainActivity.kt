package com.todotecno.commuting

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.todotecno.commuting.ui.CommutingApp
import com.todotecno.commuting.ui.theme.CommutingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CommutingTheme {
                CommutingApp()
            }
        }
    }
}
