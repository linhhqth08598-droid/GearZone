package minhtbth08199.service;

import fourSome.model.PcBuilds;
import fourSome.url.DBConnect;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import minhtbth08199.dao.BuildPartsDAO;
import minhtbth08199.dao.PcBuildsDAO;
import minhtbth08199.model.BuildPartItem;

/**
 * UC 127: so sánh hiệu năng giữa 2-3 cấu hình của người dùng
 * (điểm hiệu năng, giá, điểm/triệu đồng, linh kiện từng loại và FPS thực tế theo card đồ họa).
 */
public class BuildCompareService {

    public static final int MIN_BUILDS = 2, MAX_BUILDS = 3;

    private final PcBuildsDAO builds = new PcBuildsDAO();
    private final BuildPartsDAO parts = new BuildPartsDAO();

    /** Một cột trong bảng so sánh (một cấu hình). */
    public static class Column {
        private int buildId, cpuScore, gpuScore, perfScore;
        private String name, status;
        private double totalPrice, perfPerMillion;
        private Integer watts;
        private Boolean compatible;
        private final Map<Integer, String> partText = new TreeMap<>();

        public int getBuildId() { return buildId; }
        public String getName() { return name; }
        public String getStatus() { return status; }
        public double getTotalPrice() { return totalPrice; }
        public Integer getWatts() { return watts; }
        public Boolean getCompatible() { return compatible; }
        public int getCpuScore() { return cpuScore; }
        public int getGpuScore() { return gpuScore; }
        public int getPerfScore() { return perfScore; }
        public double getPerfPerMillion() { return perfPerMillion; }
        public Map<Integer, String> getPartText() { return partText; }
    }

    public static class Result {
        private final List<Column> columns = new ArrayList<>();
        private final Map<Integer, String> categoryNames = new LinkedHashMap<>();
        private final List<List<String>> fpsRows = new ArrayList<>();   // {nhãn, fps cấu hình 1, 2, 3}
        private String bestPerformanceName, bestValueName;
        private int bestPerformanceId, bestValueId;
        private double priceGap;
        private int scoreGap;

        public List<Column> getColumns() { return columns; }
        public Map<Integer, String> getCategoryNames() { return categoryNames; }
        public List<List<String>> getFpsRows() { return fpsRows; }
        public String getBestPerformanceName() { return bestPerformanceName; }
        public String getBestValueName() { return bestValueName; }
        public int getBestPerformanceId() { return bestPerformanceId; }
        public int getBestValueId() { return bestValueId; }
        /** Chênh lệch giá giữa cấu hình đầu và cấu hình thứ hai (đầu - hai). */
        public double getPriceGap() { return priceGap; }
        /** Chênh lệch điểm hiệu năng giữa cấu hình đầu và cấu hình thứ hai (đầu - hai). */
        public int getScoreGap() { return scoreGap; }
    }

    /** So sánh cấu hình thuộc tài khoản đã đăng nhập. */
    public Result compare(int userId, List<Integer> ids) {
        return compareInternal(userId, false, ids);
    }

    /** So sánh cấu hình khách vãng lai; chỉ gọi sau khi servlet xác thực ID từ cookie HMAC/session. */
    public Result compareGuest(List<Integer> ids) {
        return compareInternal(null, true, ids);
    }

    /** @throws IllegalArgumentException nếu số lượng sai hoặc cấu hình không thuộc chủ sở hữu tương ứng. */
    private Result compareInternal(Integer userId, boolean guest, List<Integer> ids) {
        if (ids == null || ids.size() < MIN_BUILDS || ids.size() > MAX_BUILDS) {
            throw new IllegalArgumentException("Vui lòng chọn từ 2 đến 3 cấu hình để so sánh");
        }
        Result result = new Result();
        List<Integer> vgaPartIds = new ArrayList<>();

        for (int id : ids) {
            PcBuilds b = builds.findById(id);
            boolean ownerMismatch = b == null || (guest
                    ? b.getUserId() != null
                    : b.getUserId() == null || !b.getUserId().equals(userId));
            if (ownerMismatch || !("SAVED".equals(b.getStatus()) || "DRAFT".equals(b.getStatus()))) {
                throw new IllegalArgumentException("Cấu hình #" + id + " không tồn tại hoặc không thuộc phạm vi được phép so sánh");
            }
            Column c = new Column();
            c.buildId = id;
            c.name = b.getBuildName();
            c.status = b.getStatus();
            c.totalPrice = b.getTotalPrice() == null ? 0 : b.getTotalPrice();
            c.watts = b.getCalculatedWatts();
            c.compatible = b.getIsCompatible();

            int vgaPartId = 0;
            for (BuildPartItem item : parts.findSelectedByBuildId(id)) {
                c.partText.merge(item.getCategoryId(),
                        item.getPartName() + (item.getQuantity() > 1 ? " ×" + item.getQuantity() : "") + " — " + vnd(item.getUnitPrice() * item.getQuantity()),
                        (a, x) -> a + "; " + x);
                if (item.getCategoryId() == 4) vgaPartId = item.getPartId();
            }
            int[] scores = cpuGpuScore(id);
            c.cpuScore = scores[0];
            c.gpuScore = scores[1];
            Integer stored = b.getPerformanceScore();
            if (stored != null && stored > 0) {
                c.perfScore = stored;
            } else if (c.cpuScore > 0 && c.gpuScore > 0) {
                c.perfScore = (int) Math.round(c.cpuScore * 0.4 + c.gpuScore * 0.6);
            } else {
                c.perfScore = Math.max(c.cpuScore, c.gpuScore);
            }
            c.perfPerMillion = c.totalPrice > 0 ? c.perfScore / (c.totalPrice / 1_000_000d) : 0;
            result.columns.add(c);
            vgaPartIds.add(vgaPartId);
        }

        loadCategoryNames(result);
        loadFps(result, vgaPartIds);

        Column bestPerf = result.columns.get(0), bestValue = result.columns.get(0);
        for (Column c : result.columns) {
            if (c.perfScore > bestPerf.perfScore) bestPerf = c;
            if (c.perfPerMillion > bestValue.perfPerMillion) bestValue = c;
        }
        result.bestPerformanceName = bestPerf.name;
        result.bestPerformanceId = bestPerf.buildId;
        result.bestValueName = bestValue.name;
        result.bestValueId = bestValue.buildId;
        result.priceGap = result.columns.get(0).totalPrice - result.columns.get(1).totalPrice;
        result.scoreGap = result.columns.get(0).perfScore - result.columns.get(1).perfScore;
        return result;
    }

