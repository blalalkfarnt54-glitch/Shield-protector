package com.bilal.shield;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

public class MyAdminReceiver extends DeviceAdminReceiver {

    @Override
    public CharSequence onDisableRequested(Context context, Intent intent) {
        return "تنبيه: إيقاف هذه الحماية يعني فتح الباب أمام العودة للعادة. تذكّر لماذا بدأت.";
    }
}
