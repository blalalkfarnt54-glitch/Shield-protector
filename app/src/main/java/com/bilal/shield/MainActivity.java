package com.bilal.shield;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int REQUEST_CODE_ENABLE_ADMIN = 1;
    private static final int REQUEST_CODE_OVERLAY = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        TextView title = new TextView(this);
        title.setText("Shield Protector - درع الحماية");
        title.setTextSize(24);
        title.setPadding(50, 100, 50, 50);
        
        Button btnStart = new Button(this);
        btnStart.setText("تفعيل الحماية الكاملة");
        btnStart.setOnClickListener(v -> enableFullProtection());
        
        setContentView(title);
        ((android.view.ViewGroup) getWindow().getDecorView()).addView(btnStart);
        
        checkPermissions();
    }

    private void checkPermissions() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        ComponentName adminComponent = new ComponentName(this, MyAdminReceiver.class);
        
        if (dpm != null && !dpm.isAdminActive(adminComponent)) {
            enableFullProtection();
        }
    }

    private void enableFullProtection() {
        ComponentName adminComponent = new ComponentName(this, MyAdminReceiver.class);
        Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
        intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, 
            "هذا التطبيق يحتاج لهذه الصلاحية لمنع حذفه أثناء فترة التعافي.");
        startActivityForResult(intent, REQUEST_CODE_ENABLE_ADMIN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_ENABLE_ADMIN && resultCode == RESULT_OK) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (!Settings.canDrawOverlays(this)) {
                    Intent overlayIntent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivityForResult(overlayIntent, REQUEST_CODE_OVERLAY);
                } else {
                    startGuardService();
                }
            } else {
                startGuardService();
            }
        }
    }

    private void startGuardService() {
        Intent serviceIntent = new Intent(this, GuardService.class);
        startService(serviceIntent);
        Toast.makeText(this, "تم تفعيل الحماية بنجاح! الله يعينك ويثبتك.", Toast.LENGTH_LONG).show();
        finish();
    }
}
