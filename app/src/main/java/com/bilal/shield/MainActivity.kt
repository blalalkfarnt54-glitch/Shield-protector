package com.bilal.shield

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    companion object {
        private const val REQUEST_CODE_ENABLE_ADMIN = 1
        private const val REQUEST_CODE_OVERLAY = 2
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val title = TextView(this).apply {
            text = "Shield Protector - درع الحماية"
            textSize = 24f
            setPadding(50, 100, 50, 50)
        }
        
        val btnStart = Button(this).apply {
            text = "تفعيل الحماية الكاملة"
            setOnClickListener { enableFullProtection() }
        }
        
        setContentView(title)
        (window.decorView as android.view.ViewGroup).addView(btnStart)
        
        checkPermissions()
    }

    private fun checkPermissions() {
        val dpm = getSystemService(DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminComponent = ComponentName(this, MyAdminReceiver::class.java)
        if (dpm != null && !dpm.isAdminActive(adminComponent)) {
            enableFullProtection()
        }
    }

    private fun enableFullProtection() {
        val adminComponent = ComponentName(this, MyAdminReceiver::class.java)
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, 
                "هذا التطبيق يحتاج لهذه الصلاحية لمنع حذفه أثناء فترة التعافي.")
        }
        startActivityForResult(intent, REQUEST_CODE_ENABLE_ADMIN)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_ENABLE_ADMIN && resultCode == RESULT_OK) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (!Settings.canDrawOverlays(this)) {
                    val overlayIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"))
                    startActivityForResult(overlayIntent, REQUEST_CODE_OVERLAY)
                } else {
                    startGuardService()
                }
            } else {
                startGuardService()
            }
        }
    }

    private fun startGuardService() {
        val serviceIntent = Intent(this, GuardService::class.java)
        startService(serviceIntent)
        Toast.makeText(this, "تم تفعيل الحماية بنجاح! الله يعينك ويثبتك.", Toast.LENGTH_LONG).show()
        finish()
    }
}