    /** [0] = điểm CPU, [1] = điểm GPU (parts.gaming_performance_score). */
    private int[] cpuGpuScore(int buildId) {
        int[] s = new int[2];
        String sql = "SELECT p.category_id, MAX(ISNULL(p.gaming_performance_score, 0)) "
                + "FROM pc_build_details d JOIN parts p ON p.part_id = d.part_id "
                + "WHERE d.build_id = ? AND p.category_id IN (1, 4) GROUP BY p.category_id";
        try (Connection con = DBConnect.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, buildId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) s[rs.getInt(1) == 1 ? 0 : 1] = rs.getInt(2);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return s;
    }

    private void loadCategoryNames(Result result) {
        java.util.Set<Integer> used = new java.util.TreeSet<>();
        for (Column c : result.columns) used.addAll(c.partText.keySet());
        if (used.isEmpty()) return;
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT category_id, category_name FROM categories ORDER BY category_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                if (used.contains(rs.getInt(1))) result.categoryNames.put(rs.getInt(1), rs.getString(2));
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** FPS trung bình theo card đồ họa của từng cấu hình (game_fps_benchmarks).
     * Gộp VGA ID vào một câu IN để không phải chạy lại cùng một SQL cho từng cấu hình. */
    private void loadFps(Result result, List<Integer> vgaPartIds) {
        int n = vgaPartIds.size();
        Map<String, String[]> rows = new LinkedHashMap<>();
        Map<Integer, List<Integer>> columnsByVga = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int vgaId = vgaPartIds.get(i);
            if (vgaId > 0) {
                columnsByVga.computeIfAbsent(vgaId, key -> new ArrayList<>()).add(i);
            }
        }
        if (columnsByVga.isEmpty()) {
            return;
        }

        StringBuilder sql = new StringBuilder(
                "SELECT b.vga_part_id, g.game_name, b.resolution, b.graphics_preset, b.avg_fps "
              + "FROM game_fps_benchmarks b JOIN games g ON g.game_id = b.game_id "
              + "WHERE ISNULL(b.status, 'ACTIVE') = 'ACTIVE' AND b.vga_part_id IN (");
        for (int i = 0; i < columnsByVga.size(); i++) {
            if (i > 0) sql.append(',');
            sql.append('?');
        }
        sql.append(") ORDER BY g.game_name, b.resolution, b.graphics_preset");

        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int parameter = 1;
            for (Integer vgaId : columnsByVga.keySet()) {
                ps.setInt(parameter++, vgaId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int vgaId = rs.getInt("vga_part_id");
                    String key = rs.getString("game_name") + " · "
                            + rs.getString("resolution") + " · " + rs.getString("graphics_preset");
                    String fps = String.format("%.0f", rs.getDouble("avg_fps"));
                    String[] values = rows.computeIfAbsent(key, ignored -> new String[n]);
                    for (Integer columnIndex : columnsByVga.getOrDefault(vgaId, java.util.Collections.emptyList())) {
                        values[columnIndex] = fps;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        int count = 0;
        for (Map.Entry<String, String[]> entry : rows.entrySet()) {
            if (count++ >= 30) break;
            List<String> line = new ArrayList<>();
            line.add(entry.getKey());
            for (String value : entry.getValue()) {
                line.add(value == null ? "—" : value);
            }
            result.fpsRows.add(line);
        }
    }

    private static String vnd(double v) {
        return String.format("%,.0f", v).replace(',', '.') + " ₫";
    }
}
