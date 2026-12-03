package com.example

import android.app.Application
import com.example.data.local.BeHisabiDatabase
import com.example.data.repository.TransactionRepository
import com.example.ui.theme.ThemePreferences

class BeHisabiApplication : Application() {
    val database: BeHisabiDatabase by lazy { BeHisabiDatabase.getInstance(this) }
    val repository: TransactionRepository by lazy { TransactionRepository(database) }
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }
}
