package minhtbth08199.dao;

import fourSome.url.DBConnect;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Cấu hình mẫu: pc_builds có is_preset_recommendation = 1 và user_id NULL (UC 120–122, 125, 126). */
public class PresetBuildDAO {

    private static final SecureRandom RANDOM = new SecureRandom();

    public static class Row {
        public int buildId;
        public String name;
        public String type;
        public Integer profileId;
        public double totalPrice;
        public double budget;
        public int performanceScore;

        // JSP/EL chỉ đọc được qua getter, không đọc trực tiếp trường public.
        public int getBuildId() { return buildId; }
        public String getName() { return name; }
        public String getType() { return type; }
        public Integer getProfileId() { return profileId; }
        public double getTotalPrice() { return totalPrice; }
        public double getBudget() { return budget; }
        public int getPerformanceScore() { return performanceScore; }
    }

    public int insert(Connection con, String name, String type, Integer profileId, double budget, int score) throws SQLException {
        byte[] raw = new byte[24];
        RANDOM.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        String sql = "INSERT INTO pc_builds (user_id, build_name, share_token, profile_id, estimated_budget, total_price, "
                + "is_compatible, is_preset_recommendation, recommendation_type, status, performance_score) "
                + "VALUES (NULL, ?, ?, ?, ?, 0, 1, 1, ?, 'SAVED', ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, token);
            if (profileId == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, profileId);
            ps.setDouble(4, budget);
            ps.setString(5, type);
            ps.setInt(6, score);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) { if (keys.next()) return keys.getInt(1); }
        }
        throw new SQLException("Không nhận được build_id của cấu hình mẫu");
    }

    public Integer findIdByName(String name) {
        String sql = "SELECT TOP 1 build_id FROM pc_builds WHERE is_preset_recommendation = 1 AND build_name = ? AND status <> 'DELETED'";
        try (Connection con = DBConnect.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : null; }
        } catch (SQLException e) { throw new IllegalStateException("Không thể đọc cấu hình mẫu", e); }
    }

    public boolean isPreset(int buildId) {
        String sql = "SELECT 1 FROM pc_builds WHERE build_id = ? AND is_preset_recommendation = 1 AND status <> 'DELETED'";
        try (Connection con = DBConnect.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, buildId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { throw new IllegalStateException("Không thể đọc cấu hình mẫu", e); }
    }

    public boolean softDelete(int buildId) {
        String sql = "UPDATE pc_builds SET status = 'DELETED' WHERE build_id = ? AND is_preset_recommendation = 1";
        try (Connection con = DBConnect.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, buildId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new IllegalStateException("Không thể xóa cấu hình mẫu", e); }
    }

    public void setCopiedFrom(int newBuildId, int sourceBuildId) {
        String sql = "UPDATE pc_builds SET copied_from_build_id = ? WHERE build_id = ?";
        try (Connection con = DBConnect.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sourceBuildId);
            ps.setInt(2, newBuildId);
            ps.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException("Không thể ghi nguồn sao chép", e); }
    }

    /** Điểm hiệu năng = 40% CPU + 60% GPU, cùng hệ số với so sánh cấu hình (UC 127). */
    public void updateScore(int buildId, int score) {
        String sql = "UPDATE pc_builds SET performance_score = ? WHERE build_id = ?";
        try (Connection con = DBConnect.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, score);
            ps.setInt(2, buildId);
            ps.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException("Không thể cập nhật điểm hiệu năng", e); }
    }

    /**
     * @param type      BY_NEED / BY_BUDGET / BY_GAME / BALANCED_CPU_GPU / UPGRADABLE, null = tất cả
     * @param profileId nhu cầu (usage_profiles), null = tất cả
     * @param minBudget / maxBudget  khoảng ngân sách mục tiêu (null = không giới hạn)
     */
    public List<Row> list(String type, Integer profileId, Double minBudget, Double maxBudget) {
        StringBuilder sql = new StringBuilder(
                "SELECT build_id, build_name, recommendation_type, profile_id, total_price, estimated_budget, performance_score "
                + "FROM pc_builds WHERE is_preset_recommendation = 1 AND status <> 'DELETED' ");
        List<Object> args = new ArrayList<>();
        if (type != null) { sql.append("AND recommendation_type = ? "); args.add(type); }
        if (profileId != null) { sql.append("AND profile_id = ? "); args.add(profileId); }
        if (minBudget != null) { sql.append("AND estimated_budget >= ? "); args.add(minBudget); }
        if (maxBudget != null) { sql.append("AND estimated_budget <= ? "); args.add(maxBudget); }
        sql.append("ORDER BY estimated_budget ASC, build_id ASC");
        List<Row> out = new ArrayList<>();
        try (Connection con = DBConnect.getConnection(); PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) {
                Object a = args.get(i);
                if (a instanceof String s) ps.setString(i + 1, s);
                else if (a instanceof Integer n) ps.setInt(i + 1, n);
                else ps.setDouble(i + 1, (Double) a);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Row r = new Row();
                    r.buildId = rs.getInt("build_id");
                    r.name = rs.getString("build_name");
                    r.type = rs.getString("recommendation_type");
                    int pid = rs.getInt("profile_id");
                    r.profileId = rs.wasNull() ? null : pid;
                    r.totalPrice = rs.getDouble("total_price");
                    r.budget = rs.getDouble("estimated_budget");
                    r.performanceScore = rs.getInt("performance_score");
                    out.add(r);
                }
            }
        } catch (SQLException e) { throw new IllegalStateException("Không thể đọc danh sách cấu hình mẫu", e); }
        return out;
    }
}
