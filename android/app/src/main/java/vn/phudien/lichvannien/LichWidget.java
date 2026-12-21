package vn.phudien.lichvannien;

/** Widget đơn giản, nền tối. (Giữ tên lớp cũ để widget đã đặt vẫn chạy.) */
public class LichWidget extends LvnWidgetBase {
    @Override boolean dayDu() { return false; }
    @Override boolean trongSuot() { return false; }
    /** Giữ cho MainActivity gọi như trước. */
    public static void capNhatTatCa(android.content.Context context) { LvnWidgetBase.capNhatTatCa(context); }
}
