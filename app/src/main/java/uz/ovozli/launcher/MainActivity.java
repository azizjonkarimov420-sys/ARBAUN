package uz.ovozli.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int REQ_VOICE = 101;

    // ---------- Ilova ma'lumoti ----------
    static class AppItem {
        String label;
        String norm;
        String pkg;
        String cls;
        ResolveInfo ri;
        boolean game;
    }

    // ---------- Buyruqlar ----------
    static final int CMD_CAMERA = 1, CMD_DIAL = 2, CMD_GAMES = 3, CMD_SMS = 4, CMD_CONTACTS = 5,
            CMD_GALLERY = 6, CMD_BROWSER = 7, CMD_MUSIC = 8, CMD_SETTINGS = 9, CMD_CALC = 10,
            CMD_MAPS = 11, CMD_EMAIL = 12, CMD_CALENDAR = 13, CMD_ALARM = 14, CMD_ALL = 15;

    static final Object[][] COMMANDS = {
            {CMD_ALL, new String[]{"hamma ilova", "barcha ilova", "hamma dastur", "barcha dastur", "ilovalar", "dasturlar", "prilojeniya", "menu", "menyu", "all apps"}},
            {CMD_GAMES, new String[]{"o'yin", "oyin", "game", "igra", "igri", "игра", "игры"}},
            {CMD_CAMERA, new String[]{"kamera", "camera", "kamira", "камера", "surat ol", "rasmga ol", "foto"}},
            {CMD_DIAL, new String[]{"zvonok", "zvanok", "zvonit", "zvanit", "zvon", "звонок", "qo'ng'iroq", "qongiroq", "qongroq", "telefon", "телефон", "call", "dial", "nomer ter", "raqam ter"}},
            {CMD_SMS, new String[]{"sms", "смс", "xabar", "habar", "soobsheni", "message"}},
            {CMD_CONTACTS, new String[]{"kontakt", "contact", "контакт"}},
            {CMD_GALLERY, new String[]{"galereya", "galerey", "gallery", "галерея", "rasmlar", "suratlar"}},
            {CMD_BROWSER, new String[]{"brauzer", "browser", "браузер", "internet", "интернет"}},
            {CMD_MUSIC, new String[]{"musiqa", "muzika", "music", "музыка", "qo'shiq", "qoshiq"}},
            {CMD_SETTINGS, new String[]{"sozlama", "nastroyk", "nastroik", "настройк", "settings"}},
            {CMD_CALC, new String[]{"kalkulyator", "kalkulator", "calculator", "калькулятор", "hisobla"}},
            {CMD_MAPS, new String[]{"xarita", "harita", "karta", "карта", "map"}},
            {CMD_EMAIL, new String[]{"pochta", "почта", "email", "e-mail", "elektron pochta"}},
            {CMD_CALENDAR, new String[]{"kalendar", "calendar", "календарь", "taqvim"}},
            {CMD_ALARM, new String[]{"budilnik", "будильник", "alarm", "uyg'otkich", "uygotkich", "soat"}},
    };

    // gapdan olib tashlanadigan yordamchi so'zlar
    static final String[] FILLERS = {"och", "oching", "ochib", "ochgin", "ber", "bering", "kerak", "menga", "iltimos",
            "otkroy", "otkrit", "open", "zapusti", "ishga", "tushir", "dasturi", "dasturini", "ilovasi", "ilovasini", "ni", "ilova"};

    private final List<AppItem> apps = new ArrayList<>();
    private final Map<String, Drawable> iconCache = new HashMap<>();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private TextView status;
    private Button setDefaultBtn;
    private SharedPreferences prefs;

    // ===================== UI =====================
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("ovozli", MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.argb(150, 0, 0, 0));
        root.setPadding(dp(16), dp(48), dp(16), dp(24));

        TextClock clock = new TextClock(this);
        clock.setFormat24Hour("HH:mm");
        clock.setFormat12Hour("HH:mm");
        clock.setTextColor(Color.WHITE);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 64);
        clock.setTypeface(Typeface.DEFAULT_BOLD);
        clock.setGravity(Gravity.CENTER);
        root.addView(clock);

        TextClock date = new TextClock(this);
        date.setFormat24Hour("dd.MM.yyyy, EEEE");
        date.setFormat12Hour("dd.MM.yyyy, EEEE");
        date.setTextColor(Color.LTGRAY);
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        date.setGravity(Gravity.CENTER);
        root.addView(date);

        View spacer1 = new View(this);
        root.addView(spacer1, new LinearLayout.LayoutParams(1, 0, 1f));

        // Kichkina mikrofon — oddiy ilova ikonkasiga o'xshab, pastki o'ng burchakda
        LinearLayout micBox = new LinearLayout(this);
        micBox.setOrientation(LinearLayout.VERTICAL);
        micBox.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView mic = new ImageView(this);
        mic.setImageResource(R.drawable.ic_launcher);
        micBox.addView(mic, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView micLabel = new TextView(this);
        micLabel.setText("Ovoz");
        micLabel.setTextColor(Color.WHITE);
        micLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        micLabel.setGravity(Gravity.CENTER);
        micBox.addView(micLabel);
        micBox.setOnClickListener(v -> startListening());
        micBox.setOnLongClickListener(v -> { chooseLanguage(); return true; });

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(20), 0, 0);
        status.setText("Pastdagi 🎤 Ovoz belgisini bosing va ayting:\n\"kamera\", \"zvonok\", \"o'yin\", \"telegram\"...");
        root.addView(status);

        View spacer2 = new View(this);
        root.addView(spacer2, new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER);

        Button allBtn = makeButton("☰  Hamma ilovalar");
        allBtn.setOnClickListener(v -> showAppGrid("Hamma ilovalar", apps, false));
        bottom.addView(allBtn, new LinearLayout.LayoutParams(0, dp(52), 1f));

        setDefaultBtn = makeButton("🏠  Asosiy ekran qilish");
        setDefaultBtn.setOnClickListener(v -> openHomeSettings());
        LinearLayout.LayoutParams sdLp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        sdLp.leftMargin = dp(10);
        bottom.addView(setDefaultBtn, sdLp);

        LinearLayout.LayoutParams micBoxLp = new LinearLayout.LayoutParams(dp(72), ViewGroup.LayoutParams.WRAP_CONTENT);
        micBoxLp.leftMargin = dp(10);
        bottom.addView(micBox, micBoxLp);

        root.addView(bottom, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAppsAsync();
        setDefaultBtn.setVisibility(isDefaultLauncher() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onBackPressed() {
        // Asosiy ekran: orqaga tugmasi hech narsa qilmaydi
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(26));
        bg.setColor(Color.argb(90, 255, 255, 255));
        b.setBackground(bg);
        return b;
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    // ===================== Ilovalar ro'yxati =====================
    private void loadAppsAsync() {
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
            List<AppItem> out = new ArrayList<>();
            for (ResolveInfo ri : list) {
                if (ri.activityInfo == null) continue;
                if (getPackageName().equals(ri.activityInfo.packageName)) continue;
                AppItem a = new AppItem();
                CharSequence l = ri.loadLabel(pm);
                a.label = l == null ? ri.activityInfo.packageName : l.toString();
                a.norm = normalize(a.label);
                a.pkg = ri.activityInfo.packageName;
                a.cls = ri.activityInfo.name;
                a.ri = ri;
                a.game = isGame(ri.activityInfo.applicationInfo, a.pkg);
                out.add(a);
            }
            Collections.sort(out, (x, y) -> x.label.compareToIgnoreCase(y.label));
            ui.post(() -> {
                apps.clear();
                apps.addAll(out);
            });
        }).start();
    }

    @SuppressWarnings("deprecation")
    private boolean isGame(ApplicationInfo ai, String pkg) {
        if (ai == null) return false;
        if (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME) return true;
        if ((ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0) return true;
        String p = pkg.toLowerCase(Locale.ROOT);
        return p.contains(".game") || p.contains("games") || p.contains("puzzle") || p.contains("chess");
    }

    private Drawable iconOf(AppItem a) {
        Drawable d = iconCache.get(a.pkg + "/" + a.cls);
        if (d == null) {
            d = a.ri.loadIcon(getPackageManager());
            iconCache.put(a.pkg + "/" + a.cls, d);
        }
        return d;
    }

    private void launch(AppItem a) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setClassName(a.pkg, a.cls);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
        } catch (Exception e) {
            toast("Ochib bo'lmadi: " + a.label);
        }
    }

    // ===================== Ovoz =====================
    private void startListening() {
        String lang = prefs.getString("lang", "uz-UZ");
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Qaysi ilova kerak?");
        try {
            startActivityForResult(i, REQ_VOICE);
        } catch (ActivityNotFoundException e) {
            status.setText("Ovozni tanish xizmati topilmadi.\nPlay Marketdan \"Google\" ilovasini o'rnating.");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_VOICE) return;
        if (res != RESULT_OK || data == null) {
            status.setText("Eshitilmadi. Yana bir bor bosing.");
            return;
        }
        ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (results == null || results.isEmpty()) {
            status.setText("Eshitilmadi. Yana bir bor bosing.");
            return;
        }
        status.setText("Eshitildi: \"" + results.get(0) + "\"");
        handleSpeech(results);
    }

    private void chooseLanguage() {
        final String[] names = {"O'zbekcha", "Русский", "English"};
        final String[] codes = {"uz-UZ", "ru-RU", "en-US"};
        new AlertDialog.Builder(this)
                .setTitle("Ovoz tili")
                .setItems(names, (d, w) -> {
                    prefs.edit().putString("lang", codes[w]).apply();
                    toast("Til: " + names[w]);
                })
                .show();
    }

    // ===================== Buyruqni tushunish =====================
    private void handleSpeech(List<String> results) {
        List<String> norms = new ArrayList<>();
        for (String r : results) norms.add(normalize(r));

        // 1) Ilova nomi aynan aytilgan bo'lsa (masalan "telegram")
        for (String n : norms) {
            String core = stripFillers(n);
            for (AppItem a : apps) {
                if (a.norm.equals(core) || a.norm.equals(n)) {
                    launch(a);
                    return;
                }
            }
        }

        // 2) Tayyor buyruqlar (kamera, zvonok, o'yin...)
        for (String n : norms) {
            String padded = " " + n + " ";
            for (Object[] cmd : COMMANDS) {
                for (String kw : (String[]) cmd[1]) {
                    String k = normalize(kw);
                    if (k.isEmpty()) continue;
                    boolean hit = k.length() <= 3 ? padded.contains(" " + k + " ") : n.contains(k);
                    if (hit) {
                        runCommand((Integer) cmd[0]);
                        return;
                    }
                }
            }
        }

        // 3) Ilova nomiga o'xshash so'z
        AppItem best = null;
        double bestScore = 0;
        for (String n : norms) {
            String core = stripFillers(n);
            if (core.isEmpty()) continue;
            for (AppItem a : apps) {
                double s = score(core, a.norm);
                if (s > bestScore) {
                    bestScore = s;
                    best = a;
                }
            }
        }
        if (best != null && bestScore >= 0.6) {
            launch(best);
            return;
        }

        status.setText("\"" + results.get(0) + "\" — bunday ilova topilmadi.\nYana urinib ko'ring.");
    }

    private double score(String spoken, String label) {
        if (label.isEmpty()) return 0;
        if (label.length() >= 3 && spoken.contains(label)) return 0.95;
        if (spoken.length() >= 3 && label.contains(spoken)) return 0.9;
        double best = similarity(spoken, label);
        // har bir so'zni alohida solishtirish
        for (String w : spoken.split(" ")) {
            if (w.length() < 3) continue;
            best = Math.max(best, similarity(w, label));
            for (String lw : label.split(" ")) {
                if (lw.length() >= 4) best = Math.max(best, similarity(w, lw) * 0.95);
            }
        }
        return best;
    }

    private static double similarity(String a, String b) {
        int max = Math.max(a.length(), b.length());
        if (max == 0) return 1;
        return 1.0 - (double) levenshtein(a, b) / max;
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + c);
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }

    private static String stripFillers(String n) {
        StringBuilder sb = new StringBuilder();
        for (String w : n.split(" ")) {
            boolean filler = false;
            for (String f : FILLERS) if (w.equals(f)) { filler = true; break; }
            if (!filler && !w.isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(w);
            }
        }
        return sb.toString();
    }

    // Kirill -> lotin, kichik harf, tutuq belgilarini olib tashlash
    static String normalize(String s) {
        if (s == null) return "";
        s = s.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case 'а': sb.append('a'); break;
                case 'б': sb.append('b'); break;
                case 'в': sb.append('v'); break;
                case 'г': case 'ғ': sb.append('g'); break;
                case 'д': sb.append('d'); break;
                case 'е': case 'э': sb.append('e'); break;
                case 'ё': sb.append("yo"); break;
                case 'ж': sb.append('j'); break;
                case 'з': sb.append('z'); break;
                case 'и': case 'ы': sb.append('i'); break;
                case 'й': sb.append('y'); break;
                case 'к': sb.append('k'); break;
                case 'қ': sb.append('q'); break;
                case 'л': sb.append('l'); break;
                case 'м': sb.append('m'); break;
                case 'н': sb.append('n'); break;
                case 'о': case 'ў': sb.append('o'); break;
                case 'п': sb.append('p'); break;
                case 'р': sb.append('r'); break;
                case 'с': sb.append('s'); break;
                case 'т': sb.append('t'); break;
                case 'у': sb.append('u'); break;
                case 'ф': sb.append('f'); break;
                case 'х': sb.append('x'); break;
                case 'ҳ': sb.append('h'); break;
                case 'ц': sb.append("ts"); break;
                case 'ч': sb.append("ch"); break;
                case 'ш': case 'щ': sb.append("sh"); break;
                case 'ю': sb.append("yu"); break;
                case 'я': sb.append("ya"); break;
                case 'ъ': case 'ь': break;
                case '\'': case '`': case 'ʻ': case 'ʼ': case '’': case '‘': break;
                default:
                    if (Character.isLetterOrDigit(c)) sb.append(c);
                    else sb.append(' ');
            }
        }
        return sb.toString().replaceAll("\\s+", " ").trim();
    }

    // ===================== Buyruqlarni bajarish =====================
    private void runCommand(int cmd) {
        switch (cmd) {
            case CMD_ALL:
                showAppGrid("Hamma ilovalar", apps, false);
                break;
            case CMD_GAMES:
                List<AppItem> games = new ArrayList<>();
                for (AppItem a : apps) if (a.game) games.add(a);
                if (games.isEmpty()) {
                    toast("Topilmadi");
                    showAppGrid("Hamma ilovalar", apps, false);
                } else if (games.size() == 1) {
                    launch(games.get(0));
                } else {
                    showAppGrid("🎮 O'yinlar", games, false);
                }
                break;
            case CMD_CAMERA:
                startSafe(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Kamera");
                break;
            case CMD_DIAL:
                startSafe(new Intent(Intent.ACTION_DIAL), "Telefon");
                break;
            case CMD_SMS:
                startCategory(Intent.CATEGORY_APP_MESSAGING, "SMS");
                break;
            case CMD_CONTACTS:
                startCategory(Intent.CATEGORY_APP_CONTACTS, "Kontaktlar");
                break;
            case CMD_GALLERY:
                startCategory(Intent.CATEGORY_APP_GALLERY, "Galereya");
                break;
            case CMD_BROWSER:
                startCategory(Intent.CATEGORY_APP_BROWSER, "Brauzer");
                break;
            case CMD_MUSIC:
                startCategory(Intent.CATEGORY_APP_MUSIC, "Musiqa");
                break;
            case CMD_SETTINGS:
                startSafe(new Intent(Settings.ACTION_SETTINGS), "Sozlamalar");
                break;
            case CMD_CALC:
                startCategory(Intent.CATEGORY_APP_CALCULATOR, "Kalkulyator");
                break;
            case CMD_MAPS:
                startCategory(Intent.CATEGORY_APP_MAPS, "Xarita");
                break;
            case CMD_EMAIL:
                startCategory(Intent.CATEGORY_APP_EMAIL, "Pochta");
                break;
            case CMD_CALENDAR:
                startCategory(Intent.CATEGORY_APP_CALENDAR, "Kalendar");
                break;
            case CMD_ALARM:
                startSafe(new Intent(AlarmClock.ACTION_SHOW_ALARMS), "Budilnik");
                break;
        }
    }

    private void startCategory(String category, String name) {
        startSafe(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category), name);
    }

    private void startSafe(Intent i, String name) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            // Topilmasa — nomi bo'yicha qidiramiz
            String n = normalize(name);
            for (AppItem a : apps) {
                if (a.norm.contains(n)) { launch(a); return; }
            }
            toast(name + " ilovasi topilmadi");
        }
    }

    // ===================== Asosiy ekran (launcher) =====================
    private boolean isDefaultLauncher() {
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo ri = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        return ri != null && ri.activityInfo != null && getPackageName().equals(ri.activityInfo.packageName);
    }

    private void openHomeSettings() {
        toast("Ro'yxatdan \"ARBAUN\"ni tanlang");
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) { }
        }
    }

    // ===================== Ilovalar to'ri (grid) =====================
    private void showAppGrid(String title, List<AppItem> source, boolean withSearch) {
        final Dialog d = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(Color.parseColor("#111827"));
        box.setPadding(dp(12), dp(24), dp(12), dp(12));

        TextView t = new TextView(this);
        t.setText("ARBAUN");
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(4), 0, 0, dp(12));
        box.addView(t);

        final List<AppItem> shown = new ArrayList<>(source);
        final AppAdapter adapter = new AppAdapter(shown);

        if (withSearch) {
            EditText search = new EditText(this);
            search.setHint("Qidirish...");
            search.setHintTextColor(Color.GRAY);
            search.setTextColor(Color.WHITE);
            search.setSingleLine(true);
            search.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                public void onTextChanged(CharSequence s, int a, int b, int c) { }
                public void afterTextChanged(Editable e) {
                    String q = normalize(e.toString());
                    shown.clear();
                    for (AppItem a : source) if (q.isEmpty() || a.norm.contains(q)) shown.add(a);
                    adapter.notifyDataSetChanged();
                }
            });
            box.addView(search);
        }

        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(dp(14));
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((p, v, pos, id) -> {
            d.dismiss();
            launch(shown.get(pos));
        });
        grid.setOnItemLongClickListener((p, v, pos, id) -> {
            // Uzoq bosilsa: ilova haqida (o'chirish shu yerda)
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + shown.get(pos).pkg));
                startActivity(i);
            } catch (Exception ignored) { }
            return true;
        });
        box.addView(grid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button close = makeButton("✕  Yopish");
        close.setOnClickListener(v -> d.dismiss());
        box.addView(close, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        d.setContentView(box);
        d.show();
    }

    private class AppAdapter extends BaseAdapter {
        final List<AppItem> list;

        AppAdapter(List<AppItem> l) { list = l; }

        public int getCount() { return list.size(); }

        public Object getItem(int p) { return list.get(p); }

        public long getItemId(int p) { return p; }

        public View getView(int pos, View convert, ViewGroup parent) {
            LinearLayout cell;
            ImageView iv;
            TextView tv;
            if (convert == null) {
                Context c = MainActivity.this;
                cell = new LinearLayout(c);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                iv = new ImageView(c);
                iv.setId(1);
                cell.addView(iv, new LinearLayout.LayoutParams(dp(52), dp(52)));
                tv = new TextView(c);
                tv.setId(2);
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                tv.setGravity(Gravity.CENTER);
                tv.setMaxLines(2);
                cell.addView(tv);
            } else {
                cell = (LinearLayout) convert;
            }
            iv = cell.findViewById(1);
            tv = cell.findViewById(2);
            AppItem a = list.get(pos);
            iv.setImageDrawable(iconOf(a));
            tv.setText("ARBAUN");
            return cell;
        }
    }
}
