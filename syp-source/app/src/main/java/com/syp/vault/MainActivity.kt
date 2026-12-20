package com.syp.vault

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.fragment.app.FragmentActivity

class MainActivity : FragmentActivity() {
    private lateinit var app: App
    private var stopAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        app = App(applicationContext)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (app.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
                SypTheme { Root(app, this@MainActivity) }
            }
        }
    }
    override fun onStop() { super.onStop(); stopAt = System.currentTimeMillis() }
    override fun onStart() {
        super.onStart()
        if (stopAt > 0 && app.unlocked && app.lockMin > 0 && System.currentTimeMillis() - stopAt > app.lockMin * 60000L) app.lock()
    }
}
