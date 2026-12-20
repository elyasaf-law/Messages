package il.smsai;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.provider.Telephony;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

public class SmsAiActivity extends Activity {
    static final String[] URLS = {
        "https://aistudio.google.com/apikey", "https://console.anthropic.com/settings/keys",
        "https://platform.openai.com/api-keys", "https://openrouter.ai/keys", "https://console.groq.com/keys",
        "https://cloud.cerebras.ai", "https://console.mistral.ai/api-keys",
        "https://platform.deepseek.com/api_keys", "https://console.x.ai"};
    static final boolean[] FREE = {true, false, false, true, true, true, false, false, false};
    static final String[] PERMS = {Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE};
    static final String[][] CMDS = {
        {"הוראות", "כל הפקודות. עובד לכולם."},
        {"מודלים", "רשימת המודלים ומספריהם. עובד לכולם."},
        {"מודל 6", "מחליף מודל רק עבור המספר ששלח. לא משפיע על אחרים."},
        {"מודל", "איזה מודל פעיל עבורך."},
        {"רמה 1", "תשובה קצרה מאוד. רמה 2 רגילה, רמה 3 מפורטת. אישי לכל מספר."},
        {"גמרא", "מדליק או מכבה מצב גמרא. אישי לכל מספר."},
        {"אני יוצא מתל אביב\nרוצה להגיע לירושלים", "מסלולי תחבורה ציבורית בלי AI. אפשר להוסיף שורה: יוצא בשעה 18:30 או רוצה להגיע בשעה 18:30."},
        {"הוסף 0501234567", "מנהל בלבד: הוספת מספר, והוא מקבל הודעת הצטרפות."},
        {"הסר 0501234567", "מנהל בלבד: הסרת מספר."},
        {"מורשים", "מנהל בלבד: רשימת המספרים."},
        {"מפתח gemini המפתח", "מנהל בלבד: שמירת מפתח AI."},
        {"תחילית .", "מנהל בלבד: קביעת תחילית. תחילית כבוי לביטול."},
        {"מודל כללי 6", "מנהל בלבד: מודל ברירת מחדל לכולם."},
        {"השב לכולם כן", "מנהל בלבד: לענות גם למי שלא ברשימה (לא = ביטול)."},
        {"שקט כן", "מנהל בלבד: מצב שקט (לא = ביטול)."},
        {"מגבלה 40", "מנהל בלבד: מקסימום שאלות לשעה לכל מספר."},
        {"סטטוס", "מנהל בלבד: סיכום ההגדרות."}};

    static final int BG = 0xFF101214, SURF = 0xFF202326, EDGE = 0xFF282C30, LINE = 0xFF34383C, BLUE = 0xFF1599EE,
            MUTED = 0xFFAEB4BB, WHITE = 0xFFF3F4F5, GREEN = 0xFF4BD878, LBLUE = 0xFF4BA8F5, GOLD = 0xFFE8B72E, RED = 0xFFF87171;
    static final String[] SHORT = {"Gemini", "Claude", "OpenAI", "OpenRouter", "Groq", "Cerebras", "Mistral", "DeepSeek", "xAI Grok"};
    static final boolean[] PFREE = {true, false, false, true, true, false, false, true, false};
    static final int[] PCOL = {0xFF4285F4, 0xFFD97757, 0xFF10A37F, 0xFF6366F1, 0xFFF55036, 0xFFE8742B, 0xFFFA520F, 0xFF4D6BFE, 0xFF5A6068};
    static final String[] TITLES = {"SMS AI", "מספרים מורשים", "ספקי AI", "הגדרות מודלים", "פקודות מהירות ועזרה"};
    static final int[] DEF_ORDER = {6, 3, 4, 9, 5, 1, 2, 7, 8, 10, 11, 12, 13, 14};

    LinearLayout content, bottom;
    ScrollView scroll;
    TextView title, leftBtn, rightBtn;
    LinearLayout[] navItems = new LinearLayout[4];
    TextView[] navIco = new TextView[4];
    TextView[] navTxt = new TextView[4];
    int page = 0;
    float dens;

    int dp(float v) { return (int) (v * dens + 0.5f); }

    GradientDrawable box(int fill, int stroke, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(r));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    TextView tv(String t, float sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        return v;
    }

