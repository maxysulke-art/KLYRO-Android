package com.example

import android.app.Application
import android.util.Log
import com.example.downloader.YoutubeDlEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class KlyroApplication : Application() {
  private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    applicationScope.launch {
      try {
        YoutubeDlEngine.initialize(this@KlyroApplication)
        runCatching { YoutubeDlEngine.updateStable(this@KlyroApplication) }
          .onFailure { Log.w(TAG, "yt-dlp stable update failed; bundled version remains available.", it) }
      } catch (error: Exception) {
        Log.e(TAG, "Downloader engine initialization failed.", error)
      }
    }
  }

  private companion object {
    const val TAG = "KLYRO"
  }
}
