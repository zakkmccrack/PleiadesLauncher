package com.example.pleiadeslauncher

import android.content.pm.PackageManager
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import com.example.pleiadeslauncher.databinding.ActivityMainBinding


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
    }

    private fun resetCmdLine() {
        binding.cmdLine.setText("_> ")
        binding.cmdLine.setSelection(binding.cmdLine.text.toString().length)
        binding.cmdLine.requestFocus()
    }

    private fun cmdText(newOutput: String) {
        binding.errOutput.text = "\n> $newOutput"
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