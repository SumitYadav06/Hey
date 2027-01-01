package com.prabhu.heyshri;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
public class UpdateChecker {
    public static void check(final Activity a) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL("https://api.github.com/repos/SumitYadav06/Hey/releases/latest").openConnection();
                    c.setRequestProperty("Accept", "application/vnd.github+json");
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(8000);
                    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    JSONObject o = new JSONObject(sb.toString());
                    final String tag = o.optString("tag_name", "");
                    String cur = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
                    if (cur == null) cur = "0";
                    if (!newer(tag.replace("v", ""), cur)) return;
                    String url = o.optString("html_url", "https://github.com/SumitYadav06/Hey/releases/latest");
                    JSONArray assets = o.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject as = assets.getJSONObject(i);
                            if (as.optString("name", "").endsWith(".apk")) url = as.optString("browser_download_url", url);
                        }
                    }
                    final String apk = url;
                    a.runOnUiThread(new Runnable() {
                        public void run() {
                            try {
                                new AlertDialog.Builder(a)
                                    .setTitle("Naya update aa gaya " + tag)
                                    .setMessage("HeyShri ka naya version ready hai. Update dabate hi naya APK download hoga, phir Install kar dein.")
                                    .setPositiveButton("Update", (d, w) -> a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apk))))
                                    .setNegativeButton("Baad me", null)
                                    .show();
                            } catch (Exception ignored) {}
                        }
                    });
                } catch (Exception ignored) {}
            }
        }).start();
    }
    private static boolean newer(String latest, String cur) {
        String[] l = latest.split("[.]");
        String[] c = cur.split("[.]");
        int n = Math.max(l.length, c.length);
        for (int i = 0; i < n; i++) {
            int lv = i < l.length ? num(l[i]) : 0;
            int cv = i < c.length ? num(c[i]) : 0;
            if (lv != cv) return lv > cv;
        }
        return false;
    }
    private static int num(String s) {
        try { return Integer.parseInt(s.replaceAll("[^0-9]", "")); } catch (Exception e) { return 0; }
    }
}
