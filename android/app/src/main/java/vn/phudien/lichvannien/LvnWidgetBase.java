package vn.phudien.lichvannien;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Locale;

/**
 * Phần dùng chung cho các widget Lịch Vạn Niên.
 * Loại "đơn giản": ngày dương, âm lịch, can chi, Hoàng đạo, ngày cúng sắp tới.
 * Loại "đầy đủ": thêm đồng hồ giờ:phút:giây và thời tiết Phú Diễn.
 * Mỗi loại có bản nền tối và bản trong suốt. Cỡ chữ tự đổi theo kích thước ô widget.
 */
public abstract class LvnWidgetBase extends AppWidgetProvider {

    static final String[] THU = {"Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};
    static final Class<?>[] TAT_CA = {LichWidget.class, LichWidgetTrong.class, LichWidgetDay.class, LichWidgetDayTrong.class};
    static final String PREF = "lvn_widget";

    /** true: loại đầy đủ (giờ, thời tiết). */
    abstract boolean dayDu();
    /** true: nền trong suốt. */
    abstract boolean trongSuot();

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, build(context, manager, id, getClass()));
        henGioNuaDem(context);
        if (dayDu()) taiThoiTiet(context, goAsync());
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle newOptions) {
        manager.updateAppWidget(id, build(context, manager, id, getClass()));
    }

    @Override
    public void onEnabled(Context context) { henGioNuaDem(context); }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String a = intent.getAction();
        if (Intent.ACTION_TIME_CHANGED.equals(a) || Intent.ACTION_TIMEZONE_CHANGED.equals(a) || Intent.ACTION_DATE_CHANGED.equals(a)) {
            capNhatTatCa(context);
        }
    }

    // ---------- cập nhật ----------
    static boolean laDayDu(Class<?> k) { return k == LichWidgetDay.class || k == LichWidgetDayTrong.class; }
    static boolean laTrongSuot(Class<?> k) { return k == LichWidgetTrong.class || k == LichWidgetDayTrong.class; }

    /** Gọi khi mở ứng dụng, sang ngày mới hoặc vừa tải xong thời tiết. */
    public static void capNhatTatCa(Context context) {
        AppWidgetManager m = AppWidgetManager.getInstance(context);
        for (Class<?> k : TAT_CA) {
            int[] ids = m.getAppWidgetIds(new ComponentName(context, k));
            if (ids == null) continue;
            for (int id : ids) m.updateAppWidget(id, build(context, m, id, k));
        }
        henGioNuaDem(context);
    }

    static void henGioNuaDem(Context context) {
        try {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_MONTH, 1);
            c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 30); c.set(Calendar.MILLISECOND, 0);
            Intent i = new Intent(context, LichWidget.class).setAction(Intent.ACTION_DATE_CHANGED);
            PendingIntent pi = PendingIntent.getBroadcast(context, 7, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.set(AlarmManager.RTC, c.getTimeInMillis(), pi);
        } catch (Exception ignored) { }
    }

    // ---------- giao diện ----------
    static RemoteViews build(Context context, AppWidgetManager manager, int id, Class<?> k) {
        boolean full = laDayDu(k), trong = laTrongSuot(k);
        RemoteViews v = new RemoteViews(context.getPackageName(), full ? R.layout.lvn_widget_full : R.layout.lvn_widget);
        v.setInt(R.id.wRoot, "setBackgroundResource", trong ? R.drawable.lvn_widget_bg_trong : R.drawable.lvn_widget_bg);

        Calendar c = Calendar.getInstance();
        int d = c.get(Calendar.DAY_OF_MONTH), m = c.get(Calendar.MONTH) + 1, y = c.get(Calendar.YEAR);
        int[] L = LunarVN.solar2Lunar(d, m, y);
        String[] sao = LunarVN.saoNgay(d, m, y);
        boolean hd = sao[1].equals("Hoàng đạo");
        int vang = 0xFFE3B964, do_ = trong ? 0xFFFFB3AC : 0xFFF2918A;

        if (!full) {
            v.setTextViewText(R.id.wDay, String.valueOf(d));
            v.setTextViewText(R.id.wThu, THU[c.get(Calendar.DAY_OF_WEEK) - 1]);
        }
        v.setTextViewText(R.id.wThang, full ? (THU[c.get(Calendar.DAY_OF_WEEK) - 1] + " · " + d + "/" + m + "/" + y) : ("Tháng " + m + "/" + y));
        v.setTextViewText(R.id.wAm, LunarVN.tenNgayAm(L[0]) + " " + LunarVN.tenThangAm(L[1], L[3]));
        v.setTextViewText(R.id.wCanChi, "Ngày " + LunarVN.dayCanChi(d, m, y) + " · Tháng " + LunarVN.monthCanChi(L[2], L[1]));
        v.setTextViewText(R.id.wNam, "Năm " + LunarVN.yearCanChi(L[2]) + " · " + LunarVN.tietKhi(d, m, y));
        v.setTextViewText(R.id.wSao, sao[1] + " · " + sao[0]);
        v.setTextColor(R.id.wSao, hd ? vang : do_);
        v.setTextViewText(R.id.wNhac, ngayCungSapToi(c));

        if (full) {
            SharedPreferences p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
            String w1 = p.getString("w1", ""), w2 = p.getString("w2", "");
            v.setTextViewText(R.id.wWx1, w1.isEmpty() ? "Thời tiết Phú Diễn" : w1);
            v.setTextViewText(R.id.wWx2, w2.isEmpty() ? "Đang tải…" : w2);
        }

        // cỡ chữ theo kích thước ô
        float s = 1f;
        try {
            Bundle o = manager.getAppWidgetOptions(id);
            int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
            int h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
            if (w > 0 && h > 0) {
                float sw = w / (full ? 300f : 260f), sh = h / (full ? 190f : 115f);
                s = Math.max(0.7f, Math.min(2.0f, Math.min(sw, sh)));
            }
        } catch (Exception ignored) { }
        co(v, R.id.wAm, 18, s); co(v, R.id.wCanChi, 12.5f, s); co(v, R.id.wNam, 12.5f, s); co(v, R.id.wSao, 12.5f, s); co(v, R.id.wNhac, 12.5f, s);
        if (full) {
            co(v, R.id.wClock, 46, s); co(v, R.id.wSec, 20, s); co(v, R.id.wThang, 13, s); co(v, R.id.wWx1, 15, s); co(v, R.id.wWx2, 12, s);
        } else {
            co(v, R.id.wDay, 44, s); co(v, R.id.wThu, 13, s); co(v, R.id.wThang, 12, s);
        }

        Intent open = new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.wRoot, pi);
        return v;
    }

    static void co(RemoteViews v, int id, float sp, float s) { v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp * s); }

    /** Ngày cúng hoặc lễ sắp tới trong 30 ngày: Tết, Rằm, mùng 1. */
    static String ngayCungSapToi(Calendar today) {
        for (int i = 0; i <= 30; i++) {
            Calendar c = (Calendar) today.clone();
            c.add(Calendar.DAY_OF_MONTH, i);
            int[] L = LunarVN.solar2Lunar(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR));
            if (L[3] == 1) continue;
            String ten = null;
            if (L[0] == 1 && L[1] == 1) ten = "Tết Nguyên Đán";
            else if (L[0] == 23 && L[1] == 12) ten = "Ông Công Ông Táo";
            else if (L[0] == 15 && L[1] == 1) ten = "Rằm tháng Giêng";
            else if (L[0] == 15 && L[1] == 7) ten = "Rằm tháng Bảy";
            else if (L[0] == 15) ten = "Rằm " + LunarVN.tenThangAm(L[1], 0);
            else if (L[0] == 1) ten = "Mùng 1 " + LunarVN.tenThangAm(L[1], 0);
            if (ten != null) return i == 0 ? "Hôm nay: " + ten : i == 1 ? "Ngày mai: " + ten : ten + ": còn " + i + " ngày";
        }
        return "";
    }

    // ---------- thời tiết (Open-Meteo, tọa độ cố định phường Phú Diễn) ----------
    static String moTa(int code) {
        switch (code) {
            case 0: return "Trời quang"; case 1: return "Ít mây"; case 2: return "Có mây"; case 3: return "Nhiều mây";
            case 45: case 48: return "Sương mù";
            case 51: case 53: case 55: return "Mưa phùn";
            case 61: return "Mưa nhỏ"; case 63: return "Mưa vừa"; case 65: return "Mưa to";
            case 80: case 81: case 82: return "Mưa rào";
            case 95: case 96: case 99: return "Dông";
            default: return "";
        }
    }

    static void taiThoiTiet(final Context context, final PendingResult pr) {
        final Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        if (System.currentTimeMillis() - p.getLong("t", 0) < 25 * 60 * 1000L) { if (pr != null) pr.finish(); return; }
        new Thread(() -> {
            HttpURLConnection con = null;
            try {
                URL u = new URL("https://api.open-meteo.com/v1/forecast?latitude=21.047&longitude=105.759&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=Asia%2FBangkok&forecast_days=1");
                con = (HttpURLConnection) u.openConnection();
                con.setConnectTimeout(8000); con.setReadTimeout(8000);
                InputStream in = con.getInputStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                JSONObject j = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
                JSONObject cur = j.getJSONObject("current"), day = j.getJSONObject("daily");
                double t = cur.getDouble("temperature_2m");
                int code = cur.getInt("weather_code");
                JSONArray mx = day.getJSONArray("temperature_2m_max"), mn = day.getJSONArray("temperature_2m_min"), pp = day.getJSONArray("precipitation_probability_max");
                String w1 = Math.round(t) + "°C · " + moTa(code);
                String w2 = String.format(Locale.US, "Cao %d° · Thấp %d° · mưa %d%%", Math.round(mx.getDouble(0)), Math.round(mn.getDouble(0)), pp.isNull(0) ? 0 : pp.getInt(0));
                app.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                        .putString("w1", w1).putString("w2", w2).putLong("t", System.currentTimeMillis()).apply();
                capNhatTatCa(app);
            } catch (Exception ignored) {
            } finally {
                if (con != null) con.disconnect();
                if (pr != null) pr.finish();
            }
        }).start();
    }
}
