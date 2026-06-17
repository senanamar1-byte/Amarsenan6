package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.GhaithMainScreen
import com.example.ui.GhaithViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    
    // Initialize standard ViewModel using local DAO factory
    val factory = GhaithViewModel.Factory(application)
    val viewModel = ViewModelProvider(this, factory)[GhaithViewModel::class.java]

    setContent {
      MyApplicationTheme {
        GhaithMainScreen(viewModel = viewModel)
      }
    }
  }
}
