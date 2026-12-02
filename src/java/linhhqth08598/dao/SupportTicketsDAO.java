package linhhqth08598.dao;

import fourSome.model.SupportTickets;
import fourSome.url.DBConnect;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SupportTicketsDAO {

    private SupportTickets mapTicketRow(ResultSet rs) throws SQLException {
        SupportTickets t = new SupportTickets();
        t.setTicketId(rs.getInt("ticket_id"));
        t.setTicketCode(rs.getString("ticket_code"));
        t.setUserId(rs.getInt("user_id"));
        t.setTicketType(rs.getString("ticket_type"));
        t.setSubject(rs.getString("subject"));
        t.setContent(rs.getString("content"));
        int partId = rs.getInt("part_id");
        t.setPartId(rs.wasNull() ? null : partId);
        int orderId = rs.getInt("order_id");
        t.setOrderId(rs.wasNull() ? null : orderId);
        int buildId = rs.getInt("build_id");
        t.setBuildId(rs.wasNull() ? null : buildId);
        int currentPcId = rs.getInt("current_pc_id");
        t.setCurrentPcId(rs.wasNull() ? null : currentPcId);
        int requirementId = rs.getInt("requirement_id");
        t.setRequirementId(rs.wasNull() ? null : requirementId);
        int assignedStaffId = rs.getInt("assigned_staff_id");
        t.setAssignedStaffId(rs.wasNull() ? null : assignedStaffId);
        t.setPriority(rs.getString("priority"));
        t.setStatus(rs.getString("status"));
        t.setCreatedAt(rs.getTimestamp("created_at"));
        t.setResolvedAt(rs.getTimestamp("resolved_at"));
        return t;
    }

    public SupportTickets findById(int ticketId) {
        String sql = "SELECT * FROM [support_tickets] WHERE ticket_id = ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapTicketRow(rs);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<SupportTickets> getAll() {
        List<SupportTickets> list = new ArrayList<>();
        String sql = "SELECT * FROM [support_tickets]";

        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapTicketRow(rs));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
    
        // 1. Tạo ticket mới
    public boolean insertTicket(SupportTickets ticket) {
        String sql = "INSERT INTO support_tickets (ticket_code, user_id, ticket_type, subject, content, "
                   + "part_id, order_id, build_id, current_pc_id, requirement_id, priority, status, created_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'OPEN', GETDATE())";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ticket.getTicketCode());
            ps.setInt(2, ticket.getUserId());
            ps.setString(3, ticket.getTicketType());
            ps.setString(4, ticket.getSubject());
            ps.setString(5, ticket.getContent());
            setNullableInt(ps, 6, ticket.getPartId());
            setNullableInt(ps, 7, ticket.getOrderId());
            setNullableInt(ps, 8, ticket.getBuildId());
            setNullableInt(ps, 9, ticket.getCurrentPcId());
            setNullableInt(ps, 10, ticket.getRequirementId());
            String prio = ticket.getPriority();
            if (!"LOW".equals(prio) && !"NORMAL".equals(prio) && !"HIGH".equals(prio)) {
                prio = "NORMAL";
            }
            ps.setString(11, prio);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private void setNullableInt(PreparedStatement ps, int idx, Integer val) throws SQLException {
        if (val == null || val <= 0) {
            ps.setNull(idx, Types.INTEGER);
        } else {
            ps.setInt(idx, val);
        }
    }

    // 2. Lấy danh sách ticket của user
    public List<SupportTickets> getByUserId(int userId) {
        List<SupportTickets> list = new ArrayList<>();
        String sql = "SELECT * FROM support_tickets WHERE user_id = ? ORDER BY created_at DESC";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTicketRow(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
    
        // Admin: Lấy tất cả ticket kèm tên user
    public List<SupportTickets> getAllTicketsForAdmin() {
        List<SupportTickets> list = new ArrayList<>();
        String sql = "SELECT t.*, u.full_name, u.email "
                   + "FROM support_tickets t "
                   + "JOIN users u ON t.user_id = u.user_id "
                   + "ORDER BY t.created_at DESC";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapTicketRow(rs));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // Admin: Cập nhật trạng thái ticket & nhân viên tiếp nhận (UC 309)
    public boolean updateTicketStatus(int ticketId, String status) {
        return updateTicketProcessing(ticketId, status, null, false);
    }

    public boolean updateTicketProcessing(int ticketId, String status, Integer assignedStaffId, boolean updateAssignee) {
        String sql = updateAssignee
                ? "UPDATE support_tickets SET status = ?, assigned_staff_id = ?, "
                  + "resolved_at = CASE WHEN ? IN ('RESOLVED', 'CLOSED') THEN COALESCE(resolved_at, GETDATE()) ELSE NULL END "
                  + "WHERE ticket_id = ?"
                : "UPDATE support_tickets SET status = ?, "
                  + "resolved_at = CASE WHEN ? IN ('RESOLVED', 'CLOSED') THEN COALESCE(resolved_at, GETDATE()) ELSE NULL END "
                  + "WHERE ticket_id = ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            ps.setString(idx++, status);
            if (updateAssignee) {
                setNullableInt(ps, idx++, assignedStaffId);
            }
            ps.setString(idx++, status);
            ps.setInt(idx, ticketId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
}
