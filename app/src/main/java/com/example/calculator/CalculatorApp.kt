package com.example.calculator

import android.app.Application
import com.google.firebase.FirebaseApp

class CalculatorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
