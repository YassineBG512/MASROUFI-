package com.example.config

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

object FirebaseConfig {

  @Volatile private var configuredFirestore: FirebaseFirestore? = null

  fun isFirebaseConfigured(context: Context): Boolean {
    return try {
      val dbId = context.getString(R.string.firestore_database_id).trim()
      val webClientId = context.getString(R.string.default_web_client_id).trim()
      dbId.isNotEmpty() &&
        webClientId.isNotEmpty() &&
        !dbId.contains("remixed", ignoreCase = true) &&
        !webClientId.contains("placeholder", ignoreCase = true)
    } catch (_: Exception) {
      false
    }
  }

  fun getFirestore(context: Context): FirebaseFirestore {
    configuredFirestore?.let { return it }
    synchronized(this) {
      configuredFirestore?.let { return it }
      val appContext = context.applicationContext
      val databaseId = appContext.getString(R.string.firestore_database_id)
      val instance = FirebaseFirestore.getInstance(databaseId)
      try {
        val cacheSettings = PersistentCacheSettings.newBuilder().build()
        val settings =
          FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(cacheSettings)
            .build()
        instance.firestoreSettings = settings
      } catch (e: IllegalStateException) {
        Log.w("FirebaseConfig", "Firestore settings already applied: ${e.message}")
      }
      configuredFirestore = instance
      return instance
    }
  }
}