    LinearLayout vert() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout horiz() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    LinearLayout.LayoutParams lpm(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    LinearLayout card(float pad) {
        LinearLayout c = horiz();
        c.setBackground(box(SURF, EDGE, 12));
        c.setPadding(dp(pad), dp(pad), dp(pad), dp(pad));
        return c;
    }

    TextView pill(String t, int bg, int fg, float sp) {
        TextView v = tv(t, sp, fg, false);
        v.setBackground(box(bg, 0, 12));
        v.setPadding(dp(9), dp(3), dp(9), dp(3));
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        return v;
    }

    void add(LinearLayout p, View v, int l, int t, int r, int b) { p.addView(v, lpm(-1, -2, l, t, r, b)); }

    void divider(LinearLayout p) {
        View d = new View(this);
        d.setBackgroundColor(LINE);
        p.addView(d, lp(-1, dp(1)));
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    AlertDialog.Builder dlg() { return new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert); }

    // ---------- custom views ----------
    static class Sw extends View {
        boolean on;
        Runnable change;
        float d;
        Sw(Context c, boolean on, Runnable ch) {
            super(c);
            this.on = on;
            this.change = ch;
            d = c.getResources().getDisplayMetrics().density;
            setOnClickListener(v -> { this.on = !this.on; invalidate(); if (change != null) change.run(); });
        }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension((int) (42 * d), (int) (24 * d)); }
        @Override protected void onDraw(android.graphics.Canvas c) {
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            p.setColor(on ? 0xFF1599EE : 0xFF3B3F43);
            c.drawRoundRect(0, 0, 42 * d, 24 * d, 12 * d, 12 * d, p);
            p.setColor(0xFFFFFFFF);
            float cx = on ? 12 * d : 30 * d;
            c.drawCircle(cx, 12 * d, 9 * d, p);
        }
    }

