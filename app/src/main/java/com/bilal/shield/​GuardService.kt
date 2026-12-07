package com.bilal.shield

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.text.Normalizer
import java.util.Locale

class GuardService : AccessibilityService() {

    companion object {
        private const val COOLDOWN_MS = 2000L // تأخير بسيط لمنع التكرار السريع
        private const val OWN_PACKAGE = "com.bilal.shield"

        // قائمة الكلمات المحظورة الشاملة
        private val BLOCKED_WORDS = setOf(
            "porn", "sex", "xxx", "nude", "nsfw", "hentai", "erotic", "onlyfans",
            "naked", "boobs", "breasts", "lingerie", "underwear", "bikini",
            "سكس", "اباحي", "جنس", "عري", "nikah", "ثدي", "مشهوات", "ملابس داخلية",
            "ثدي النساء", "انواع ثدي نساء", "نساء مشلحات", "نساء عاريات",
            "صورة نساء بملابس داخلية", "صور عارية", "محتوى جنسي", "فيديو جنسي", "افلام للكبار",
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
        )
    }

    data class Entry(val norm: String, val compact: String, val collapsed: String?, val collapsedCompact: String?)

    private var wordEntries: List<Entry>? = null
    private var sheikhPlayer: MediaPlayer? = null
    private var lastActionTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        ensurePrepared()
        sheikhPlayer = MediaPlayer.create(this, R.raw.sheikh_reminder)
        
        val info = serviceInfo ?: AccessibilityServiceInfo()
        info.eventTypes = AccessibilityEvent.TYPES_ALL_MASK
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
        info.flags = AccessibilityServiceInfo.DEFAULT or AccessibilityServiceInfo.FLAG_REQUEST_ENHANCED_WEB_ACCESSIBILITY
        info.notificationTimeout = 0
        serviceInfo = info
        
