package com.bilal.shield;

import java.net.URLDecoder;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * محرك كشف الكلمات المحظورة (بدون أي اعتماد على أندرويد).
 *
 * الخطوات:
 *  1) توحيد النص: حروف صغيرة، حذف التشكيل والتطويل والرموز المخفية، توحيد الألف والياء والتاء المربوطة، أرقام عربية -> إنجليزية.
 *  2) تقطيع النص إلى كلمات (tokens) ومطابقة كل كلمة بـ HashSet (سريع جداً).
 *  3) يتعامل مع: الجمع، "ال/بال/لل" في بداية الكلمة العربية، تكرار الحروف (sexxxx)،
 *     الأرقام والرموز بدل الحروف (s3x, p0rn, $ex)، الحروف المتباعدة (s e x / p.o.r.n)،
 *     والروابط المشفّرة (%D8%B3...).
 *  4) العبارات (أسماء، جمل) تُطابق ككلمات متتالية، وكنص ملصوق إذا كانت طويلة.
 *
 * لإضافة أو حذف كلمة: عدّل مصفوفة ENTRIES فقط.
 */
public final class BlockMatcher {

    private static final String[] ENTRIES = {
            // كلمات إنجليزية عامة
            "porn", "sex", "xxx", "nude", "nsfw", "hentai", "erotic", "onlyfans",
            "naked", "boobs", "breasts", "lingerie", "underwear", "bikini",
            "sexy", "horny", "tits", "pussy", "dildo", "milf", "blowjob", "handjob",
            "creampie", "gangbang", "fetish", "bdsm", "camgirl", "nudity", "orgasm",
            "masturbation", "masturbate", "pornhub", "xvideos", "xnxx", "xhamster",
            "redtube", "youporn", "brazzers",

            // كلمات عربية عامة
            "سكس", "اباحي", "جنس", "عري", "nikah", "ثدي", "مشهوات", "ملابس داخلية",
            "سكسي", "اباحية", "اباحيات", "بورن", "بورنو", "سحاق", "لواط",
            "شرموطة", "قحبة", "عاهرة", "طيز", "ممحونة", "ممحون", "عارية", "عاريات",
            "مقاطع جنسية",

            // العبارات العربية المحددة
            "ثدي النساء", "انواع ثدي نساء", "نساء مشلحات", "نساء عاريات",
            "صورة نساء بملابس داخلية", "صور عارية", "محتوى جنسي", "فيديو جنسي", "افلام للكبار",

            // أسماء مشاهير الإباحية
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
    };

    // جذوع إنجليزية: أي كلمة تبدأ بها تُحظر (pornhub, pornography, masturbation ...)
    private static final String[] STEMS = {
            "porn", "xvideo", "xnxx", "xhamster", "hentai", "erotic", "masturbat", "onlyfan"
    };

    // بدايات عربية شائعة تُزال قبل المطابقة (الجنس، بالسكس، للعري ...)
    private static final String[] AR_PREFIXES = {
            "\u0648\u0627\u0644", // وال
            "\u0628\u0627\u0644", // بال
            "\u0643\u0627\u0644", // كال
            "\u0641\u0627\u0644", // فال
            "\u0644\u0644",       // لل
            "\u0627\u0644",       // ال
            "\u0628",             // ب
            "\u0644",             // ل
            "\u0648"              // و
    };

    private static final int NEEDLE_MIN_LEN = 8;

    private final Set<String> words = new HashSet<>();
    private final List<String[]> phrases = new ArrayList<>();
    private final List<String> needles = new ArrayList<>();

    public BlockMatcher() {
        for (String raw : ENTRIES) addEntry(raw);
    }

