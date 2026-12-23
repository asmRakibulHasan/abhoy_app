package com.example.abhoy

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.abhoy.ui.AbhoyApp
import com.example.abhoy.ui.theme.AbhoyTheme

// AppCompatActivity is needed for the in-app language and dark mode settings.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbhoyTheme {
                AbhoyApp()
            }
        }
    }
}
