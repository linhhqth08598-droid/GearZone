package minhtbth08199.service;

import fourSome.model.Games;
import fourSome.model.Parts;
import fourSome.model.PcBuilds;
import fourSome.url.DBConnect;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import khanhnb08894.service.GameService;
import minhtbth08199.dao.PresetBuildDAO;
import minhtbth08199.dao.UserRequirementsDAO;
import minhtbth08199.model.BuildPartItem;

/**
 * Cấu hình mẫu có sẵn (UC 120–122, 125, 126): lưu trong pc_builds với is_preset_recommendation = 1.
 * Tự sinh từ kho hiện tại; cấu hình nào có linh kiện hết hàng sẽ được xóa mềm và sinh lại.
 */
public class PresetBuildService {

    public static final String BY_NEED = "BY_NEED", BY_BUDGET = "BY_BUDGET", BY_GAME = "BY_GAME", UPGRADABLE = "UPGRADABLE";
    private static final int[] BUDGETS_MILLION = {10, 15, 20, 25, 30};
    private static final String[] PURPOSES = {"gaming", "design", "office", "streaming", "video"};

    private final PresetBuildDAO dao = new PresetBuildDAO();
    private final BuildPCService buildService = new BuildPCService();
    private final RecommendPCService recommend = new RecommendPCService();
    private final UserRequirementsDAO requirements = new UserRequirementsDAO();
    private final linhhqth08598.service.BudgetTierService tiers = new linhhqth08598.service.BudgetTierService();
    private final GameService games = new GameService();

    public static class View {
        public PresetBuildDAO.Row row;
        public List<BuildPartItem> parts;
        public String tierName = "";
        public String headroom = "";
        public double perMillion;          // điểm hiệu năng trên mỗi triệu đồng

        // JSP/EL chỉ đọc được qua getter, không đọc trực tiếp trường public.
        public PresetBuildDAO.Row getRow() { return row; }
        public List<BuildPartItem> getParts() { return parts; }
        public String getTierName() { return tierName; }
        public String getHeadroom() { return headroom; }
        public double getPerMillion() { return perMillion; }
    }

    /** Sinh các cấu hình mẫu còn thiếu. Trả về số cấu hình mới tạo. */
    public int ensurePresets() {
        int created = 0;
        int ram = closest(recommend.availableRamSizes(), 16);
        int fps = closest(recommend.availableMonitorRefreshRates(), 144);
        if (ram <= 0 || fps <= 0) return 0;

        for (int m : BUDGETS_MILLION) {
            double budget = m * 1_000_000d;
            for (String purpose : PURPOSES) {
                created += tryCreate(BY_NEED, "Mẫu " + purposeLabel(purpose) + " - " + m + " triệu",
                        purpose, budget, () -> recommend.recommend(budget, purpose, "balanced", "general", ram, fps,
                                List.of(), "1080p", "HIGH", 0, false, "ANY"));
            }
            created += tryCreate(BY_BUDGET, "Mẫu tối ưu chi phí - " + m + " triệu", "gaming", budget,
                    () -> recommend.recommend(budget, "gaming", "cost", "general", ram, fps,
                            List.of(), "1080p", "HIGH", 0, false, "ANY"));
            created += tryCreate(UPGRADABLE, "Mẫu dễ nâng cấp - " + m + " triệu", "gaming", budget,
                    () -> recommend.recommendUpgradable(budget, "gaming", ram, fps, List.of()));
        }
        for (Games g : games.getActiveGames()) {
            if (g.getGameId() == null) continue;
            for (int m : new int[]{15, 20, 25, 30}) {
                double budget = m * 1_000_000d;
                List<Integer> ids = List.of(g.getGameId());
                created += tryCreate(BY_GAME, "Mẫu " + g.getGameName() + " - " + m + " triệu", "gaming", budget,
                        () -> recommend.recommend(budget, "gaming", "balanced", "general", ram, fps,
                                ids, "1080p", "HIGH", 0, false, "ANY"));
            }
        }
        return created;
    }

    /** UC 120–122, 126: danh sách cấu hình mẫu kèm linh kiện, đã loại cấu hình hết hàng. */
    public List<View> list(String type, Integer profileId, Double minBudget, Double maxBudget, Integer gameId) {
        String gameName = null;
        if (gameId != null) {
            for (Games g : games.getActiveGames()) if (gameId.equals(g.getGameId())) gameName = g.getGameName();
            if (gameName == null) return List.of();
        }
        String effectiveType = (type != null && !type.isBlank()) ? type : (gameId != null ? BY_GAME : null);
        String needle = gameName == null ? null : "Mẫu " + gameName + " - ";
        List<View> out = new ArrayList<>();
        for (PresetBuildDAO.Row r : dao.list(effectiveType, profileId, minBudget, maxBudget)) {
            if (needle != null && !r.name.startsWith(needle)) continue;
            View v = new View();
            v.row = r;
            v.parts = buildService.getSelectedParts(r.buildId);
            if (v.parts.isEmpty()) continue;
            var tier = tiers.findTier(java.math.BigDecimal.valueOf(r.budget));
            if (tier != null) v.tierName = tier.getTierName();
            if (UPGRADABLE.equals(r.type)) v.headroom = headroomOf(v.parts);
            v.perMillion = r.totalPrice > 0 ? r.performanceScore / (r.totalPrice / 1_000_000d) : 0;
            out.add(v);
        }
        return out;
    }