    private void addEntry(String raw) {
        List<String> toks = tokenize(normalize(raw));
        if (toks.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        for (String t : toks) sb.append(t);
        String compact = sb.toString();
        if (toks.size() == 1) words.add(compact);
        else phrases.add(toks.toArray(new String[0]));
        if (compact.length() >= NEEDLE_MIN_LEN) needles.add(compact);
    }

    // ============ الواجهة العامة ============

    public boolean isBlocked(String raw) {
        if (raw == null || raw.isEmpty()) return false;
        if (matches(raw)) return true;
        if (raw.indexOf('%') >= 0 || raw.indexOf('+') >= 0) {
            try {
                String dec = URLDecoder.decode(raw, "UTF-8");
                if (!dec.equals(raw) && matches(dec)) return true;
            } catch (Exception ignored) {
                // نص غير قابل لفك الترميز: نكتفي بالفحص الأصلي
            }
        }
        return false;
    }

    // ============ المطابقة ============

    private boolean matches(String raw) {
        String base = normalize(raw);
        if (base.isEmpty()) return false;
        if (checkVariant(base)) return true;

        String runs = collapseRuns(base);
        if (!runs.equals(base) && checkVariant(runs)) return true;

        String leet = leet(base);
        if (!leet.equals(base)) {
            if (checkVariant(leet)) return true;
            String leetRuns = collapseRuns(leet);
            if (!leetRuns.equals(leet) && checkVariant(leetRuns)) return true;
        }
        return false;
    }

    private boolean checkVariant(String text) {
        List<String> tokens = tokenize(text);
        int n = tokens.size();
        if (n == 0) return false;

        // 1) كلمة بكلمة
        for (String t : tokens) if (matchToken(t)) return true;

        // 2) حروف متباعدة: "s e x" / "p.o.r.n" / "س ك س"
        StringBuilder run = new StringBuilder();
        int runLen = 0;
        for (int i = 0; i <= n; i++) {
            String t = i < n ? tokens.get(i) : null;
            if (t != null && t.length() == 1) {
                run.append(t);
                runLen++;
            } else {
                if (runLen >= 3 && matchToken(run.toString())) return true;
                run.setLength(0);
                runLen = 0;
            }
        }

        // 3) عبارات (أسماء وجمل) ككلمات متتالية
        for (String[] ph : phrases) if (containsSequence(tokens, ph)) return true;

        // 4) نص ملصوق للعبارات/الكلمات الطويلة (miakhalifa, مايا_خليفة)
        StringBuilder sb = new StringBuilder();
        for (String t : tokens) sb.append(t);
        String compact = sb.toString();
        for (String needle : needles) if (compact.contains(needle)) return true;

        return false;
    }

    private boolean matchToken(String t) {
        int n = t.length();
        if (n < 3) return false;
        if (words.contains(t)) return true;
        if (isRepeatOf(t, 'x')) return true; // xxx, xxxxx

        for (String stem : STEMS) if (t.startsWith(stem)) return true;

        for (String p : AR_PREFIXES) {
            if (n > p.length() + 2 && t.startsWith(p) && words.contains(t.substring(p.length()))) return true;
        }

        // أرقام في آخر الكلمة: sex18, porn69, xxx2024
        int end = n;
        while (end > 0 && Character.isDigit(t.charAt(end - 1))) end--;
        if (end < n && end >= 3 && matchToken(t.substring(0, end))) return true;

        if (n >= 4) {
            if (t.endsWith("es") && words.contains(t.substring(0, n - 2))) return true;
            if (t.endsWith("s") && words.contains(t.substring(0, n - 1))) return true;
            if (t.charAt(n - 1) == t.charAt(n - 2) && words.contains(t.substring(0, n - 1))) return true;
        }
        return false;
    }

    private static boolean containsSequence(List<String> tokens, String[] phrase) {
        int n = tokens.size();
        int m = phrase.length;
        for (int i = 0; i + m <= n; i++) {
            boolean ok = true;
            for (int j = 0; j < m; j++) {
                if (!tokens.get(i + j).equals(phrase[j])) { ok = false; break; }
            }
            if (ok) return true;
        }
        return false;
    }

    private static boolean isRepeatOf(String t, char ch) {
        for (int i = 0; i < t.length(); i++) if (t.charAt(i) != ch) return false;
        return true;
    }

    // ============ أدوات النص ============

    public static String normalize(String s) {
        if (s == null) return "";
        s = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            // رموز مخفية
            if ((c >= '\u200B' && c <= '\u200F') || (c >= '\u202A' && c <= '\u202E')
                    || c == '\u2060' || c == '\uFEFF') continue;
            // تطويل وتشكيل
            if (c == '\u0640') continue;
            if ((c >= '\u064B' && c <= '\u065F') || c == '\u0670') continue;
            switch (c) {
                case '\u0623': case '\u0625': case '\u0622': case '\u0671':
                    c = '\u0627'; break; // أ إ آ ٱ -> ا
                case '\u0649': case '\u0626': case '\u06CC':
                    c = '\u064A'; break; // ى ئ ی -> ي
                case '\u0629':
                    c = '\u0647'; break; // ة -> ه
                case '\u0624':
                    c = '\u0648'; break; // ؤ -> و
                case '\u06A9':
                    c = '\u0643'; break; // ک -> ك
                default:
                    break;
            }
            if (c >= '\u0660' && c <= '\u0669') c = (char) ('0' + (c - '\u0660'));
            else if (c >= '\u06F0' && c <= '\u06F9') c = (char) ('0' + (c - '\u06F0'));
            sb.append(c);
        }
        return sb.toString().trim();
    }

    private static List<String> tokenize(String s) {
        List<String> out = new ArrayList<>();
        int start = -1;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isLetterOrDigit(s.charAt(i))) {
                if (start < 0) start = i;
            } else if (start >= 0) {
                out.add(s.substring(start, i));
                start = -1;
            }
        }
        if (start >= 0) out.add(s.substring(start));
        return out;
    }

    // أي حرف مكرر 3 مرات أو أكثر يصبح حرفاً واحداً (sexxxx -> sex)
    private static String collapseRuns(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            int j = i + 1;
            while (j < s.length() && s.charAt(j) == c) j++;
            int run = j - i;
            if (run >= 3 && Character.isLetter(c)) {
                sb.append(c);
            } else {
                for (int k = 0; k < run; k++) sb.append(c);
            }
            i = j;
        }
        return sb.toString();
    }

    // أرقام/رموز بدل حروف + حروف سيريلية مشابهة للاتينية
    private static String leet(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '0': c = 'o'; break;
                case '1': c = 'i'; break;
                case '3': c = 'e'; break;
                case '4': c = 'a'; break;
                case '5': c = 's'; break;
                case '7': c = 't'; break;
                case '@': c = 'a'; break;
                case '$': c = 's'; break;
                case '\u0430': c = 'a'; break; // а
                case '\u0435': c = 'e'; break; // е
                case '\u043E': c = 'o'; break; // о
                case '\u0440': c = 'p'; break; // р
                case '\u0441': c = 'c'; break; // с
                case '\u0445': c = 'x'; break; // х
                case '\u0443': c = 'y'; break; // у
                case '\u0456': c = 'i'; break; // і
                default: break;
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
