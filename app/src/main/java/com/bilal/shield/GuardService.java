package com.bilal.shield;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class GuardService extends AccessibilityService {

    private static final boolean DEBUG = true;
    private static final long BASE_LOCK_TIME = 10 * 1000L; 
    private static final String PHRASE = "وَأَمَّا مَنْ خَافَ مَقَامَ رَبِّهِ وَنَهَى النَّفْسَ عَنِ الْهَوَىٰ فَإِنَّ الْجَنَّةَ هِيَ الْمَأْوَىٰ";
    private static final long COOLDOWN_MS = 3000L;
    private static final long SCAN_INTERVAL_MS = 500L;
    private static final int MAX_SCAN_NODES = 400;
    private static final int MAX_SCAN_DEPTH = 25;
    private static final String OWN_PACKAGE = "com.bilal.shield";

    // ==========================================
    // قائمة الكلمات المحظورة الشاملة (تمت إضافتها كلها)
    // ==========================================
    private static final Set<String> BLOCKED_WORDS = new HashSet<>(Arrays.asList(
            // كلمات إنجليزية عامة
            "porn", "sex", "xxx", "nude", "nsfw", "hentai", "erotic", "onlyfans",
            "naked", "boobs", "breasts", "lingerie", "underwear", "bikini",
            
            // كلمات عربية عامة
            "سكس", "اباحي", "جنس", "عري", "nikah", "ثدي", "مشهوات", "ملابس داخلية",
            
            // العبارات العربية المحددة التي طلبتها
            "ثدي النساء", "انواع ثدي نساء", "نساء مشلحات", "نساء عاريات", 
            "صورة نساء بملابس داخلية", "صور عارية", "محتوى جنسي", "فيديو جنسي", "افلام للكبار",
            
            // أسماء مشاهير الإباحية (القائمة الكاملة)
            "مايا خليفا", "مايا خليفة", "ميا خليفة", "mia khalifa",
            "آسيا كاريرا", "آنا مالي", "آني سبرينكل", "آير فورس إيمي", "أبريل أونيل",
            "أبيلا دينجر", "أريا جيوفاني", "أريانا جولي", "أريانا ماري", "أسا أكيرا",
            "أشلين بروك", "ألكسيس أموري", "أليكسس تكساس", "أنيكا ألبريت", "أوجوست أميس",
            "أورورا سنو", "أوليفيا أولافلي", "أونا زي", "إلا دارلينغ", "إناري فاشس",
            "إنديا سامر", "إيفا أنجلينا", "استاسي فالنتاين", "اليكسيس فورد", "امبير لين",
            "بامبي وودز", "براندي لاف", "بري أولسون", "بريتانى أوكونيل", "بوبي ستار",
            "بوني روتن", "بيبي جونز", "بيفرلي لين", "بيني باكس",
            "تارا لين فوكس", "تامي لين سيتش", "تريستان تاورمينو", "تريسي لوردز", "تريسيا ديفيريو",
            "تشيلسي تشارمز", "توري بلاك", "توري لان", "توري ويلز", "تيرا باتريك",
            "تيرا وراي", "تيري ويجل", "جادا فاير", "جايدن جيمس", "جوانا أنجيل",
            "جورجينا سبيلفين", "جوليا آن", "جولييت أندرسون", "جيا دارلينغ", "جيانا لين",
            "جيانا مايكلز", "جيسي آندروز", "جيسي جين", "جيسيكا جايمس", "جيسيكا دريك",
            "جينا بريسلي", "جينا جيمسون", "جينا هيز", "جينافيف جولي", "جينجر لين",
            "دارسي دولتشي", "دانا دي أرموند", "دانا فسبولي", "داني دانييلس", "ديتا فون تيسي",
            "راشيل روكس أس أس", "رايلي ريد", "رايلي ستيل", "روبي جيويل",
            "ريمي لاكرويكس", "ساشا غري", "سافانا سامسون", "سامانثا سانت", "ساني ليون",
            "ستورمي دانيالز", "سكين دايموند", "سونرايس آدامز",
            "سوني لاين", "شانيل بريستون", "شاي لوف", "شايلا لافو",
            "شونا ليني", "شيري سانت كلير", "شيلي لوبن", "عليا جانين",
            "غلوريا ليونارد", "فانيسا بلو", "فانيسا دل ريو", "فرح أبراهام", "فيكتوريا زدروك",
            "كابري اندرسون", "كارتر كروز", "كارمن لوفانا", "كاغني لين كارتر", "كاندي كين",
            "كايتلين أشلي", "كايدن كروس", "كروتني جوماز", "كلو جونز", "كلوي شيري",
            "كندرا سندرلاند", "كيتين ناتيفيداد", "كيرا ريد", "كيسي كالفيرت", "كيلي ماكارتي",
            "كيمبرلي كين", "كيندرا لوست", "لورين فيليبس", "ليز تايلر", "ليزا آن",
            "ليزلي زين", "ليكسي لوف", "ليندا لوفليس", "مادي أوريلي", "ماديسون يانغ",
            "مارلين تشامبرز", "مونيك ألكساندر", "ميا مالكوفا", "ميتلاند وارد", "ميشيل مايلين",
            "ناعومي بانكس", "نونام جين", "نيكول أنيستون", "نيكي تايلر", "نيكي هانتر",
            "نينا مرسيدس", "نينا هارتلي", "هايلي بيج", "هيثر هنتر", "هيلاري سكوت"
    ));

    private static class Entry {
        final String norm, compact, collapsed, collapsedCompact;
        Entry(String n, String c, String cl, String cc) {
            this.norm = n; this.compact = c; this.collapsed = cl; this.collapsedCompact = cc;
        }
    }

    private List<Entry> wordEntries;
    private WindowManager windowManager;
    private LinearLayout lockView;
    private TextView msgView;
    private CountDownTimer timer;
    private boolean locked = false;
    private long lastLockEndTime = 0L;
    private int scanBudget = 0;
    private long lastScanTime = 0L;
    private MediaPlayer sheikhPlayer;
    
    private int violationCount = 0;
    private long lastViolationTime = 0;

    // ينشئ مشغل الصوت بالاسم؛ إذا الملف غير موجود يرجع null ولا ينهار البناء
    private MediaPlayer createReminderPlayer() {
        try {
            int resId = getResources().getIdentifier("sheikh_reminder", "raw", getPackageName());
            if (resId != 0) return MediaPlayer.create(this, resId);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        ensurePrepared();
        sheikhPlayer = createReminderPlayer();
        
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPES_ALL_MASK;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags = AccessibilityServiceInfo.DEFAULT | AccessibilityServiceInfo.FLAG_REQUEST_ENHANCED_WEB_ACCESSIBILITY;
        info.notificationTimeout = 0;
        setServiceInfo(info);
        
        checkDeviceAdminProtection();
    }

    private void checkDeviceAdminProtection() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName adminComponent = new ComponentName(this, MyAdminReceiver.class);
        if (dpm != null && !dpm.isAdminActive(adminComponent)) {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, 
                "يجب تفعيل هذه الصلاحية لمنع حذف التطبيق أثناء فترة التعافي.");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        }
    }

    private void ensurePrepared() {
        if (wordEntries != null) return;
        List<Entry> words = new ArrayList<>();
        for (String w : BLOCKED_WORDS) words.add(makeEntry(w, true));
        wordEntries = words;
    }

    private Entry makeEntry(String raw, boolean allowCollapse) {
        String norm = normalize(raw);
        String compact = compactLetters(norm);
        String collapsed = null, collapsedCompact = null;
        if (allowCollapse) {
            String c = collapse(norm);
            if (c.length() >= 3) { collapsed = c; collapsedCompact = compactLetters(c); }
        }
        return new Entry(norm, compact, collapsed, collapsedCompact);
    }

    private String normalize(String text) {
        if (text == null) return "";
        text = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFKC);
        text = text.replaceAll("[\\u200B-\\u200F\\u202A-\\u202E\\u2060\\uFEFF]", "");
        text = text.replace("\u0640", "").replaceAll("[أإآ]", "ا").replace('ى', 'ي')
                   .replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي');
        text = text.replaceAll("[\\u064B-\\u065F\\u0670]", "");
        return text.trim();
    }

    private String compactLetters(String normalized) { return normalized.replaceAll("[^\\p{L}\\p{N}]", ""); }
    private String collapse(String text) { return text.replaceAll("(.)\\1+", "$1"); }
    
    private boolean containsStandalonePhrase(String text, String target) {
        if (target.isEmpty() || text.isEmpty()) return false;
        int index = text.indexOf(target);
        while (index >= 0) {
            int end = index + target.length();
            boolean leftOk = (index == 0) || !Character.isLetterOrDigit(text.charAt(index - 1));
            boolean rightOk = (end == text.length()) || !Character.isLetterOrDigit(text.charAt(end));
            if (leftOk && rightOk) return true;
            index = text.indexOf(target, index + 1);
        }
        return false;
    }

    private boolean matchEntry(Entry e, String[] t, String[] tc) {
        for (int i = 0; i < 2; i++) {
            if (containsStandalonePhrase(t[i], e.norm)) return true;
            if (!e.compact.isEmpty() && tc[i].equals(e.compact)) return true;
        }
        if (e.collapsed != null) {
            for (int i = 2; i < 4; i++) {
                if (containsStandalonePhrase(t[i], e.collapsed)) return true;
                if (!e.collapsedCompact.isEmpty() && tc[i].equals(e.collapsedCompact)) return true;
            }
        }
        return false;
    }

    public boolean isBlocked(String search) {
        if (search == null) return false;
        ensurePrepared();
        String n = normalize(search);
        if (n.isEmpty()) return false;
        
        String l = n.replace('0','o').replace('1','i').replace('3','e')
                    .replace('4','a').replace('5','s').replace('7','t');
        
        String[] t = {n, l, collapse(n), collapse(l)};
        String[] tc = new String[4];
        for (int i = 0; i < 4; i++) tc[i] = compactLetters(t[i]);

        for (Entry e : wordEntries) if (matchEntry(e, t, tc)) return true;
        return false;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || locked) return;
        if (isIgnoredPackage(event.getPackageName())) return;
        if (SystemClock.elapsedRealtime() - lastLockEndTime < COOLDOWN_MS) return;

        int type = event.getEventType();

        if (type == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED || 
            type == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED) {
            String textToCheck = extractEventText(event);
            if (isBlocked(textToCheck) || checkFocusedField(false)) {
                startLock();
            }
            return;
        }

        if (type == AccessibilityEvent.TYPE_VIEW_CLICKED) {
            AccessibilityNodeInfo source = event.getSource();
            if (source != null) {
                String contentDesc = source.getContentDescription() != null ? 
                                     source.getContentDescription().toString().toLowerCase() : "";
                String text = source.getText() != null ? 
                              source.getText().toString().toLowerCase() : "";
                
                boolean isSearchButton = contentDesc.contains("search") || 
                                         text.contains("بحث") || 
                                         text.contains("go") || 
                                         source.getClassName().toString().contains("ImageButton");
                
                if (isSearchButton) {
                    if (checkFocusedField(false)) {
                        startLock();
                        source.recycle();
                        return;
                    }
                }
                source.recycle();
            }
        }

        if (type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            long now = SystemClock.elapsedRealtime();
            if (now - lastScanTime < SCAN_INTERVAL_MS) return;
            lastScanTime = now;
            if (checkFocusedField(false)) startLock();
        }
    }

    private String extractEventText(AccessibilityEvent event) {
        StringBuilder sb = new StringBuilder();
        if (event.getText() != null) {
            for (CharSequence cs : event.getText()) {
                if (cs != null && cs.length() > 0) {
                    if (sb.length() > 0) sb.append(" ");
                    sb.append(cs);
                }
            }
        }
        AccessibilityNodeInfo src = event.getSource();
        if (src != null) {
            CharSequence srcText = src.getText();
            src.recycle();
            if (srcText != null && srcText.length() > 0) {
                String srcStr = srcText.toString();
                if (sb.length() == 0 || !sb.toString().contains(srcStr)) {
                    sb.append(" ").append(srcStr);
                }
            }
        }
        return sb.toString();
    }

    private boolean isIgnoredPackage(CharSequence pkg) {
        if (pkg == null) return false;
        String p = pkg.toString();
        return p.equals(OWN_PACKAGE);
    }

    private boolean checkFocusedField(boolean clear) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        try {
            if (isIgnoredPackage(root.getPackageName())) return false;
            AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            if (f == null) return false;
            try {
                if (f.isPassword()) return false;
                CharSequence t = f.getText();
                if (t != null && isBlocked(t.toString())) {
                    if (clear && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        Bundle args = new Bundle();
                        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "");
                        f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
                    }
                    return true;
                }
            } finally { f.recycle(); }
            return false;
        } finally { root.recycle(); }
    }

    private void startLock() {
        long now = SystemClock.elapsedRealtime();
        if (now - lastViolationTime < 300000) violationCount++;
        else violationCount = 1;
        lastViolationTime = now;
        
        long dynamicLockTime = BASE_LOCK_TIME * Math.max(1, violationCount);

        try {
            if (sheikhPlayer != null) sheikhPlayer.release();
            sheikhPlayer = createReminderPlayer();
            if (sheikhPlayer != null) sheikhPlayer.start();
        } catch (Exception e) { e.printStackTrace(); }

        locked = true;
        showOverlayScreen(lockText(dynamicLockTime));

        if (timer != null) timer.cancel();
        timer = new CountDownTimer(dynamicLockTime, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (msgView != null) msgView.setText(lockText(millisUntilFinished));
            }
            @Override
            public void onFinish() { finishLock(); }
        }.start();
    }

    private void finishLock() {
        locked = false;
        lastLockEndTime = SystemClock.elapsedRealtime();
        removeOverlayScreen();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            checkFocusedField(true);
            performGlobalAction(GLOBAL_ACTION_HOME);
        }, 400);
    }

    private String lockText(long millisLeft) {
        long totalSeconds = (millisLeft + 999) / 1000;
        return String.format(Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60);
    }

    private void showOverlayScreen(final String initialText) {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (lockView != null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && 
                !Settings.canDrawOverlays(GuardService.this)) return;
            try {
                windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
                lockView = new LinearLayout(GuardService.this);
                lockView.setBackgroundColor(Color.parseColor("#0B3D2E"));
                lockView.setGravity(Gravity.CENTER);
                lockView.setOrientation(LinearLayout.VERTICAL);

                TextView phraseView = new TextView(GuardService.this);
                phraseView.setText(PHRASE);
                phraseView.setTextColor(Color.parseColor("#F5D78E"));
                phraseView.setTextSize(26);
                phraseView.setGravity(Gravity.CENTER);
                phraseView.setPadding(48, 0, 48, 48);
                lockView.addView(phraseView);

                msgView = new TextView(GuardService.this);
                msgView.setText(initialText);
                msgView.setTextColor(Color.WHITE);
                msgView.setTextSize(40);
                msgView.setGravity(Gravity.CENTER);
                lockView.addView(msgView);

                int layoutFlag = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE;

                WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        layoutFlag,
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                        PixelFormat.TRANSLUCENT);

                windowManager.addView(lockView, params);
            } catch (Exception e) {
                lockView = null; msgView = null;
            }
        });
    }

    private void removeOverlayScreen() {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (lockView != null && windowManager != null) {
                try { windowManager.removeView(lockView); } catch (Exception ignored) {}
                lockView = null; msgView = null;
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
        if (sheikhPlayer != null) sheikhPlayer.release();
        removeOverlayScreen();
    }

    @Override
    public void onInterrupt() {}
}
