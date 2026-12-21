package vn.phudien.lichvannien;

/** Lịch âm Việt Nam (thuật toán Hồ Ngọc Đức, múi giờ +7) – dùng cho widget, không phụ thuộc Android. */
public final class LunarVN {
    public static final String[] CAN = {"Giáp","Ất","Bính","Đinh","Mậu","Kỷ","Canh","Tân","Nhâm","Quý"};
    public static final String[] CHI = {"Tý","Sửu","Dần","Mão","Thìn","Tỵ","Ngọ","Mùi","Thân","Dậu","Tuất","Hợi"};
    static final String[] HD = {"Thanh Long","Minh Đường","Thiên Hình","Chu Tước","Kim Quỹ","Bảo Quang","Bạch Hổ","Ngọc Đường","Thiên Lao","Huyền Vũ","Tư Mệnh","Câu Trần"};
    static final String[] TIET = {"Xuân phân","Thanh minh","Cốc vũ","Lập hạ","Tiểu mãn","Mang chủng","Hạ chí","Tiểu thử","Đại thử","Lập thu","Xử thử","Bạch lộ","Thu phân","Hàn lộ","Sương giáng","Lập đông","Tiểu tuyết","Đại tuyết","Đông chí","Tiểu hàn","Đại hàn","Lập xuân","Vũ thủy","Kinh trập"};
    static final double TZ = 7.0;
    private LunarVN() {}

    static int INT(double d) { return (int) Math.floor(d); }
    static int mod(int a, int n) { return ((a % n) + n) % n; }