    static class Robot extends View {
        float d;
        Robot(Context c) { super(c); d = c.getResources().getDisplayMetrics().density; }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension((int) (74 * d), (int) (70 * d)); }
        @Override protected void onDraw(android.graphics.Canvas c) {
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            float s = d * 0.85f;
            float ox = (74 * d - 80 * s) / 2f, oy = 0;
            c.translate(ox, oy);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(3 * s);
            p.setColor(0xFF168FE0);
            c.drawLine(40 * s, 8 * s, 40 * s, 15 * s, p);
            p.setStyle(android.graphics.Paint.Style.FILL);
            c.drawCircle(40 * s, 6 * s, 4 * s, p);
            p.setColor(0xFFD8EAF5);
            c.drawRoundRect(4 * s, 40 * s, 14 * s, 58 * s, 5 * s, 5 * s, p);
            c.drawRoundRect(66 * s, 40 * s, 76 * s, 58 * s, 5 * s, 5 * s, p);
            p.setColor(0xFF8AA8BD);
            c.drawRoundRect(22 * s, 68 * s, 28 * s, 78 * s, 3 * s, 3 * s, p);
            c.drawRoundRect(52 * s, 68 * s, 58 * s, 78 * s, 3 * s, 3 * s, p);
            p.setColor(0xFF8AA8BD);
            c.drawRoundRect(13 * s, 20 * s, 67 * s, 68 * s, 15 * s, 15 * s, p);
            p.setColor(0xFFE8F4FB);
            c.drawRoundRect(14.5f * s, 21.5f * s, 65.5f * s, 66.5f * s, 14 * s, 14 * s, p);
            p.setColor(0xFF173B56);
            c.drawRoundRect(18 * s, 27 * s, 62 * s, 55 * s, 10 * s, 10 * s, p);
            p.setColor(0xFF25AAFF);
            c.drawCircle(30 * s, 41 * s, 5 * s, p);
            c.drawCircle(50 * s, 41 * s, 5 * s, p);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(3 * s);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            p.setColor(0xFF91AEBE);
            android.graphics.Path pa = new android.graphics.Path();
            pa.moveTo(31 * s, 61 * s);
            pa.quadTo(40 * s, 68 * s, 49 * s, 61 * s);
            c.drawPath(pa, p);
        }
    }

    // ---------- state helpers ----------
    String dflt() { return Prefs.get(this, "model", "6").trim(); }

    Models.M modelOf(String num) {
        int k = 6;
        try { k = Integer.parseInt(num.trim()); } catch (Exception e) { }
        return Models.byNum(k);
    }

    Models.M numModel(String n) { return modelOf(Prefs.st(this, n, "model", dflt())); }

    boolean anyKey() {
        for (String p : Models.PROVIDERS) if (!Prefs.get(this, "key_" + p, "").trim().isEmpty()) return true;
        return false;
    }

    List<Integer> order() {
        List<Integer> out = new java.util.ArrayList<>();
        for (String s : Prefs.get(this, "order", "").split(",")) {
            try {
                int k = Integer.parseInt(s.trim());
                if (Models.byNum(k).n == k && !out.contains(k)) out.add(k);
            } catch (Exception e) { }
        }
        for (int k : DEF_ORDER) if (!out.contains(k)) out.add(k);
        return out;
    }

    void saveOrder(List<Integer> l) {
        StringBuilder sb = new StringBuilder();
        for (int k : l) { if (sb.length() > 0) sb.append(","); sb.append(k); }
        Prefs.put(this, "order", sb.toString());
    }

    void pickModel(String title, boolean withDefault, java.util.function.Consumer<String> done) {
        List<String> names = new java.util.ArrayList<>();
        List<String> vals = new java.util.ArrayList<>();
        if (withDefault) { names.add("ברירת מחדל"); vals.add(""); }
        for (Models.M m : Models.ALL) { names.add(m.name); vals.add(String.valueOf(m.n)); }
        dlg().setTitle(title).setItems(names.toArray(new String[0]), (d, i) -> done.accept(vals.get(i))).show();
    }

    void pickLevel(boolean withDefault, java.util.function.Consumer<String> done) {
        List<String> names = new java.util.ArrayList<>();
        List<String> vals = new java.util.ArrayList<>();
        if (withDefault) { names.add("ברירת מחדל"); vals.add(""); }
        names.add("1 - קצרה מאוד"); vals.add("1");
        names.add("2 - מפורטת"); vals.add("2");
        names.add("3 - מורחבת"); vals.add("3");
        dlg().setTitle("רמת תגובה").setItems(names.toArray(new String[0]), (d, i) -> done.accept(vals.get(i))).show();
    }

    String levelName(String l) {
        if (l.equals("1")) return "1 - קצרה מאוד";
        if (l.equals("3")) return "3 - מורחבת";
        return "2 - מפורטת";
    }

    void drop(LinearLayout p, String label, String value, Runnable click) {
        LinearLayout c = card(11);
        c.setMinimumHeight(dp(48));
        LinearLayout t = vert();
        if (label != null) t.addView(tv(label, 12, MUTED, false));
        t.addView(tv(value, 13, WHITE, true));
        c.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        c.addView(tv("⌄", 18, MUTED, false));
        c.setOnClickListener(v -> click.run());
        add(p, c, 0, 5, 0, 5);
    }

    // ---------- permissions / setup (kept from the first version) ----------
    boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }
    boolean permsOk() { return has(PERMS[0]) && has(PERMS[1]) && has(PERMS[2]); }

    boolean notifAccess() {
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(getPackageName());
    }

    boolean battery() {
        try { return getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()); }
        catch (Exception e) { return false; }
    }

    void askPerms() {
        if (permsOk()) { toast("כל ההרשאות מאושרות"); return; }
        if (Prefs.flag(this, "askedperm", false)) {
            Toast.makeText(this, "אשרו בהגדרות: הרשאות, SMS וטלפון", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } else {
            Prefs.setFlag(this, "askedperm", true);
            requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE, Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    void askBattery() {
        try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
    }

    void askDefault() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = getSystemService(RoleManager.class);
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_SMS), 7);
            } else {
                Intent i = new Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);
                i.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, getPackageName());
                startActivityForResult(i, 7);
            }
        } catch (Exception e) {
            Toast.makeText(this, "שגיאה: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { Toast.makeText(this, url, Toast.LENGTH_LONG).show(); }
    }

    void copy(String s) {
        ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("cmd", s));
        toast("הועתק");
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        show(page);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        show(page);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (content != null) show(page);
    }

    // ---------- shell ----------
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dens = getResources().getDisplayMetrics().density;
        LinearLayout outer = vert();
        outer.setBackgroundColor(BG);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        outer.setOnApplyWindowInsetsListener((v, ins) -> {
            v.setPadding(0, ins.getSystemWindowInsetTop(), 0, ins.getSystemWindowInsetBottom());
            return ins;
        });

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(9), 0, dp(9), 0);
        rightBtn = tv("⚙", 22, 0xFFEEEEEE, false);
        rightBtn.setGravity(Gravity.CENTER);
        leftBtn = tv("☰", 22, 0xFFEEEEEE, false);
        leftBtn.setGravity(Gravity.CENTER);
        title = tv("SMS AI", 17, WHITE, true);
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        top.addView(leftBtn, lp(dp(44), dp(47)));
        top.addView(title, new LinearLayout.LayoutParams(0, dp(47), 1f));
        top.addView(rightBtn, lp(dp(44), dp(47)));
        leftBtn.setOnClickListener(v -> show(page == 0 ? 4 : 0));
        rightBtn.setOnClickListener(v -> show(page == 0 ? 3 : 0));
        outer.addView(top, lp(-1, -2));

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        content = vert();
        content.setPadding(dp(12), dp(5), dp(12), dp(10));
        scroll.addView(content, new ViewGroup.LayoutParams(-1, -2));
        outer.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setBackgroundColor(0xFF17191C);
        String[] ic = {"◆", "◉", "✣", "•••"};
        String[] nm = {"בית", "מורשים", "AI", "עוד"};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            LinearLayout it = vert();
            it.setGravity(Gravity.CENTER);
            navIco[i] = tv(ic[i], 19, MUTED, false);
            navIco[i].setGravity(Gravity.CENTER);
            navTxt[i] = tv(nm[i], 10, MUTED, false);
            navTxt[i].setGravity(Gravity.CENTER);
            it.addView(navIco[i], lp(-2, -2));
            it.addView(navTxt[i], lp(-2, -2));
            it.setOnClickListener(v -> show(k == 3 ? 4 : k == 2 ? 2 : k));
            navItems[i] = it;
            bottom.addView(it, new LinearLayout.LayoutParams(0, dp(55), 1f));
        }
        outer.addView(bottom, lp(-1, dp(57)));
        setContentView(outer);
        show(0);
    }

    void show(int k) {
        page = k;
        content.removeAllViews();
        title.setText(TITLES[k]);
        leftBtn.setText(k == 0 ? "☰" : "‹");
        rightBtn.setText(k == 0 ? "⚙" : "→");
        int act = k == 0 ? 0 : k == 1 ? 1 : k == 2 ? 2 : 3;
        for (int i = 0; i < 4; i++) {
            int c = i == act ? 0xFF159CF4 : 0xFFB7BDC3;
            navIco[i].setTextColor(c);
            navTxt[i].setTextColor(c);
        }
        if (k == 0) home();
        else if (k == 1) authorized();
        else if (k == 2) providers();
        else if (k == 3) models();
        else more();
        scroll.scrollTo(0, 0);
    }

    // ---------- pages ----------
    void home() {
        LinearLayout hero = card(11);
        hero.setMinimumHeight(dp(88));
        hero.addView(new Robot(this), lp(dp(74), dp(70)));
        LinearLayout cp = vert();
        cp.setPadding(dp(10), 0, 0, 0);
        cp.addView(tv("תגובה חכמה AI", 15, WHITE, true));
        TextView sub = tv("ענה אוטומטית להודעות SMS\nבעזרת בינה מלאכותית", 11, 0xFFC5C9CD, false);
        sub.setPadding(0, dp(6), 0, 0);
        cp.addView(sub);
        hero.addView(cp, new LinearLayout.LayoutParams(0, -2, 1f));
        add(content, hero, 0, 0, 0, 8);

        LinearLayout tg = card(11);
        tg.setMinimumHeight(dp(45));
        tg.addView(tv("הפעלה אוטומטית של AI", 14, WHITE, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final Sw s1 = new Sw(this, Prefs.flag(this, "enabled", true), null);
        s1.change = () -> { Prefs.setFlag(this, "enabled", s1.on); show(0); };
        tg.addView(s1);
        add(content, tg, 0, 0, 0, 8);

        LinearLayout lab = horiz();
        lab.setPadding(dp(4), 0, dp(4), 0);
        lab.addView(tv("▣", 17, LBLUE, false));
        TextView lt = tv("תחילת הודעה נדרשת", 13, WHITE, false);
        lt.setPadding(dp(8), 0, 0, 0);
        lab.addView(lt);
        add(content, lab, 0, 12, 0, 7);
        EditText pre = new EditText(this);
        pre.setSingleLine(true);
        pre.setText(Prefs.get(this, "prefix", ""));
        pre.setHint("למשל נקודה .");
        pre.setHintTextColor(0xFF6E757B);
        pre.setTextColor(WHITE);
        pre.setTextSize(13);
        pre.setBackground(box(0xFF191B1E, 0xFF3B3F43, 8));
        pre.setPadding(dp(10), dp(8), dp(10), dp(8));
        pre.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        pre.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d) { }
            public void onTextChanged(CharSequence a, int b, int c, int d) { }
            public void afterTextChanged(android.text.Editable e) { Prefs.put(SmsAiActivity.this, "prefix", e.toString().trim()); }
        });
        add(content, pre, 0, 0, 0, 4);

        LinearLayout q = horiz();
        q.setMinimumHeight(dp(54));
        q.setPadding(dp(9), dp(10), dp(9), dp(10));
        LinearLayout qt = vert();
        qt.addView(tv("☾   מצב שקט", 13, WHITE, false));
        qt.addView(tv("הודעות עם התחילית לא יוצגו בהתראות", 10, 0xFFA8AFB6, false));
        q.addView(qt, new LinearLayout.LayoutParams(0, -2, 1f));
        final Sw s2 = new Sw(this, Prefs.flag(this, "quiet", false), null);
        s2.change = () -> {
            if (s2.on && Prefs.get(this, "prefix", "").trim().isEmpty()) {
                s2.on = false; s2.invalidate();
                toast("קודם הגדר תחילית");
                return;
            }
            Prefs.setFlag(this, "quiet", s2.on);
            if (s2.on && !notifAccess()) {
                toast("אשר גישה להתראות עבור האפליקציה");
                try { startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } catch (Exception e) { }
            }
        };
        q.addView(s2);
        content.addView(q, lp(-1, -2));
        divider(content);

        final String[] stt = connStatus();
        LinearLayout cn = horiz();
        cn.setMinimumHeight(dp(54));
        cn.setPadding(dp(9), dp(10), dp(9), dp(10));
        LinearLayout ct = vert();
        ct.addView(tv("●   מצב חיבור", 13, WHITE, false));
        ct.addView(tv(stt[0], 10, stt[1].equals("1") ? GREEN : GOLD, false));
        cn.addView(ct, new LinearLayout.LayoutParams(0, -2, 1f));
        cn.addView(tv("●", 14, stt[1].equals("1") ? GREEN : GOLD, false));
        cn.setOnClickListener(v -> fixConn());
        content.addView(cn, lp(-1, -2));
        divider(content);

        LinearLayout cc = horiz();
        cc.setMinimumHeight(dp(54));
        cc.setPadding(dp(9), dp(10), dp(9), dp(10));
        cc.addView(tv("▥   ספירת תגובות", 13, WHITE, false), new LinearLayout.LayoutParams(0, -2, 1f));
        cc.addView(tv(Prefs.get(this, "count", "0"), 17, 0xFF46A9F7, true));
        content.addView(cc, lp(-1, -2));
        divider(content);

        add(content, logCard(false), 0, 12, 0, 0);
    }

    String[] connStatus() {
        if (!Prefs.flag(this, "enabled", true)) return new String[]{"כבוי - ההפעלה האוטומטית מושבתת", "0"};
        if (!permsOk()) return new String[]{"חסרות הרשאות SMS - לחץ לאישור", "0"};
        if (!Engine.isDefault(this)) return new String[]{"לא אפליקציית ה-SMS הראשית - לחץ להגדרה", "0"};
        if (!anyKey()) return new String[]{"חסר מפתח AI - לחץ להוספה", "0"};
        return new String[]{"מחובר ומוכן", "1"};
    }

    void fixConn() {
        if (!Prefs.flag(this, "enabled", true)) { Prefs.setFlag(this, "enabled", true); show(0); }
        else if (!permsOk()) askPerms();
        else if (!Engine.isDefault(this)) askDefault();
        else if (!anyKey()) show(2);
        else if (!battery()) askBattery();
        else toast("הכול מוכן");
    }

    LinearLayout logCard(boolean full) {
        LinearLayout c = vert();
        c.setBackground(box(SURF, EDGE, 12));
        c.setPadding(dp(11), dp(11), dp(11), dp(11));
        c.addView(tv(full ? "יומן פעילות אחרון" : "⌄   יומן פעילות אחרון", 12, 0xFFEEEEEE, true));
        String[] lines = Prefs.get(this, "log", "").split("\n");
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (String l : lines) {
            if (l.trim().isEmpty()) continue;
            if (n >= (full ? 6 : 8)) break;
            sb.append(l.trim()).append("\n");
            n++;
        }
        TextView t = tv(n == 0 ? "אין פעילות עדיין" : sb.toString().trim(), 11, 0xFFC4C8CC, false);
        t.setLineSpacing(0, 1.4f);
        t.setPadding(0, dp(6), 0, 0);
        c.addView(t);
        c.setOnLongClickListener(v -> {
            dlg().setMessage("למחוק את היומן?").setPositiveButton("מחק", (d, i) -> { Prefs.put(this, "log", ""); show(page); }).setNegativeButton("בטל", null).show();
            return true;
        });
        return c;
    }

    void authorized() {
        TextView sh = tv("רשימת מספרים שמורשים לקבל תשובות AI", 11, 0xFFC0C5CA, false);
        sh.setGravity(Gravity.CENTER);
        add(content, sh, 0, 5, 0, 13);
        final List<String> nums = Prefs.numbers(this);
        for (int i = 0; i < nums.size(); i++) {
            final String n = nums.get(i);
            LinearLayout r = card(10);
            r.setMinimumHeight(dp(55));
            LinearLayout g = vert();
            LinearLayout l1 = horiz();
            l1.addView(tv(n, 13, WHITE, true));
            if (i == 0) {
                TextView pl = pill("מנהל", 0xFF168FE0, 0xFFFFFFFF, 10);
                l1.addView(pl, lpm(-2, -2, 8, 0, 0, 0));
            }
            g.addView(l1);
            TextView ms = tv("מודל: " + numModel(n).name, 10, 0xFFAEB5BB, false);
            ms.setPadding(0, dp(4), 0, 0);
            g.addView(ms);
            r.addView(g, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView tr = tv("🗑", 17, 0xFFD4D8DC, false);
            tr.setPadding(dp(8), dp(3), dp(8), dp(3));
            tr.setOnClickListener(v -> dlg().setMessage("להסיר את " + n + " מהרשימה?")
                    .setPositiveButton("הסר", (d, x) -> {
                        List<String> l = Prefs.numbers(this);
                        l.remove(n);
                        Prefs.setNumbers(this, l);
                        show(1);
                    }).setNegativeButton("בטל", null).show());
            r.addView(tr);
            TextView ch = tv("›", 22, 0xFFD4D8DC, false);
            ch.setPadding(dp(8), 0, dp(4), 0);
            r.addView(ch);
            r.setOnClickListener(v -> numberDialog(n));
            add(content, r, 0, 5, 0, 5);
        }
        TextView ad = tv("+  הוספת מספר", 13, 0xFF4BA8F5, true);
        ad.setGravity(Gravity.CENTER);
        ad.setBackground(box(0, 0xFF3B3F43, 10));
        ad.setOnClickListener(v -> addNumberDialog());
        content.addView(ad, lpm(-1, dp(48), 0, 8, 0, 0));

        TextView gh = tv("הגדרות כלליות למורשים", 12, WHITE, true);
        gh.setGravity(Gravity.CENTER);
        add(content, gh, 0, 26, 0, 12);
        drop(content, "ברירת מחדל למודל", modelOf(dflt()).name, () -> pickModel("מודל ברירת מחדל", false, v -> { Prefs.put(this, "model", v); show(1); }));
        drop(content, "רמת תגובה", levelName(Prefs.get(this, "level", "2")), () -> pickLevel(false, v -> { Prefs.put(this, "level", v); show(1); }));
        drop(content, "מגבלת שאלות לשעה (לכל מספר)", Prefs.get(this, "limit", "40"), () -> {
            final EditText e = new EditText(this);
            e.setInputType(InputType.TYPE_CLASS_NUMBER);
            e.setText(Prefs.get(this, "limit", "40"));
            dlg().setTitle("מגבלה לשעה (0 = ללא הגבלה)").setView(e)
                    .setPositiveButton("שמור", (d, i) -> { String t = e.getText().toString().trim(); Prefs.put(this, "limit", t.isEmpty() ? "40" : t); show(1); })
                    .setNegativeButton("בטל", null).show();
        });
        LinearLayout al = card(11);
        al.setMinimumHeight(dp(48));
        al.addView(tv("השב גם למספרים שאינם ברשימה", 12, WHITE, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final Sw s3 = new Sw(this, Prefs.flag(this, "all", false), null);
        s3.change = () -> Prefs.setFlag(this, "all", s3.on);
        al.addView(s3);
        add(content, al, 0, 5, 0, 5);
    }

    void addNumberDialog() {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_PHONE);
        e.setHint("05XXXXXXXX");
        dlg().setTitle("הוספת מספר מורשה").setView(e)
                .setPositiveButton("הוסף", (d, i) -> {
                    String n = Prefs.norm(e.getText().toString());
                    if (n.length() < 9) { toast("מספר לא תקין"); return; }
                    List<String> l = Prefs.numbers(this);
                    if (l.contains(n)) { toast("המספר כבר ברשימה"); return; }
                    l.add(n);
                    Prefs.setNumbers(this, l);
                    show(1);
                }).setNegativeButton("בטל", null).show();
    }

    void numberDialog(final String n) {
        String[] it = {"מודל למספר: " + numModel(n).name, "רמת תגובה: " + levelName(Prefs.st(this, n, "level", Prefs.get(this, "level", "2"))),
                "מצב גמרא: " + (Prefs.st(this, n, "gemara", "0").equals("1") ? "דלוק" : "כבוי")};
        dlg().setTitle(n).setItems(it, (d, i) -> {
            if (i == 0) pickModel("מודל עבור " + n, true, v -> { Prefs.setSt(this, n, "model", v.isEmpty() ? dflt() : v); show(page); });
            else if (i == 1) pickLevel(true, v -> { Prefs.setSt(this, n, "level", v.isEmpty() ? Prefs.get(this, "level", "2") : v); show(page); });
            else { Prefs.setSt(this, n, "gemara", Prefs.st(this, n, "gemara", "0").equals("1") ? "0" : "1"); show(page); }
        }).show();
    }

    void providers() {
        TextView sh = tv("בחר ספק AI והזן מפתח API", 11, 0xFFC0C5CA, false);
        sh.setGravity(Gravity.CENTER);
        add(content, sh, 0, 5, 0, 13);
        for (int i = 0; i < 9; i++) {
            final int k = i;
            LinearLayout r = card(10);
            r.setMinimumHeight(dp(55));
            r.addView(dot(SHORT[i], PCOL[i], 34), lp(dp(34), dp(34)));
            LinearLayout nm = vert();
            nm.setPadding(dp(9), 0, dp(6), 0);
            LinearLayout l1 = horiz();
            l1.addView(tv(SHORT[i], 13, WHITE, false));
            l1.addView(PFREE[i] ? pill("חינם", 0xFF168FE0, 0xFFFFFFFF, 10) : pill("בתשלום", GOLD, 0xFF151515, 9), lpm(-2, -2, 6, 0, 0, 0));
            nm.addView(l1);
            boolean has = !Prefs.get(this, "key_" + Models.PROVIDERS[i], "").trim().isEmpty();
            TextView lk = tv(has ? "מפתח הוגדר ✓  |  הנפק מפתח" : "הנפק מפתח", 10, has ? GREEN : 0xFF55AEF7, false);
            lk.setPadding(0, dp(3), 0, dp(3));
            lk.setOnClickListener(v -> open(URLS[k]));
            nm.addView(lk);
            r.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            EditText e = new EditText(this);
            e.setSingleLine(true);
            e.setText(Prefs.get(this, "key_" + Models.PROVIDERS[i], ""));
            e.setHint("הכנס מפתח API...");
            e.setHintTextColor(0xFF9CA3AA);
            e.setTextColor(WHITE);
            e.setTextSize(10);
            e.setGravity(Gravity.CENTER);
            e.setBackground(box(0xFF303439, 0xFF383C40, 7));
            e.setPadding(dp(4), dp(9), dp(4), dp(9));
            e.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence a, int b, int c, int d) { }
                public void onTextChanged(CharSequence a, int b, int c, int d) { }
                public void afterTextChanged(android.text.Editable ed) { Prefs.put(SmsAiActivity.this, "key_" + Models.PROVIDERS[k], ed.toString().trim()); }
            });
            r.addView(e, lp(dp(100), -2));
            add(content, r, 0, 5, 0, 5);
        }
    }

    View dot(String label, int color, float size) {
        TextView t = tv(label.substring(0, 1).toUpperCase(), size * 0.45f, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        t.setBackground(g);
        return t;
    }

    void models() {
        TextView h1 = tv("מודל ברירת מחדל", 12, WHITE, false);
        add(content, h1, 5, 8, 5, 0);
        drop(content, null, modelOf(dflt()).name, () -> pickModel("מודל ברירת מחדל", false, v -> { Prefs.put(this, "model", v); show(3); }));
        add(content, tv("סדר עדיפות למעבר אוטומטי", 13, WHITE, true), 4, 13, 4, 4);
        TextView hint = tv("המודל הראשון ברשימה ינסה קודם,\nאם לא יענה יעבור לשני וכן הלאה. לחיצה על שורה מזיזה אותה.", 10, 0xFFB7BDC3, false);
        add(content, hint, 4, 0, 4, 8);
        final List<Integer> ord = order();
        for (int i = 0; i < ord.size(); i++) {
            final Models.M m = Models.byNum(ord.get(i));
            LinearLayout r = horiz();
            r.setBackground(box(0xFF202326, 0xFF303438, 8));
            r.setPadding(dp(9), dp(7), dp(9), dp(7));
            r.setMinimumHeight(dp(32));
            r.addView(tv("☰", 16, 0xFFBBBBBB, false));
            TextView nmv = tv(m.name, 12, WHITE, false);
            nmv.setPadding(dp(8), 0, dp(8), 0);
            r.addView(nmv, new LinearLayout.LayoutParams(0, -2, 1f));
            int pi = java.util.Arrays.asList(Models.PROVIDERS).indexOf(m.provider);
            r.addView(dot(SHORT[pi], PCOL[pi], 20), lp(dp(20), dp(20)));
            TextView nn = tv((i + 1) + ".", 12, WHITE, false);
            nn.setPadding(dp(8), 0, 0, 0);
            r.addView(nn);
            r.setOnClickListener(v -> {
                String[] it = {"העלה למעלה", "הורד למטה", "העבר לראש הרשימה"};
                dlg().setTitle(m.name).setItems(it, (d, x) -> {
                    int j = ord.indexOf(m.n);
                    ord.remove(j);
                    if (x == 0) ord.add(Math.max(0, j - 1), m.n);
                    else if (x == 1) ord.add(Math.min(ord.size(), j + 1), m.n);
                    else ord.add(0, m.n);
                    saveOrder(ord);
                    show(3);
                }).show();
            });
            add(content, r, 0, 3, 0, 3);
        }
        add(content, tv("בחירת מודל למשתמש ספציפי", 12, WHITE, true), 4, 13, 4, 4);
        add(content, tv("אפשר לבחור מודל למספר מסוים", 10, 0xFFB7BDC3, false), 4, 0, 4, 8);
        drop(content, null, "ברירת מחדל לכל המשתמשים", () -> {
            final List<String> ns = Prefs.numbers(this);
            if (ns.isEmpty()) { toast("אין מספרים ברשימה"); return; }
            dlg().setTitle("בחר מספר").setItems(ns.toArray(new String[0]), (d, i) -> numberDialog(ns.get(i))).show();
        });
        add(content, tv("רמת תגובה כללית", 12, WHITE, false), 4, 10, 4, 4);
        drop(content, null, levelName(Prefs.get(this, "level", "2")), () -> pickLevel(false, v -> { Prefs.put(this, "level", v); show(3); }));
    }

    void more() {
        TextView sh = tv("רשימת פקודות SMS זמינות (לחיצה מעתיקה)", 11, 0xFFC0C5CA, false);
        sh.setGravity(Gravity.CENTER);
        add(content, sh, 0, 5, 0, 13);
        for (String[] c : CMDS) {
            LinearLayout r = horiz();
            r.setBackground(box(0xFF25282C, 0, 16));
            r.setPadding(dp(9), dp(5), dp(9), dp(5));
            r.setMinimumHeight(dp(26));
            TextView ds = tv(c[1], 11, WHITE, false);
            r.addView(ds, new LinearLayout.LayoutParams(0, -2, 1f));
            String first = c[0].split("\n")[0];
            r.addView(pill(first, 0xFF1598E9, 0xFFFFFFFF, 10), lp(-2, -2));
            final String cmd = c[0];
            r.setOnClickListener(v -> copy(cmd));
            add(content, r, 0, 4, 0, 4);
        }
        add(content, logCard(true), 0, 12, 0, 0);
    }
}
