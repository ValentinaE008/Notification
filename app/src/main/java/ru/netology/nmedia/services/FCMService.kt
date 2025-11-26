package ru.netology.nmedia.services

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.random.Random

@SuppressLint("MissingFirebaseInstanceTokenRefresh")
class FCMService : FirebaseMessagingService() {

    private val action = "action"
    private val content = "content"
    private val gson = Gson()
    private val channelId = "remote"

    override fun onCreate() {
        super.onCreate()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Remote Notifications"
            val descriptionText = "Notifications from server"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        message.data[action]?.let { actionValue ->
            when (actionValue) {
                "NEW_POST" -> {
                    try {
                        val newPost = gson.fromJson(message.data[content], ActionNewPost::class.java)
                        handleNewPost(newPost)
                    } catch (e: JsonSyntaxException) {
                        Log.e("FCM_json_error", "JSON error: ${e.message}")
                    }
                }
                "LIKE" -> {
                    try {
                        val like = gson.fromJson(message.data[content], ActionLike::class.java)
                        handleLike(like)
                    } catch (e: JsonSyntaxException) {
                        Log.e("FCM_json_error", "JSON error: ${e.message}")
                    }
                }
                else -> {
                    Log.e("FCM_error", "Unknown action: $actionValue")
                }
            }
        }
    }

    private fun handleNewPost(newPost: ActionNewPost) {
        CoroutineScope(Dispatchers.IO).launch {
            val notification = NotificationCompat.Builder(this@FCMService, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("${newPost.author} опубликовал новый пост")
                .setContentText(newPost.postText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(newPost.postText))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.checkSelfPermission(
                    this@FCMService,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.w("FCM_permission", "No permission to send notifications")
                return@launch
            }
            NotificationManagerCompat.from(this@FCMService)
                .notify(Random.nextInt(100_000), notification)
        }
    }

    private fun handleLike(like: ActionLike) {
        CoroutineScope(Dispatchers.IO).launch {
            val notification = NotificationCompat.Builder(this@FCMService, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Someone liked your post")
                .setContentText("Your post was liked by ${like.userName}")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.checkSelfPermission(
                    this@FCMService,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.w("FCM_permission", "No permission to send notifications")
                return@launch
            }
            NotificationManagerCompat.from(this@FCMService)
                .notify(Random.nextInt(100_000), notification)
        }
    }

    data class ActionNewPost(
        val postId: Long,
        val author: String,
        val postText: String,
        val timestamp: String
    )

    data class ActionLike(
        val userId: Int,
        val userName: String,
        val postId: Int,
        val postAuthor: String
    )
}