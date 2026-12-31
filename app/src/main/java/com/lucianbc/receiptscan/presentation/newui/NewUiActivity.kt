package com.lucianbc.receiptscan.presentation.newui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import com.lucianbc.receiptscan.ui.navigation.ReceiptScanApp

class NewUiActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReceiptScanApp(darkTheme = isSystemInDarkTheme())
        }
    }
}