    /** Nhân bản cấu hình mẫu thành cấu hình riêng của người dùng (hoặc khách). */
    public PcBuilds useAsOwnBuild(int presetId, Integer userId) {
        if (!dao.isPreset(presetId)) throw new IllegalArgumentException("Cấu hình mẫu không tồn tại");
        PcBuilds src = buildService.get(presetId);
        List<BuildPartItem> items = buildService.getSelectedParts(presetId);
        for (BuildPartItem it : items) {
            if (!buildService.isAvailablePart(it.getPartId()))
                throw new IllegalArgumentException("Linh kiện " + it.getPartName() + " vừa hết hàng. Vui lòng chọn cấu hình mẫu khác.");
        }
        PcBuilds copy = buildService.create(userId, src.getBuildName().replaceFirst("^Mẫu ", "Build "), src.getEstimatedBudget());
        for (BuildPartItem it : items) buildService.setPart(copy.getBuildId(), it.getPartId(), it.getQuantity());
        dao.setCopiedFrom(copy.getBuildId(), presetId);
        return buildService.get(copy.getBuildId());
    }

    // ---------------------------------------------------------------- nội bộ

    private interface PartsSupplier { List<Parts> get(); }

    /** @return 1 nếu tạo mới, 0 nếu đã có bản còn hàng hoặc kho/ngân sách không ghép được. */
    private int tryCreate(String type, String name, String purpose, double budget, PartsSupplier supplier) {
        Integer existing = dao.findIdByName(name);
        if (existing != null) {
            boolean allAvailable = true;
            List<BuildPartItem> items = buildService.getSelectedParts(existing);
            if (items.isEmpty()) allAvailable = false;
            for (BuildPartItem it : items) if (!buildService.isAvailablePart(it.getPartId())) { allAvailable = false; break; }
            if (allAvailable) return 0;
            dao.softDelete(existing);
        }
        List<Parts> parts;
        try {
            parts = supplier.get();
        } catch (IllegalArgumentException cannotFit) {
            return 0;                       // kho hoặc ngân sách chưa đủ cho mẫu này
        }
        if (parts == null || parts.isEmpty()) return 0;
        double total = parts.stream().mapToDouble(recommend::price).sum();
        if (total > budget) return 0;

        Integer profileId = requirements.findActiveProfileId(purpose);
        int id = -1;
        try (Connection con = DBConnect.getConnection()) {
            id = dao.insert(con, name, type, profileId, budget, score(parts));
            for (Parts p : parts) buildService.setPart(id, p.getPartId(), 1);
            return 1;
        } catch (Exception e) {
            e.printStackTrace();
            if (id > 0) dao.softDelete(id);     // không để lại mẫu dở dang
            return 0;
        }
    }

    // Sinh mẫu mất vài chục giây nên chạy nền, tối đa 1 lần / 10 phút.
    private static final java.util.concurrent.atomic.AtomicBoolean RUNNING = new java.util.concurrent.atomic.AtomicBoolean(false);
    private static volatile long lastRun = 0;

    public static boolean isRefreshing() { return RUNNING.get(); }

    public void refreshAsyncIfStale() {
        if (lastRun != 0 && System.currentTimeMillis() - lastRun < 600_000) return;
        if (!RUNNING.compareAndSet(false, true)) return;
        Thread t = new Thread(() -> {
            try { ensurePresets(); }
            catch (Exception e) { e.printStackTrace(); }
            finally { lastRun = System.currentTimeMillis(); RUNNING.set(false); }
        }, "preset-builder");
        t.setDaemon(true);
        t.start();
    }

    private int score(List<Parts> parts) {
        int cpu = 0, gpu = 0;
        for (Parts p : parts) {
            int s = p.getGamingPerformanceScore() == null ? 0 : p.getGamingPerformanceScore();
            if (p.getCategoryId() == 1) cpu = s;
            if (p.getCategoryId() == 4) gpu = s;
        }
        return (int) Math.round(cpu * 0.4 + gpu * 0.6);
    }

    private String headroomOf(List<BuildPartItem> items) {
        List<Parts> ps = new ArrayList<>();
        for (BuildPartItem it : items) {
            Parts p = new Parts();
            p.setPartId(it.getPartId());
            p.setCategoryId(it.getCategoryId());
            ps.add(p);
        }
        return recommend.upgradeHeadroomSummary(ps);
    }

    private int closest(List<Integer> options, int preferred) {
        int best = -1;
        for (int o : options) if (best < 0 || Math.abs(o - preferred) < Math.abs(best - preferred)) best = o;
        return best;
    }

    public static String purposeLabel(String purpose) {
        return switch (purpose.toLowerCase(Locale.ROOT)) {
            case "gaming" -> "Gaming";
            case "design" -> "Đồ họa / Thiết kế";
            case "office" -> "Văn phòng";
            case "streaming" -> "Livestream";
            case "video" -> "Dựng phim / Video";
            default -> purpose;
        };
    }
}
