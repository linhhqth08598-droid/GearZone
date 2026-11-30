package dungntth08581.service;

import fourSome.url.DBConnect;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Đọc/ghi cấu hình hệ thống trong bảng system_settings (ngưỡng COD, thời gian giữ hàng, chế độ OTP demo...).
 * Có cache 15 giây để không truy vấn DB ở mỗi request; ghi cấu hình sẽ xóa cache ngay.
 */
public class SettingsService {

    public static final String MAX_COD_AMOUNT = "MAX_COD_AMOUNT";
    public static final String COD_OTP_MINUTES = "COD_OTP_MINUTES";
    public static final String ONLINE_PAY_MINUTES = "ONLINE_PAY_MINUTES";
    public static final String OTP_DEMO_MODE = "OTP_DEMO_MODE";

    private static final long TTL_MS = 15_000;
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();
    private static volatile long loadedAt = 0;

    private static synchronized void reloadIfStale() {
        if (System.currentTimeMillis() - loadedAt < TTL_MS && !CACHE.isEmpty()) {
            return;
        }
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT setting_key, setting_value FROM system_settings");
             ResultSet rs = ps.executeQuery()) {
            CACHE.clear();
            while (rs.next()) {
                CACHE.put(rs.getString(1), rs.getString(2));
            }
            loadedAt = System.currentTimeMillis();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String get(String key, String def) {
        reloadIfStale();
        String v = CACHE.get(key);
        return v == null || v.trim().isEmpty() ? def : v.trim();
    }

    public static long getLong(String key, long def) {
        try {
            return Long.parseLong(get(key, String.valueOf(def)).replace(".", "").replace(",", ""));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static boolean getBool(String key, boolean def) {
        return "true".equalsIgnoreCase(get(key, String.valueOf(def)));
    }

    /** Ngưỡng COD (VNĐ): đơn có tổng thanh toán >= ngưỡng này bị khóa COD. */
    public static long maxCodAmount() {
        return getLong(MAX_COD_AMOUNT, 5_000_000L);
    }

    public static int codOtpMinutes() {
        return (int) Math.max(1, Math.min(60, getLong(COD_OTP_MINUTES, 5)));
    }

    public static int onlinePayMinutes() {
        return (int) Math.max(1, Math.min(120, getLong(ONLINE_PAY_MINUTES, 15)));
    }

    public static boolean otpDemoMode() {
        return getBool(OTP_DEMO_MODE, true);
    }

    /** Danh sách {key, value, description} để hiển thị ở trang cấu hình Admin. */
    public static List<String[]> listAll() {
        List<String[]> list = new ArrayList<>();
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT setting_key, setting_value, ISNULL(description, '') FROM system_settings ORDER BY setting_key");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3)});
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /** Lưu 1 cấu hình. Trả về null nếu OK, hoặc thông báo lỗi. Có kiểm tra giá trị hợp lệ cho các khóa đã biết. */
    public static String set(String key, String value) {
        if (key == null || key.trim().isEmpty() || value == null) {
            return "Dữ liệu không hợp lệ!";
        }
        value = value.trim();
        switch (key) {
            case MAX_COD_AMOUNT:
                try {
                    long v = Long.parseLong(value.replace(".", "").replace(",", ""));
                    if (v < 0 || v > 10_000_000_000L) {
                        return "Ngưỡng COD phải từ 0 đến 10 tỷ đồng!";
                    }
                    value = String.valueOf(v);
                } catch (NumberFormatException e) {
                    return "Ngưỡng COD phải là số nguyên (VNĐ)!";
                }
                break;
            case COD_OTP_MINUTES:
            case ONLINE_PAY_MINUTES:
                try {
                    long v = Long.parseLong(value);
                    if (v < 1 || v > 120) {
                        return "Thời gian phải từ 1 đến 120 phút!";
                    }
                    value = String.valueOf(v);
                } catch (NumberFormatException e) {
                    return "Thời gian phải là số nguyên (phút)!";
                }
                break;
            case OTP_DEMO_MODE:
                if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
                    return "Chế độ OTP demo chỉ nhận true hoặc false!";
                }
                value = value.toLowerCase();
                break;
            default:
                break;
        }
        try (Connection con = DBConnect.getConnection()) {
            int n;
            try (PreparedStatement ps = con.prepareStatement("UPDATE system_settings SET setting_value = ? WHERE setting_key = ?")) {
                ps.setString(1, value);
                ps.setString(2, key);
                n = ps.executeUpdate();
            }
            if (n == 0) {
                return "Không tìm thấy cấu hình này!";
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Không lưu được cấu hình, vui lòng thử lại!";
        }
        loadedAt = 0;
        CACHE.clear();
        return null;
    }
}
