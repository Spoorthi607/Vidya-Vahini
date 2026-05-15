package com.mindmatrix.vidyavahini

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class VidyaVahiniApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (FirebaseApp.getApps(this).isNotEmpty() || !isFirebaseConfigured()) return

        val options = FirebaseOptions.Builder()
            .setApiKey(BuildConfig.FIREBASE_API_KEY)
            .setApplicationId(BuildConfig.FIREBASE_APP_ID)
            .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
            .setDatabaseUrl(BuildConfig.FIREBASE_DATABASE_URL)
            .setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
            .build()

        FirebaseApp.initializeApp(this, options)
    }
}

fun isFirebaseConfigured(): Boolean {
    return BuildConfig.FIREBASE_API_KEY != "YOUR_FIREBASE_WEB_API_KEY" &&
        BuildConfig.FIREBASE_APP_ID != "1:1234567890:android:replace_me" &&
        (BuildConfig.FIREBASE_DATABASE_URL.contains("firebaseio.com") ||
            BuildConfig.FIREBASE_DATABASE_URL.contains("firebasedatabase.app"))
}
