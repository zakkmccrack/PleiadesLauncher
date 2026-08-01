package com.example.pleiadeslauncher

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.text.method.ScrollingMovementMethod
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import com.example.pleiadeslauncher.databinding.ActivityMainBinding
import android.service.notification.NotificationListenerService
import android.util.Log
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.OnLifecycleEvent
import androidx.core.net.toUri

class NotiService : NotificationListenerService()


class MainActivity : ComponentActivity() {
    private lateinit var binding: ActivityMainBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        val view = binding.root
        setContentView(view)
        binding.errOutput.movementMethod = ScrollingMovementMethod()
        resetCmdLine()

        if (!hasNotificationAccess(this)) {
            openPermissions()
        }


    }

    override fun onStart() {
        super.onStart()

        val m = getSystemService<MediaSessionManager>()!!
        val component = ComponentName(this, NotiService::class.java)
        val sessions = m.getActiveSessions(component)
        sessions.forEach { controller ->
            val metadata = controller?.metadata ?: return@forEach
            binding.Audio.text = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            val artBitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: metadata.getBitmap(
                MediaMetadata.METADATA_KEY_ART)
            if (artBitmap != null){
                binding.coverImage.setImageBitmap(artBitmap)
            }
        }
    }

    private fun resetCmdLine() {
        binding.cmdLine.setText("_> ")
        binding.cmdLine.setSelection(binding.cmdLine.text.toString().length)
        binding.cmdLine.requestFocus()
    }

    private fun cmdText(newOutput: String) {
        binding.errOutput.text = "\n> $newOutput"
    }

    private fun hasNotificationAccess(context: Context): Boolean {
        return Settings.Secure.getString(
            context.applicationContext.contentResolver,
            "enabled_notification_listeners"
        ).contains(context.applicationContext.packageName)
    }

    private fun openPermissions() {
        try {
            val settingsIntent =
                Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
            startActivity(settingsIntent)
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_ENTER -> {
                val command = binding.cmdLine.text.toString().removePrefix("_> ").trim();
                if(command.isNotEmpty()){
                    if(command == "clear"){
                        resetCmdLine()
                    }
                    else if(command == "list"){
                        val pkg = (packageManager.getInstalledPackages(PackageManager.GET_META_DATA))
                        var out = ""
                        for (pack in pkg ) {
                            if(packageManager.getLaunchIntentForPackage(pack.packageName) != null) {
                                out += ("\n\nInstalled package :" + pack.packageName);
                                out += ("\nLaunch Activity :" + packageManager.getLaunchIntentForPackage(
                                    pack.packageName
                                ));
                            }
                        }
                        cmdText(out)
                        resetCmdLine()
                    }
                    else{
                        launchApp(command)
                        resetCmdLine()
                    }
                }
                true
            }
            else -> super.onKeyUp(keyCode, event)
        }
    }

    private fun launchApp(query: String) {
        val pm = packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        val launchableApps = installedApps.filter { appInfo ->
            pm.getLaunchIntentForPackage(appInfo.packageName) != null
        }

        val match = launchableApps.firstOrNull { appInfo ->
            pm.getApplicationLabel(appInfo).toString().equals(query, ignoreCase = true)
        } ?: launchableApps.firstOrNull { appInfo ->
            pm.getApplicationLabel(appInfo).toString().contains(query, ignoreCase = true) ||
                    appInfo.packageName.contains(query, ignoreCase = true)
        }

        if (match != null) {
            startActivity(pm.getLaunchIntentForPackage(match.packageName))
        } else {
            cmdText("Nessuna app trovata per: \"$query\"")
        }
    }
}