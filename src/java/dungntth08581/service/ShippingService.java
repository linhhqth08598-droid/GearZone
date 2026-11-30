package dungntth08581.service;

import fourSome.url.DBConnect;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Phí vận chuyển theo trọng lượng quy đổi & quản lý phương thức vận chuyển (Admin).
 */
public class ShippingService {

    public static class AdminShippingMethod {
        private int id;
        private String code;
        private String name;
        private String carrier;
        private double fee;
        private Integer days;
        private String status;

        public int getId() { return id; }
        public String getCode() { return code; }
        public String getName() { return name; }
        public String getCarrier() { return carrier; }
        public double getFee() { return fee; }
        public Integer getDays() { return days; }
        public String getStatus() { return status; }
    }

    public static class LineInfo {
        public int partId, quantity, weightGram;
        public long volumetricGram, chargeableGram;
        public String name, dims;
        public boolean bulky;

        public int getPartId() { return partId; }
        public int getQuantity() { return quantity; }
        public String getName() { return name; }
        public boolean isBulky() { return bulky; }

        public String getText() {
            String s = "Khối lượng thực: " + kg((long) weightGram * quantity) + " | Kích thước hộp: " + dims
                    + " → Quy đổi: " + kg(volumetricGram * quantity);
            if (quantity > 1) s += " | Tính cước: " + kg(chargeableGram);
            return s + (bulky ? " (Hàng cồng kềnh/dễ vỡ)" : "");
        }
    }

    public static class Quote {
        public long totalRealGram, totalChargeableGram;
        public boolean bulky;
        public BigDecimal fee = BigDecimal.ZERO;

        public long getTotalRealGram() { return totalRealGram; }
        public long getTotalChargeableGram() { return totalChargeableGram; }
        public boolean isBulky() { return bulky; }
        public BigDecimal getFee() { return fee; }
        public String getChargeableText() { return kg(totalChargeableGram); }
    }

    static String kg(long gram) {
        double k = gram / 1000.0;
        return (k == Math.floor(k) ? String.format(Locale.ROOT, "%.0f", k) : String.format(Locale.ROOT, "%.1f", k).replace('.', ',')) + " kg";
    }

