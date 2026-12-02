package linhhqth08598.dao;

import fourSome.model.ProductReturns;
import fourSome.url.DBConnect;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO đổi trả / hoàn tiền (UC 288 - 295).
 * Luồng trạng thái: PENDING -> APPROVED -> RECEIVED -> REFUNDED  (hoặc PENDING -> REJECTED).
 */
public class ProductReturnsDAO {

    /** Số ngày tối đa được đổi trả kể từ lúc giao hàng (UC 289). */
    public static final int RETURN_WINDOW_DAYS = 7;

    private static final String SELECT_FULL
            = "SELECT r.*, p.part_name, o.order_code, u.full_name, u.email "
            + "FROM product_returns r "
            + "JOIN orders o ON r.order_id = o.order_id "
            + "JOIN users u ON o.user_id = u.user_id "
            + "JOIN parts p ON r.part_id = p.part_id ";

    public List<ProductReturns> getAll() {
        return query(SELECT_FULL + "ORDER BY r.created_at DESC", null);
    }

    public List<ProductReturns> getAllReturnsForAdmin() {
        return getAll();
    }

    public List<ProductReturns> getByUserId(int userId) {
        return query(SELECT_FULL + "WHERE o.user_id = ? ORDER BY r.created_at DESC", userId);
    }

    public ProductReturns findById(int returnId) {
        List<ProductReturns> l = query(SELECT_FULL + "WHERE r.return_id = ?", returnId);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Chủ đơn hàng của yêu cầu đổi trả (để gửi thông báo). Trả -1 nếu không có. */
    public int findOwnerUserId(int returnId) {
        String sql = "SELECT o.user_id FROM product_returns r JOIN orders o ON r.order_id = o.order_id WHERE r.return_id = ?";
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return -1;
    }

    // ===================== UC 289: kiểm tra điều kiện đổi trả =====================
    /** @return null nếu đủ điều kiện, ngược lại là thông báo lỗi tiếng Việt. */
    public String checkEligibility(int userId, int orderId, int partId, int quantity) {
        String sql = "SELECT o.user_id, o.order_status, o.delivered_at, "
                + "SUM(oi.quantity) AS bought, "
                + "ISNULL((SELECT SUM(pr.quantity) FROM product_returns pr WHERE pr.order_id = o.order_id "
                + "        AND pr.part_id = ? AND pr.status <> 'REJECTED'), 0) AS already_returned, "
                + "DATEDIFF(DAY, o.delivered_at, GETDATE()) AS days_since "
                + "FROM orders o JOIN order_items oi ON o.order_id = oi.order_id "
                + "WHERE o.order_id = ? AND oi.part_id = ? "
                + "GROUP BY o.user_id, o.order_status, o.delivered_at, o.order_id";
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, partId);
            ps.setInt(2, orderId);
            ps.setInt(3, partId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "Không tìm thấy sản phẩm này trong đơn hàng!";
                if (rs.getInt("user_id") != userId) return "Đơn hàng này không thuộc tài khoản của bạn!";
                if (!"DELIVERED".equals(rs.getString("order_status"))) {
                    return "Chỉ được đổi trả đơn hàng đã giao thành công!";
                }
                if (rs.getTimestamp("delivered_at") == null) return "Đơn hàng chưa có ngày giao, chưa thể đổi trả!";
                if (rs.getInt("days_since") > RETURN_WINDOW_DAYS) {
                    return "Đã quá " + RETURN_WINDOW_DAYS + " ngày kể từ khi nhận hàng, không thể đổi trả!";
                }
                int remain = rs.getInt("bought") - rs.getInt("already_returned");
                if (remain <= 0) return "Sản phẩm này đã được yêu cầu đổi trả hết số lượng!";
                if (quantity > remain) return "Chỉ còn có thể đổi trả tối đa " + remain + " sản phẩm!";
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return "Lỗi hệ thống khi kiểm tra điều kiện đổi trả!";
        }
    }

