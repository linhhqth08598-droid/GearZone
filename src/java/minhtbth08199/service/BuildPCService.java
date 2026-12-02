package minhtbth08199.service;

import fourSome.model.Parts;
import fourSome.model.PcBuildDetails;
import fourSome.model.PcBuilds;
import fourSome.url.DBConnect;
import java.security.SecureRandom;
import java.sql.Connection;
import java.util.List;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import minhtbth08199.dao.BuildPartsDAO;
import minhtbth08199.dao.PcBuildDetailsDAO;
import minhtbth08199.dao.PcBuildsDAO;
import minhtbth08199.model.BuildPartItem;
import khanhnb08894.service.CompatibilityService;
import fourSome.model.CompatibilityResult;

public class BuildPCService {
    private final PcBuildsDAO builds = new PcBuildsDAO();
    private final PcBuildDetailsDAO details = new PcBuildDetailsDAO();
    private final BuildPartsDAO parts = new BuildPartsDAO();
    private final CompatibilityService compatibility = new CompatibilityService();

    public PcBuilds create(Integer userId, String name) {
        return create(userId, name, null);
    }

    public PcBuilds create(Integer userId, String name, Double estimatedBudget) {
        if (estimatedBudget != null && (!Double.isFinite(estimatedBudget) || estimatedBudget < 0 || estimatedBudget > 500_000_000))
            throw new IllegalArgumentException("Ngân sách cấu hình không hợp lệ");
        String safeName = name == null || name.trim().isEmpty() ? "Cấu hình mới" : name.trim();
        try (Connection con = DBConnect.getConnection()) {
            con.setAutoCommit(false);
            try { int id = builds.create(con, userId, safeName, token(), estimatedBudget); builds.updateTotal(con, id); con.commit(); return builds.findById(id); }
            catch (Exception e) { con.rollback(); throw e; }
        } catch (Exception e) { throw new IllegalStateException("Không thể tạo cấu hình", e); }
    }

    /** Giá luôn đọc lại từ DB, không nhận giá từ trình duyệt. */
    public PcBuilds setPart(int buildId, int partId, int quantity) {
        if (quantity < 1 || quantity > 32) throw new IllegalArgumentException("Số lượng linh kiện không hợp lệ");
        if (builds.findById(buildId) == null) throw new IllegalArgumentException("Cấu hình không tồn tại");
        Parts part = parts.findAvailableById(partId);
        if (part == null) throw new IllegalArgumentException("Linh kiện không tồn tại, đã ngừng bán hoặc hết hàng");
        double price = part.getSalePrice() != null ? part.getSalePrice() : part.getBasePrice();
        try (Connection con = DBConnect.getConnection()) {
            con.setAutoCommit(false);
            try { details.removeOtherPartsInCategory(con, buildId, part.getCategoryId(), partId); details.upsert(con, buildId, partId, quantity, price); builds.updateTotal(con, buildId); con.commit(); refreshCompatibility(buildId); return builds.findById(buildId); }
            catch (Exception e) { con.rollback(); throw e; }
        } catch (Exception e) { throw new IllegalStateException("Không thể cập nhật cấu hình", e); }
    }

    public PcBuilds removePart(int buildId, int partId) {
        try (Connection con = DBConnect.getConnection()) { con.setAutoCommit(false); try { details.remove(con, buildId, partId); builds.updateTotal(con, buildId); con.commit(); refreshCompatibility(buildId); return builds.findById(buildId); } catch (Exception e) { con.rollback(); throw e; } }
        catch (Exception e) { throw new IllegalStateException("Không thể xóa linh kiện", e); }
    }

    public PcBuilds replacePart(int buildId, int oldPartId, int newPartId, int quantity) {
        if (quantity < 1 || quantity > 32) {
            throw new IllegalArgumentException("Số lượng linh kiện không hợp lệ");
        }
        if (builds.findById(buildId) == null) {
            throw new IllegalArgumentException("Cấu hình không tồn tại");
        }
        Parts replacement = parts.findAvailableById(newPartId);
        if (replacement == null) {
            throw new IllegalArgumentException("Linh kiện thay thế không tồn tại, đã ngừng bán hoặc hết hàng");
        }
        double price = replacement.getSalePrice() != null ? replacement.getSalePrice() : replacement.getBasePrice();
        try (Connection con = DBConnect.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (oldPartId > 0) {
                    details.remove(con, buildId, oldPartId);
                }
                details.removeOtherPartsInCategory(con, buildId, replacement.getCategoryId(), newPartId);
                details.upsert(con, buildId, newPartId, quantity, price);
                builds.updateTotal(con, buildId);
                con.commit();
                refreshCompatibility(buildId);
                return builds.findById(buildId);
            } catch (Exception e) {
                con.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Không thể thay thế linh kiện trong cấu hình", e);
        }
    }
    public PcBuilds get(int buildId) { return builds.findById(buildId); }
    public PcBuilds getShared(String token) { return token == null ? null : builds.findByShareToken(token); }
    public boolean isAvailablePart(int partId) { return parts.findAvailableById(partId) != null; }
    public List<PcBuildDetails> getDetails(int buildId) { return details.findByBuildId(buildId); }
    public List<minhtbth08199.model.BuildPartItem> getSelectedParts(int buildId) { return parts.findSelectedByBuildId(buildId); }
    public boolean delete(int buildId, Integer userId) { return builds.softDelete(buildId, userId); }
    public boolean saveCompleted(int buildId, Integer userId, String buildName) {
        try (Connection con = DBConnect.getConnection()) {
            con.setAutoCommit(false);
            try {
                builds.updateTotal(con, buildId);
                boolean ok = builds.markSaved(buildId, userId, buildName);
                if (!ok) {
                    con.rollback();
                    return false;
                }
                con.commit();
                refreshCompatibility(buildId);
                return true;
            } catch (Exception e) {
                con.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Không thể lưu cấu hình hoàn thiện", e);
        }
    }
    private void refreshCompatibility(int buildId) {
        Map<String, Integer> ids = new HashMap<>();
        for (BuildPartItem item : parts.findSelectedByBuildId(buildId)) {
            String key = switch (item.getCategoryId()) {
                case 1 -> "cpu"; case 2 -> "main"; case 3 -> "ram";
                case 4 -> "vga"; case 7 -> "psu"; case 8 -> "case";
                case 9 -> "cooler"; default -> null;
            };
            if (key != null) ids.put(key, item.getPartId());
        }
        CompatibilityResult result = compatibility.checkBuild(ids);
        builds.updateCompatibility(buildId, result.isCompatible());
    }
    private String token() { byte[] bytes = new byte[24]; new SecureRandom().nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }

}