    private static String num(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d).replace('.', ',');
    }

    public List<AdminShippingMethod> listAll() {
        List<AdminShippingMethod> list = new ArrayList<>();
        String sql = "SELECT shipping_method_id, method_code, method_name, carrier_code, base_fee, estimated_days, status "
                   + "FROM shipping_methods ORDER BY shipping_method_id DESC";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                AdminShippingMethod m = new AdminShippingMethod();
                m.id = rs.getInt("shipping_method_id");
                m.code = rs.getString("method_code");
                m.name = rs.getString("method_name");
                m.carrier = rs.getString("carrier_code");
                m.fee = rs.getDouble("base_fee");
                int d = rs.getInt("estimated_days");
                m.days = rs.wasNull() ? null : d;
                m.status = rs.getString("status");
                list.add(m);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean toggle(int id) {
        if (id <= 0) return false;
        String sql = "UPDATE shipping_methods SET status = CASE WHEN status = 'ACTIVE' THEN 'INACTIVE' ELSE 'ACTIVE' END "
                   + "WHERE shipping_method_id = ?";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public String save(int id, String code, String name, String carrier, String feeStr, String daysStr) {
        String cleanCode = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        String cleanName = name == null ? "" : name.trim();
        String cleanCarrier = carrier == null ? "" : carrier.trim();

        if (cleanCode.isEmpty() || cleanCode.length() > 30) {
            return "Mã phương thức vận chuyển không hợp lệ (1-30 ký tự)!";
        }
        if (cleanName.isEmpty() || cleanName.length() > 100) {
            return "Tên phương thức vận chuyển không hợp lệ (1-100 ký tự)!";
        }
        if (cleanCarrier.length() > 30) {
            return "Đơn vị vận chuyển tối đa 30 ký tự!";
        }

        BigDecimal baseFee;
        try {
            baseFee = new BigDecimal(feeStr == null ? "" : feeStr.trim());
            if (baseFee.compareTo(BigDecimal.ZERO) < 0) {
                return "Phí vận chuyển không được âm!";
            }
        } catch (NumberFormatException e) {
            return "Phí vận chuyển không hợp lệ!";
        }

        Integer days = null;
        if (daysStr != null && !daysStr.trim().isEmpty()) {
            try {
                int d = Integer.parseInt(daysStr.trim());
                if (d < 0 || d > 60) {
                    return "Số ngày dự kiến phải từ 0 đến 60!";
                }
                days = d;
            } catch (NumberFormatException e) {
                return "Số ngày dự kiến không hợp lệ!";
            }
        }

        try (Connection con = DBConnect.getConnection()) {
            if (id <= 0) {
                String checkSql = "SELECT COUNT(*) FROM shipping_methods WHERE method_code = ?";
                try (PreparedStatement cps = con.prepareStatement(checkSql)) {
                    cps.setString(1, cleanCode);
                    try (ResultSet rs = cps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            return "Mã phương thức \"" + cleanCode + "\" đã tồn tại!";
                        }
                    }
                }
                String insSql = "INSERT INTO shipping_methods (method_code, method_name, carrier_code, base_fee, estimated_days, status) "
                              + "VALUES (?, ?, ?, ?, ?, 'ACTIVE')";
                try (PreparedStatement ps = con.prepareStatement(insSql)) {
                    ps.setString(1, cleanCode);
                    ps.setString(2, cleanName);
                    if (cleanCarrier.isEmpty()) ps.setNull(3, Types.VARCHAR); else ps.setString(3, cleanCarrier);
                    ps.setBigDecimal(4, baseFee);
                    if (days == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, days);
                    ps.executeUpdate();
                }
            } else {
                String updSql = "UPDATE shipping_methods SET method_name = ?, carrier_code = ?, base_fee = ?, estimated_days = ? "
                              + "WHERE shipping_method_id = ?";
                try (PreparedStatement ps = con.prepareStatement(updSql)) {
                    ps.setString(1, cleanName);
                    if (cleanCarrier.isEmpty()) ps.setNull(2, Types.VARCHAR); else ps.setString(2, cleanCarrier);
                    ps.setBigDecimal(3, baseFee);
                    if (days == null) ps.setNull(4, Types.INTEGER); else ps.setInt(4, days);
                    ps.setInt(5, id);
                    if (ps.executeUpdate() == 0) {
                        return "Không tìm thấy phương thức vận chuyển để cập nhật!";
                    }
                }
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return "Không lưu được phương thức vận chuyển, vui lòng thử lại!";
        }
    }

    public List<LineInfo> lineInfos(Connection con, List<int[]> lines) throws java.sql.SQLException {
        List<LineInfo> out = new ArrayList<>();
        String sql = "SELECT part_name, weight_gram, length_cm, width_cm, height_cm, is_bulky_fragile FROM parts WHERE part_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int[] l : lines) {
                if (l[1] <= 0) continue;
                ps.setInt(1, l[0]);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) continue;
                    LineInfo li = new LineInfo();
                    li.partId = l[0];
                    li.quantity = l[1];
                    li.name = rs.getString(1);
                    li.weightGram = Math.max(0, rs.getInt(2));
                    double len = rs.getDouble(3), wid = rs.getDouble(4), hei = rs.getDouble(5);
                    li.volumetricGram = (long) Math.ceil(len * wid * hei / 5.0);
                    long unit = Math.max(li.weightGram, li.volumetricGram);
                    li.chargeableGram = unit * li.quantity;
                    li.dims = num(len) + "×" + num(wid) + "×" + num(hei) + " cm";
                    li.bulky = rs.getBoolean(6);
                    out.add(li);
                }
            }
        }
        return out;
    }

    public Quote quote(Connection con, List<int[]> lines, int methodId) throws java.sql.SQLException {
        Quote q = new Quote();
        for (LineInfo li : lineInfos(con, lines)) {
            q.totalRealGram += (long) li.weightGram * li.quantity;
            q.totalChargeableGram += li.chargeableGram;
            q.bulky |= li.bulky;
        }
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT base_fee, base_weight_gram, extra_fee_per_500g, bulky_surcharge FROM shipping_methods WHERE shipping_method_id = ? AND status = 'ACTIVE'")) {
            ps.setInt(1, methodId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return q;
                q.fee = computeFee(rs.getBigDecimal(1), rs.getInt(2), rs.getBigDecimal(3), rs.getBigDecimal(4), q.totalChargeableGram, q.bulky);
            }
        }
        return q;
    }

    static BigDecimal computeFee(BigDecimal base, int baseWeight, BigDecimal extraPer500, BigDecimal bulkySurcharge, long chargeableGram, boolean bulky) {
        if (base == null || base.signum() <= 0) return BigDecimal.ZERO;
        BigDecimal fee = base;
        if (chargeableGram > baseWeight && extraPer500 != null) {
            long units = (long) Math.ceil((chargeableGram - baseWeight) / 500.0);
            fee = fee.add(extraPer500.multiply(BigDecimal.valueOf(units)));
        }
        if (bulky && bulkySurcharge != null) fee = fee.add(bulkySurcharge);
        return fee.setScale(0, RoundingMode.HALF_UP);
    }

    public Map<Integer, BigDecimal> feesForAllMethods(List<int[]> lines) {
        Map<Integer, BigDecimal> map = new LinkedHashMap<>();
        try (Connection con = DBConnect.getConnection()) {
            long grams = 0;
            boolean bulky = false;
            for (LineInfo li : lineInfos(con, lines)) {
                grams += li.chargeableGram;
                bulky |= li.bulky;
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT shipping_method_id, base_fee, base_weight_gram, extra_fee_per_500g, bulky_surcharge FROM shipping_methods WHERE status = 'ACTIVE'");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getInt(1), computeFee(rs.getBigDecimal(2), rs.getInt(3), rs.getBigDecimal(4), rs.getBigDecimal(5), grams, bulky));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    public List<LineInfo> describe(List<int[]> lines) {
        try (Connection con = DBConnect.getConnection()) {
            return lineInfos(con, lines);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public Quote quoteAuto(List<int[]> lines, int methodId) {
        try (Connection con = DBConnect.getConnection()) {
            return quote(con, lines, methodId);
        } catch (Exception e) {
            e.printStackTrace();
            return new Quote();
        }
    }
}