package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.media.ImageCompressor
import com.example.data.remote.CloudPortalClient
import com.example.data.repository.ServicioSocialRepository
import com.example.notifications.NotificationHelper
import com.example.util.NetworkMonitor
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val cloudPortalClient = CloudPortalClient(okHttpClient)

    private val database: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "cecyte_portal_db"
    ).build()

    private val sessionPreferences = SessionPreferences(context.applicationContext)
    private val imageCompressor = ImageCompressor(context.applicationContext)
    val notificationHelper = NotificationHelper(context.applicationContext)
    val networkMonitor = NetworkMonitor(context.applicationContext)

    val repository = ServicioSocialRepository(
        context = context.applicationContext,
        cloudClient = cloudPortalClient,
        dao = database.portalDao(),
        prefs = sessionPreferences,
        imageCompressor = imageCompressor,
        notificationHelper = notificationHelper,
        networkMonitor = networkMonitor
    )
}