        checkDeviceAdminProtection()
    }

    private fun checkDeviceAdminProtection() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminComponent = ComponentName(this, MyAdminReceiver::class.java)
        if (dpm != null && !dpm.isAdminActive(adminComponent)) {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, 
                    "يجب تفعيل هذه الصلاحية لمنع حذف التطبيق أثناء فترة التعافي.")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
    }

    private fun ensurePrepared() {
        if (wordEntries != null) return
        wordEntries = BLOCKED_WORDS.map { makeEntry(it, true) }
    }

    private fun makeEntry(raw: String, allowCollapse: Boolean): Entry {
        val norm = normalize(raw)
        val compact = compactLetters(norm)
        var collapsed: String? = null
        var collapsedCompact: String? = null
        if (allowCollapse) {
            val c = collapse(norm)
            if (c.length >= 3) {
                collapsed = c
                collapsedCompact = compactLetters(c)
            }
        }
        return Entry(norm, compact, collapsed, collapsedCompact)
    }

    private fun normalize(text: String?): String {
        if (text == null) return ""
        var t = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFKC)
        t = t.replace(Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060\\uFEFF]"), "")
        t = t.replace("\u0640", "").replace(Regex("[أإآ]"), "ا").replace('ى', 'ي')
             .replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        t = t.replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        return t.trim()
    }

    private fun compactLetters(normalized: String) = normalized.replace(Regex("[^\\p{L}\\p{N}]"), "")
    private fun collapse(text: String) = text.replace(Regex("(.)\\1+"), "$1")
    
    private fun containsStandalonePhrase(text: String, target: String): Boolean {
        if (target.isEmpty() || text.isEmpty()) return false
        var index = text.indexOf(target)
        while (index >= 0) {
            val end = index + target.length
            val leftOk = (index == 0) || !text[index - 1].isLetterOrDigit()
            val rightOk = (end == text.length) || !text[end].isLetterOrDigit()
            if (leftOk && rightOk) return true
            index = text.indexOf(target, index + 1)
        }
        return false
    }

    private fun matchEntry(e: Entry, t: Array<String>, tc: Array<String>): Boolean {
        for (i in 0..1) {
            if (containsStandalonePhrase(t[i], e.norm)) return true
            if (e.compact.isNotEmpty() && tc[i] == e.compact) return true
        }
        if (e.collapsed != null) {
            for (i in 2..3) {
                if (containsStandalonePhrase(t[i], e.collapsed)) return true
                if (e.collapsedCompact?.isNotEmpty() == true && tc[i] == e.collapsedCompact) return true
            }
        }
        return false
    }

    fun isBlocked(search: String?): Boolean {
        if (search == null) return false
        ensurePrepared()
        val n = normalize(search)
        if (n.isEmpty()) return false
        
        val l = n.replace('0','o').replace('1','i').replace('3','e')
                 .replace('4','a').replace('5','s').replace('7','t')
        
        val t = arrayOf(n, l, collapse(n), collapse(l))
        val tc = t.map { compactLetters(it) }.toTypedArray()

        return wordEntries?.any { matchEntry(it, t, tc) } == true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (isIgnoredPackage(event.packageName)) return
        
        // منع التكرار السريع للأحداث
        if (SystemClock.elapsedRealtime() - lastActionTime < COOLDOWN_MS) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED -> {
                val textToCheck = extractEventText(event)
                if (isBlocked(textToCheck) || checkFocusedField(false)) handleViolation()
            }
            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                event.source?.let { source ->
                    val contentDesc = source.contentDescription?.toString()?.lowercase() ?: ""
                    val text = source.text?.toString()?.lowercase() ?: ""
                    val isSearchButton = contentDesc.contains("search") || 
                                         text.contains("بحث") || 
                                         text.contains("go") || 
                                         source.className.toString().contains("ImageButton")
                    
                    if (isSearchButton && checkFocusedField(false)) {
                        handleViolation()
                    }
                    source.recycle()
                }
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                if (checkFocusedField(false)) handleViolation()
            }
        }
    }

    private fun handleViolation() {
        lastActionTime = SystemClock.elapsedRealtime()
        
        // 1. تشغيل الصوت فوراً
        try {
            sheikhPlayer?.let {
                it.reset()
                sheikhPlayer = MediaPlayer.create(this, R.raw.sheikh_reminder).apply {
                    setAudioStreamType(AudioManager.STREAM_MUSIC)
                    start()
                }
            }
        } catch (e: Exception) { e.printStackTrace() }

        // 2. مسح النص في الخانة النشطة
        checkFocusedField(true)

        // 3. الخروج الناعم للتطبيق الرئيسي (بدون قفل شاشة)
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun extractEventText(event: AccessibilityEvent): String {
        val sb = StringBuilder()
        event.text?.forEach { cs ->
            if (!cs.isNullOrEmpty()) {
                if (sb.isNotEmpty()) sb.append(" ")
                sb.append(cs)
            }
        }
        event.source?.let { src ->
            val srcText = src.text?.toString()
            src.recycle()
            if (!srcText.isNullOrEmpty() && (sb.isEmpty() || !sb.toString().contains(srcText))) {
                sb.append(" ").append(srcText)
            }
        }
        return sb.toString()
    }

    private fun isIgnoredPackage(pkg: CharSequence?) = pkg?.toString() == OWN_PACKAGE

    private fun checkFocusedField(clear: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        try {
            if (isIgnoredPackage(root.packageName)) return false
            val f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
            try {
                if (f.isPassword) return false
                val t = f.text?.toString()
                if (t != null && isBlocked(t)) {
                    if (clear && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        val args = Bundle().apply {
                            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "")
                        }
                        f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                    }
                    return true
                }
            } finally { f.recycle() }
        } finally { root.recycle() }
        return false
    }

    override fun onDestroy() {
        super.onDestroy()
        sheikhPlayer?.release()
    }

    override fun onInterrupt() {}
}
