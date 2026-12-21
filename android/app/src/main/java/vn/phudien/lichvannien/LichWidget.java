package vn.phudien.lichvannien;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.util.Calendar;

/** Widget lịch trên màn hình chính: ngày dương, âm lịch, can chi, Hoàng đạo, ngày cúng sắp tới. */
public class LichWidget extends AppWidgetProvider {

    static final String[] THU = {"Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, buildViews(context));
        henGioNuaDem(context);
    }

    @Override
    public void onEnabled(Context context) { henGioNuaDem(context); }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String a = intent.getAction();
        if (Intent.ACTION_TIME_CHANGED.equals(a) || Intent.ACTION_TIMEZONE_CHANGED.equals(a)
                || Intent.ACTION_DATE_CHANGED.equals(a)) {
            capNhatTatCa(context);
        }
    }

    /** Gọi khi mở ứng dụng hoặc sang ngày mới. */
    public static void capNhatTatCa(Context context) {
        AppWidgetManager m = AppWidgetManager.getInstance(context);
        int[] ids = m.getAppWidgetIds(new ComponentName(context, LichWidget.class));
        if (ids == null || ids.length == 0) return;
        RemoteViews v = buildViews(context);
        for (int id : ids) m.updateAppWidget(id, v);
        henGioNuaDem(context);
    }

    static void henGioNuaDem(Context context) {
        try {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_MONTH, 1);
            c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 30); c.set(Calendar.MILLISECOND, 0);
            Intent i = new Intent(context, LichWidget.class).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
            int[] ids = AppWidgetManager.getInstance(context).getAppWidgetIds(new ComponentName(context, LichWidget.class));
            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
            PendingIntent pi = PendingIntent.getBroadcast(context, 7, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.set(AlarmManager.RTC, c.getTimeInMillis(), pi);
        } catch (Exception ignored) { }
    }

    static RemoteViews buildViews(Context context) {
        Calendar c = Calendar.getInstance();
        int d = c.get(Calendar.DAY_OF_MONTH), m = c.get(Calendar.MONTH) + 1, y = c.get(Calendar.YEAR);
        int[] L = LunarVN.solar2Lunar(d, m, y);
        String[] sao = LunarVN.saoNgay(d, m, y);

        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.lvn_widget);
        v.setTextViewText(R.id.wDay, String.valueOf(d));
        v.setTextViewText(R.id.wThu, THU[c.get(Calendar.DAY_OF_WEEK) - 1]);
        v.setTextViewText(R.id.wThang, "Tháng " + m + "/" + y);
        v.setTextViewText(R.id.wAm, LunarVN.tenNgayAm(L[0]) + " " + LunarVN.tenThangAm(L[1], L[3]));
        v.setTextViewText(R.id.wCanChi, "Ngày " + LunarVN.dayCanChi(d, m, y) + " · Tháng " + LunarVN.monthCanChi(L[2], L[1]));
        v.setTextViewText(R.id.wNam, "Năm " + LunarVN.yearCanChi(L[2]) + " · " + LunarVN.tietKhi(d, m, y));
        v.setTextViewText(R.id.wSao, sao[1] + " · " + sao[0]);
        v.setTextColor(R.id.wSao, sao[1].equals("Hoàng đạo") ? 0xFFE3B964 : 0xFFF2918A);
        v.setTextViewText(R.id.wNhac, ngayCungSapToi(c));

        Intent open = new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.wRoot, pi);
        return v;
    }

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
}
