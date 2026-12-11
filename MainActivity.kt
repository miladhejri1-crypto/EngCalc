package com.example.engcalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.engcalc.ui.CalculatorScreen
import com.example.engcalc.ui.EngCalcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EngCalcTheme {
                CalculatorScreen()
            }
        }
    }
}
