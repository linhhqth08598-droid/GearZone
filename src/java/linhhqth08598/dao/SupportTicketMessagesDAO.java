package linhhqth08598.dao;

import fourSome.model.SupportTicketMessages;
import fourSome.url.DBConnect;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SupportTicketMessagesDAO {

    private SupportTicketMessages mapRow(ResultSet rs) throws SQLException {
        SupportTicketMessages obj = new SupportTicketMessages();
        obj.setMessageId(rs.getInt("message_id"));
        obj.setTicketId(rs.getInt("ticket_id"));
        obj.setSenderId(rs.getInt("sender_id"));
        obj.setMessage(rs.getString("message"));
        obj.setAttachmentUrl(rs.getString("attachment_url"));
        obj.setCreatedAt(rs.getTimestamp("created_at"));
        obj.setStatus(rs.getString("status"));
        return obj;
    }

    public List<SupportTicketMessages> getAll() {
        List<SupportTicketMessages> list = new ArrayList<>();
        String sql = "SELECT * FROM [support_ticket_messages] ORDER BY created_at ASC, message_id ASC";

        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<SupportTicketMessages> getByTicketId(int ticketId) {
        List<SupportTicketMessages> list = new ArrayList<>();
        String sql = "SELECT * FROM [support_ticket_messages] WHERE ticket_id = ? ORDER BY created_at ASC, message_id ASC";

        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public Map<Integer, List<SupportTicketMessages>> getMessagesByTicketIds(List<Integer> ticketIds) {
        Map<Integer, List<SupportTicketMessages>> map = new LinkedHashMap<>();
        if (ticketIds == null || ticketIds.isEmpty()) {
            return map;
        }
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < ticketIds.size(); i++) {
            if (i > 0) placeholders.append(",");
            placeholders.append("?");
        }
        String sql = "SELECT * FROM [support_ticket_messages] WHERE ticket_id IN ("
                   + placeholders + ") ORDER BY created_at ASC, message_id ASC";

        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < ticketIds.size(); i++) {
                ps.setInt(i + 1, ticketIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SupportTicketMessages msg = mapRow(rs);
                    map.computeIfAbsent(msg.getTicketId(), k -> new ArrayList<>()).add(msg);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    public boolean insertMessage(int ticketId, int senderId, String message, String attachmentUrl) {
        String sql = "INSERT INTO [support_ticket_messages] (ticket_id, sender_id, message, attachment_url, created_at, status) "
                   + "VALUES (?, ?, ?, ?, GETDATE(), 'ACTIVE')";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            ps.setInt(2, senderId);
            ps.setString(3, message);
            ps.setString(4, (attachmentUrl == null || attachmentUrl.trim().isEmpty()) ? null : attachmentUrl.trim());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteMessageById(int messageId) {
        String sql = "DELETE FROM [support_ticket_messages] WHERE message_id = ?";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, messageId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
