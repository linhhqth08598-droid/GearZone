package linhhqth08598.service;

import fourSome.model.SupportTicketMessages;
import fourSome.model.SupportTickets;
import fourSome.model.Users;
import linhhqth08598.dao.SupportTicketMessagesDAO;
import linhhqth08598.dao.SupportTicketsDAO;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SupportService {

    private final SupportTicketsDAO dao = new SupportTicketsDAO();
    private final SupportTicketMessagesDAO messagesDAO = new SupportTicketMessagesDAO();

    public String createTicket(int userId, String type, String subject, String content) {
        if (subject == null || subject.trim().isEmpty()) {
            return "Vui lòng nhập tiêu đề!";
        }
        if (content == null || content.trim().isEmpty()) {
            return "Vui lòng nhập nội dung!";
        }

        SupportTickets ticket = new SupportTickets();
        String ticketCode = "TK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ticket.setTicketCode(ticketCode);
        ticket.setUserId(userId);
        ticket.setTicketType(type);
        ticket.setSubject(subject.trim());
        ticket.setContent(content.trim());

        if (dao.insertTicket(ticket)) {
            return null;
        }
        return "Lỗi hệ thống khi gửi yêu cầu!";
    }

    public List<SupportTickets> getUserTickets(int userId) {
        return dao.getByUserId(userId);
    }

    public List<SupportTickets> getAllTicketsForAdmin() {
        return dao.getAllTicketsForAdmin();
    }

    public List<SupportTicketMessages> getMessagesByTicketId(int ticketId) {
        return messagesDAO.getByTicketId(ticketId);
    }

    public Map<Integer, List<SupportTicketMessages>> getMessagesMapForTickets(List<SupportTickets> tickets) {
        Map<Integer, List<SupportTicketMessages>> result = new LinkedHashMap<>();
        if (tickets == null || tickets.isEmpty()) {
            return result;
        }
        List<Integer> ids = new ArrayList<>();
        for (SupportTickets t : tickets) {
            if (t != null && t.getTicketId() != null) {
                ids.add(t.getTicketId());
                result.putIfAbsent(t.getTicketId(), new ArrayList<>());
            }
        }
        Map<Integer, List<SupportTicketMessages>> loaded = messagesDAO.getMessagesByTicketIds(ids);
        result.putAll(loaded);
        return result;
    }

    public String addTicketMessage(int ticketId, int senderId, String message, String attachmentUrl, boolean isAdmin) {
        if (ticketId <= 0) {
            return "Ticket không hợp lệ!";
        }
        if (message == null || message.trim().isEmpty()) {
            return "Vui lòng nhập nội dung tin nhắn!";
        }
        if (!messagesDAO.insertMessage(ticketId, senderId, message.trim(), attachmentUrl)) {
            return "Không thể gửi tin nhắn hỗ trợ!";
        }
        if (isAdmin) {
            dao.updateTicketStatus(ticketId, "IN_PROGRESS");
        }
        return null;
    }

    public String processTicket(int ticketId, String status, Users adminUser) {
        if (!"IN_PROGRESS".equals(status) && !"RESOLVED".equals(status) && !"CLOSED".equals(status)) {
            return "Trạng thái không hợp lệ!";
        }

        if (dao.updateTicketStatus(ticketId, status)) {
            AuditLogService auditLogService = new AuditLogService();
            auditLogService.logAction(adminUser.getUserId(), "UPDATE_TICKET_STATUS", "support_tickets", ticketId,
                "Admin " + adminUser.getEmail() + " đã chuyển trạng thái ticket thành: " + status);
            return null;
        }
        return "Lỗi cập nhật trạng thái!";
    }
}
