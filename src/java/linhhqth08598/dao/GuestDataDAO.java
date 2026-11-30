package linhhqth08598.dao;

import fourSome.model.OrderHistoryItem;
import fourSome.model.PcBuildHistoryItem;
import fourSome.model.PriceDropNotifications;
import fourSome.model.UserWishlists;
import fourSome.url.DBConnect;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Đọc dữ liệu hiển thị cho khách vãng lai từ danh sách mã lưu trong cookie (xem fourSome.util.GuestData). */
public class GuestDataDAO {

    private static String marks(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(i == 0 ? "?" : ",?");
        return sb.toString();
    }

    private static void bind(PreparedStatement ps, List<Integer> ids) throws Exception {
        for (int i = 0; i < ids.size(); i++) ps.setInt(i + 1, ids.get(i));
    }

    /** Sản phẩm còn bán (dùng để chặn mã lạ khi thêm vào yêu thích / theo dõi giá). */
    public boolean partExists(int partId) {
        try (Connection c = DBConnect.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM parts WHERE part_id = ? AND status = 'ACTIVE'")) {
            ps.setInt(1, partId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (Exception e) { e.printStackTrace(); }
        return false;
    }

    /** Yêu thích của khách: partIds theo thứ tự thêm (mới nhất ở cuối) -> hiển thị mới nhất trước. */
    public List<UserWishlists> wishlist(List<Integer> partIds) {
        List<UserWishlists> out = new ArrayList<>();
        if (partIds.isEmpty()) return out;
        Map<Integer, UserWishlists> byId = new HashMap<>();
        String sql = "SELECT p.part_id, p.part_name, p.product_code, ISNULL(p.sale_price, p.base_price) AS price, m.media_url "
                + "FROM parts p LEFT JOIN part_media m ON p.part_id = m.part_id AND m.is_primary = 1 AND m.status = 'ACTIVE' "
                + "WHERE p.status = 'ACTIVE' AND p.part_id IN (" + marks(partIds.size()) + ")";
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, partIds);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UserWishlists w = new UserWishlists();
                    w.setWishlistId(rs.getInt("part_id"));
                    w.setPartId(rs.getInt("part_id"));
                    w.setCreatedAt(new Date());
                    w.setStatus("ACTIVE");
                    w.setPartName(rs.getString("part_name"));
                    w.setProductCode(rs.getString("product_code"));
                    w.setSalePrice(rs.getDouble("price"));
                    w.setPrimaryImageUrl(rs.getString("media_url"));
                    byId.putIfAbsent(w.getPartId(), w);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        List<Integer> rev = new ArrayList<>(partIds);
        Collections.reverse(rev);
        for (Integer id : rev) if (byId.containsKey(id)) out.add(byId.get(id));
        return out;
    }

    /** Theo dõi giá của khách: partId -> giá mong muốn. notificationId = partId. */
    public List<PriceDropNotifications> alerts(Map<Integer, Double> targets) {
        List<PriceDropNotifications> out = new ArrayList<>();
        if (targets.isEmpty()) return out;
        List<Integer> ids = new ArrayList<>(targets.keySet());
        Map<Integer, PriceDropNotifications> byId = new HashMap<>();
        String sql = "SELECT p.part_id, p.part_name, ISNULL(p.sale_price, p.base_price) AS price, m.media_url "
                + "FROM parts p LEFT JOIN part_media m ON p.part_id = m.part_id AND m.is_primary = 1 "
                + "WHERE p.status = 'ACTIVE' AND p.part_id IN (" + marks(ids.size()) + ")";
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, ids);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PriceDropNotifications n = new PriceDropNotifications();
                    int pid = rs.getInt("part_id");
                    n.setNotificationId(pid);
                    n.setPartId(pid);
                    n.setTargetPrice(targets.get(pid));
                    n.setCurrentPrice(rs.getDouble("price"));
                    n.setIsNotified(n.getCurrentPrice() <= n.getTargetPrice());
                    n.setCreatedAt(new Date());
                    n.setStatus("ACTIVE");
                    n.setPartName(rs.getString("part_name"));
                    n.setImageUrl(rs.getString("media_url"));
                    byId.putIfAbsent(pid, n);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        Collections.reverse(ids);
        for (Integer id : ids) if (byId.containsKey(id)) out.add(byId.get(id));
        return out;
    }

    /** Lịch sử mua hàng của khách: các đơn có mã nằm trong cookie (đã ký). */
    public List<OrderHistoryItem> orderHistory(List<Integer> orderIds) {
        List<OrderHistoryItem> list = new ArrayList<>();
        if (orderIds.isEmpty()) return list;
        String sql = "SELECT o.order_id, o.order_code, o.order_status, o.created_at, o.final_amount, "
                + "oi.part_id, oi.quantity, oi.unit_price, oi.serial_number, p.part_name, m.media_url "
                + "FROM orders o "
                + "JOIN order_items oi ON o.order_id = oi.order_id "
                + "JOIN parts p ON oi.part_id = p.part_id "
                + "LEFT JOIN part_media m ON p.part_id = m.part_id AND m.is_primary = 1 "
                + "WHERE o.order_id IN (" + marks(orderIds.size()) + ") "
                + "ORDER BY o.created_at DESC";
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, orderIds);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderHistoryItem it = new OrderHistoryItem();
                    it.setOrderId(rs.getInt("order_id"));
                    it.setOrderCode(rs.getString("order_code"));
                    it.setOrderStatus(rs.getString("order_status"));
                    it.setOrderDate(rs.getTimestamp("created_at"));
                    it.setTotalAmount(rs.getDouble("final_amount"));
                    it.setPartId(rs.getInt("part_id"));
                    it.setPartName(rs.getString("part_name"));
                    it.setQuantity(rs.getInt("quantity"));
                    it.setUnitPrice(rs.getDouble("unit_price"));
                    it.setImageUrl(rs.getString("media_url"));
                    it.setSerialNumber(rs.getString("serial_number"));
                    it.setReviewed(false);
                    list.add(it);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    /** Lịch sử cấu hình PC của khách (cấu hình chưa gắn tài khoản, mã nằm trong cookie đã ký). */
    public List<PcBuildHistoryItem> buildHistory(List<Integer> buildIds) {
        List<PcBuildHistoryItem> list = new ArrayList<>();
        if (buildIds.isEmpty()) return list;
        UserWishlistsDAO detailDao = new UserWishlistsDAO();
        String sql = "SELECT build_id, build_name, total_price, created_at, status, share_token, review_rating, review_comment "
                + "FROM pc_builds WHERE user_id IS NULL AND status IN ('SAVED', 'DRAFT') AND build_id IN (" + marks(buildIds.size()) + ") "
                + "ORDER BY created_at DESC";
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, buildIds);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PcBuildHistoryItem it = new PcBuildHistoryItem();
                    it.setBuildId(rs.getInt("build_id"));
                    it.setBuildName(rs.getString("build_name"));
                    it.setTotalPrice(rs.getDouble("total_price"));
                    it.setCreatedAt(rs.getTimestamp("created_at"));
                    it.setStatus(rs.getString("status"));
                    it.setShareToken(rs.getString("share_token"));
                    it.setReviewRating(rs.getObject("review_rating", Integer.class));
                    it.setReviewComment(rs.getString("review_comment"));
                    it.setDetails(detailDao.getPcBuildDetails(it.getBuildId()));
                    list.add(it);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
}