    // ===================== UC 288: tiếp nhận yêu cầu =====================
    public boolean insertReturnRequest(ProductReturns request) {
        String sql = "INSERT INTO product_returns (order_id, part_id, quantity, serial_number, reason, status, created_at) "
                + "VALUES (?, ?, ?, ?, ?, 'PENDING', GETDATE())";
        try (Connection conn = DBConnect.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, request.getOrderId());
            ps.setInt(2, request.getPartId());
            ps.setInt(3, request.getQuantity());
            if (request.getSerialNumber() == null || request.getSerialNumber().trim().isEmpty()) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, request.getSerialNumber().trim());
            }
            ps.setString(5, request.getReason());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    // ===================== UC 290 / 291: duyệt hoặc từ chối =====================
    /** Chỉ cập nhật khi yêu cầu còn PENDING. Lưu người xử lý (processed_by). */
    public boolean updateReturnStatus(int returnId, String status, String rejectionReason, int staffId) {
        String sql = "UPDATE product_returns SET status = ?, rejection_reason = ?, processed_by = ? "
                + "WHERE return_id = ? AND status = 'PENDING'";
        try (Connection conn = DBConnect.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if ("REJECTED".equals(status)) ps.setString(2, rejectionReason);
            else ps.setNull(2, Types.NVARCHAR);
            ps.setInt(3, staffId);
            ps.setInt(4, returnId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    // ===================== UC 292 / 293: nhận hàng hoàn + ghi tình trạng =====================
    /**
     * @param restock true: hàng còn dùng được -> cộng lại tồn kho; false: hàng lỗi -> tính vào damaged_quantity.
     * @return null nếu thành công, ngược lại là thông báo lỗi.
     */
    public String receiveReturn(int returnId, String condition, boolean restock, int staffId) {
        try (Connection c = DBConnect.getConnection()) {
            c.setAutoCommit(false);
            try {
                int partId, qty;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT part_id, quantity FROM product_returns WITH (UPDLOCK) WHERE return_id = ? AND status = 'APPROVED'")) {
                    ps.setInt(1, returnId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return "Chỉ nhận hàng cho yêu cầu đã được duyệt!"; }
                        partId = rs.getInt(1);
                        qty = rs.getInt(2);
                    }
                }
                int before;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT stock_quantity FROM inventory WITH (UPDLOCK) WHERE part_id = ?")) {
                    ps.setInt(1, partId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return "Linh kiện chưa có bản ghi tồn kho!"; }
                        before = rs.getInt(1);
                    }
                }
                int change = restock ? qty : 0;
                String upd = restock
                        ? "UPDATE inventory SET stock_quantity = stock_quantity + ?, updated_at = GETDATE() WHERE part_id = ?"
                        : "UPDATE inventory SET damaged_quantity = damaged_quantity + ?, updated_at = GETDATE() WHERE part_id = ?";
                try (PreparedStatement ps = c.prepareStatement(upd)) {
                    ps.setInt(1, qty);
                    ps.setInt(2, partId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO inventory_transactions (part_id, transaction_type, quantity_change, quantity_before, quantity_after, "
                        + "reference_type, reference_id, reason, created_by, created_at, status) "
                        + "VALUES (?, 'CUSTOMER_RETURN', ?, ?, ?, 'RETURN', ?, ?, ?, GETDATE(), 'ACTIVE')")) {
                    ps.setInt(1, partId);
                    ps.setInt(2, change);
                    ps.setInt(3, before);
                    ps.setInt(4, before + change);
                    ps.setInt(5, returnId);
                    ps.setString(6, (restock ? "Nhập lại kho: " : "Hàng lỗi, không nhập kho: ") + condition);
                    ps.setInt(7, staffId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE product_returns SET status = 'RECEIVED', received_at = SYSDATETIME(), "
                        + "returned_condition = ?, processed_by = ? WHERE return_id = ?")) {
                    ps.setString(1, condition);
                    ps.setInt(2, staffId);
                    ps.setInt(3, returnId);
                    ps.executeUpdate();
                }
                c.commit();
                return null;
            } catch (Exception e) {
                c.rollback();
                e.printStackTrace();
                return "Lỗi hệ thống khi ghi nhận hàng hoàn trả!";
            } finally {
                c.setAutoCommit(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Không kết nối được cơ sở dữ liệu!";
        }
    }

    // ===================== UC 294: xử lý hoàn tiền =====================
    /** Số tiền tối đa được hoàn = đơn giá x số lượng trả (theo order_items). */
    public double maxRefundAmount(int returnId) {
        String sql = "SELECT r.quantity * (SUM(oi.unit_price * oi.quantity) * 1.0 / NULLIF(SUM(oi.quantity), 0)) "
                + "FROM product_returns r JOIN order_items oi ON oi.order_id = r.order_id AND oi.part_id = r.part_id "
                + "WHERE r.return_id = ? GROUP BY r.quantity";
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    public boolean refund(int returnId, double amount, String method, String txCode, int staffId) {
        String sql = "UPDATE product_returns SET status = 'REFUNDED', refund_amount = ?, refund_method = ?, "
                + "refund_transaction_code = ?, refunded_at = SYSDATETIME(), processed_by = ? "
                + "WHERE return_id = ? AND status = 'RECEIVED'";
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, java.math.BigDecimal.valueOf(amount));
            ps.setString(2, method);
            if (txCode == null || txCode.trim().isEmpty()) ps.setNull(3, Types.VARCHAR);
            else ps.setString(3, txCode.trim());
            ps.setInt(4, staffId);
            ps.setInt(5, returnId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); }
        return false;
    }

    // ===================== mapping =====================
    private List<ProductReturns> query(String sql, Integer param) {
        List<ProductReturns> list = new ArrayList<>();
        try (Connection c = DBConnect.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    private ProductReturns map(ResultSet rs) throws SQLException {
        ProductReturns r = new ProductReturns();
        r.setReturnId(rs.getInt("return_id"));
        r.setOrderId(rs.getInt("order_id"));
        r.setPartId(rs.getInt("part_id"));
        r.setQuantity(rs.getInt("quantity"));
        r.setSerialNumber(rs.getString("serial_number"));
        r.setReason(rs.getString("reason"));
        BigDecimalHolder.set(r, rs);
        r.setRefundMethod(rs.getString("refund_method"));
        r.setRefundTransactionCode(rs.getString("refund_transaction_code"));
        r.setRefundedAt(rs.getTimestamp("refunded_at"));
        r.setStatus(rs.getString("status"));
        r.setRejectionReason(rs.getString("rejection_reason"));
        r.setReceivedAt(rs.getTimestamp("received_at"));
        r.setReturnedCondition(rs.getString("returned_condition"));
        int pb = rs.getInt("processed_by");
        r.setProcessedBy(rs.wasNull() ? null : pb);
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setPartName(rs.getString("part_name"));
        r.setOrderCode(rs.getString("order_code"));
        r.setCustomerName(rs.getString("full_name"));
        r.setCustomerEmail(rs.getString("email"));
        return r;
    }

    /** Đọc refund_amount (có thể NULL). */
    private static final class BigDecimalHolder {
        static void set(ProductReturns r, ResultSet rs) throws SQLException {
            java.math.BigDecimal v = rs.getBigDecimal("refund_amount");
            r.setRefundAmount(v == null ? null : v.doubleValue());
        }
    }
}
