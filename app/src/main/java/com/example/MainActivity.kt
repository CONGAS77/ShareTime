package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.ShareTimeRoot
import com.example.ui.theme.ShareTimeTheme
import com.example.ui.viewmodel.ShareTimeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ShareTimeApp
        setContent {
            ShareTimeTheme {
                val viewModel: ShareTimeViewModel = viewModel(
                    factory = ShareTimeViewModel.Factory(app.repository)
                )
                ShareTimeRoot(viewModel = viewModel)
            }
        }
    }
}