    public static int jdFromDate(int dd, int mm, int yy) {
        int a = (14 - mm) / 12, y = yy + 4800 - a, m = mm + 12 * a - 3;
        int jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045;
        if (jd < 2299161) jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083;
        return jd;
    }
    static double newMoon(int k) {
        double T = k / 1236.85, T2 = T * T, T3 = T2 * T, dr = Math.PI / 180;
        double Jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * T2 - 0.000000155 * T3;
        Jd1 += 0.00033 * Math.sin((166.56 + 132.87 * T - 0.009173 * T2) * dr);
        double M = 359.2242 + 29.10535608 * k - 0.0000333 * T2 - 0.00000347 * T3;
        double Mpr = 306.0253 + 385.81691806 * k + 0.0107306 * T2 + 0.00001236 * T3;
        double F = 21.2964 + 390.67050646 * k - 0.0016528 * T2 - 0.00000239 * T3;
        double C1 = (0.1734 - 0.000393 * T) * Math.sin(M * dr) + 0.0021 * Math.sin(2 * dr * M);
        C1 = C1 - 0.4068 * Math.sin(Mpr * dr) + 0.0161 * Math.sin(dr * 2 * Mpr);
        C1 = C1 - 0.0004 * Math.sin(dr * 3 * Mpr);
        C1 = C1 + 0.0104 * Math.sin(dr * 2 * F) - 0.0051 * Math.sin(dr * (M + Mpr));
        C1 = C1 - 0.0074 * Math.sin(dr * (M - Mpr)) + 0.0004 * Math.sin(dr * (2 * F + M));
        C1 = C1 - 0.0004 * Math.sin(dr * (2 * F - M)) - 0.0006 * Math.sin(dr * (2 * F + Mpr));
        C1 = C1 + 0.0010 * Math.sin(dr * (2 * F - Mpr)) + 0.0005 * Math.sin(dr * (2 * Mpr + M));
        double deltat = (T < -11) ? 0.001 + 0.000839 * T + 0.0002261 * T2 - 0.00000845 * T3 - 0.000000081 * T * T3
                : -0.000278 + 0.000265 * T + 0.000262 * T2;
        return Jd1 + C1 - deltat;
    }
    static double sunLongitudeRad(double jdn) {
        double T = (jdn - 2451545.0) / 36525, T2 = T * T, dr = Math.PI / 180;
        double M = 357.52910 + 35999.05030 * T - 0.0001559 * T2 - 0.00000048 * T * T2;
        double L0 = 280.46645 + 36000.76983 * T + 0.0003032 * T2;
        double DL = (1.914600 - 0.004817 * T - 0.000014 * T2) * Math.sin(dr * M);
        DL = DL + (0.019993 - 0.000101 * T) * Math.sin(dr * 2 * M) + 0.000290 * Math.sin(dr * 3 * M);
        double L = (L0 + DL) * dr;
        L = L - Math.PI * 2 * INT(L / (Math.PI * 2));
        return L;
    }
    static int getNewMoonDay(int k) { return INT(newMoon(k) + 0.5 + TZ / 24); }
    static int getSunLongitude(int dayNumber) { return INT(sunLongitudeRad(dayNumber - 0.5 - TZ / 24) / Math.PI * 6); }
    static int getLunarMonth11(int yy) {
        int off = jdFromDate(31, 12, yy) - 2415021;
        int k = INT(off / 29.530588853);
        int nm = getNewMoonDay(k);
        if (getSunLongitude(nm) >= 9) nm = getNewMoonDay(k - 1);
        return nm;
    }
    static int getLeapMonthOffset(int a11) {
        int k = INT((a11 - 2415021.076998695) / 29.530588853 + 0.5);
        int last, i = 1, arc = getSunLongitude(getNewMoonDay(k + i));
        do { last = arc; i++; arc = getSunLongitude(getNewMoonDay(k + i)); } while (arc != last && i < 14);
        return i - 1;
    }
    /** Trả về {ngày, tháng, năm, nhuận(0/1)} âm lịch. */
    public static int[] solar2Lunar(int dd, int mm, int yy) {
        int dayNumber = jdFromDate(dd, mm, yy);
        int k = INT((dayNumber - 2415021.076998695) / 29.530588853);
        int monthStart = getNewMoonDay(k + 1);
        if (monthStart > dayNumber) monthStart = getNewMoonDay(k);
        int a11 = getLunarMonth11(yy), b11 = a11, lunarYear;
        if (a11 >= monthStart) { lunarYear = yy; a11 = getLunarMonth11(yy - 1); }
        else { lunarYear = yy + 1; b11 = getLunarMonth11(yy + 1); }
        int lunarDay = dayNumber - monthStart + 1;
        int diff = INT((monthStart - a11) / 29.0);
        int lunarLeap = 0, lunarMonth = diff + 11;
        if (b11 - a11 > 365) {
            int leapMonthDiff = getLeapMonthOffset(a11);
            if (diff >= leapMonthDiff) { lunarMonth = diff + 10; if (diff == leapMonthDiff) lunarLeap = 1; }
        }
        if (lunarMonth > 12) lunarMonth -= 12;
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1;
        return new int[]{lunarDay, lunarMonth, lunarYear, lunarLeap};
    }
    public static String dayCanChi(int dd, int mm, int yy) { int j = jdFromDate(dd, mm, yy); return CAN[mod(j + 9, 10)] + " " + CHI[mod(j + 1, 12)]; }
    public static String yearCanChi(int ly) { return CAN[mod(ly + 6, 10)] + " " + CHI[mod(ly + 8, 12)]; }
    public static String monthCanChi(int ly, int lm) { int yi = mod(ly + 6, 10); return CAN[mod(yi * 2 + lm + 1, 10)] + " " + CHI[mod(lm + 1, 12)]; }
    /** Kinh độ mặt trời (độ) lúc 12 giờ trưa giờ Việt Nam. */
    static double sunLonDeg(int dd, int mm, int yy) { return Math.toDegrees(sunLongitudeRad(jdFromDate(dd, mm, yy) - 0.5 + 12.0 / 24 - TZ / 24 + 0.5 - 0.5 + 0.0)); }
    public static String tietKhi(int dd, int mm, int yy) { double lon = sunLonDeg(dd, mm, yy); return TIET[(int) Math.floor((((lon % 360) + 360) % 360) / 15)]; }
    /** Sao ngày (vòng Thanh Long theo tháng tiết khí) và Hoàng đạo/Hắc đạo. */
    public static String[] saoNgay(int dd, int mm, int yy) {
        double lon = sunLonDeg(dd, mm, yy);
        int mz = mod((int) Math.floor((((lon - 315) % 360 + 360) % 360) / 30) + 2, 12);
        int[] start = {8, 10, 0, 2, 4, 6, 8, 10, 0, 2, 4, 6};
        int dz = mod(jdFromDate(dd, mm, yy) + 1, 12);
        String s = HD[mod(dz - start[mz], 12)];
        boolean good = s.equals("Thanh Long") || s.equals("Minh Đường") || s.equals("Kim Quỹ") || s.equals("Bảo Quang") || s.equals("Ngọc Đường") || s.equals("Tư Mệnh");
        return new String[]{s, good ? "Hoàng đạo" : "Hắc đạo"};
    }
    public static String tenNgayAm(int d) { return d == 15 ? "Rằm" : d <= 10 ? "Mùng " + d : "Ngày " + d; }
    public static String tenThangAm(int m, int leap) { return "tháng " + (m == 1 ? "Giêng" : m == 12 ? "Chạp" : String.valueOf(m)) + (leap == 1 ? " nhuận" : ""); }
}
