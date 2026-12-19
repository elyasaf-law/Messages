package il.smsai;

import android.content.Context;

public class Hook {
    public static boolean onSms(final Context c0, final String from, final String body) {
        try {
            final Context c = c0.getApplicationContext();
            if (!Prefs.flag(c, "enabled", true)) return false;
            boolean ok = Prefs.allowed(c, from);
            if (!ok) return false;
            String pre = Prefs.get(c, "prefix", "").trim();
            boolean hide = Prefs.flag(c, "quiet", false) && !pre.isEmpty() && body.trim().startsWith(pre);
            new Thread(new Runnable() {
                public void run() {
                    try {
                        Prefs.log(c, "התקבלה הודעה מ-" + from);
                        String r = Engine.handle(c, from, body);
                        if (r != null) {
                            Engine.sendSms(c, from, r);
                            int n = 0;
                            try { n = Integer.parseInt(Prefs.get(c, "count", "0")); } catch (Exception e) { }
                            Prefs.put(c, "count", String.valueOf(n + 1));
                        }
                    } catch (Throwable e) {
                        Prefs.log(c, "שגיאה: " + e.getMessage());
                    }
                }
            }).start();
            return hide;
        } catch (Throwable e) {
            return false;
        }
    }
}
