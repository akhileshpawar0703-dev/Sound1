package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.PayChimeApp
import com.example.ui.PayChimeViewModel
import com.example.ui.theme.PayChimeTheme

class MainActivity : ComponentActivity() {

  private val viewModel: PayChimeViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      PayChimeTheme {
        PayChimeApp(viewModel = viewModel)
      }
    }
  }
}
