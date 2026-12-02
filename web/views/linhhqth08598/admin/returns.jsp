<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<jsp:include page="/views/components/admin_header.jsp" />
<jsp:include page="/views/components/admin_sidebar.jsp" />

<div class="d-flex justify-content-between flex-wrap flex-md-nowrap align-items-center pt-3 pb-2 mb-3 border-bottom">
    <h1 class="h2"><i class="fas fa-undo-alt me-2"></i>Quản lý Yêu cầu Đổi trả &amp; Hoàn tiền</h1>
</div>

<c:if test="${not empty sessionScope.message}">
    <div class="alert alert-success alert-dismissible fade show" role="alert">
        <i class="fas fa-check-circle me-1"></i> <c:out value="${sessionScope.message}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="message" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.error}">
    <div class="alert alert-danger alert-dismissible fade show" role="alert">
        <i class="fas fa-exclamation-circle me-1"></i> <c:out value="${sessionScope.error}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <c:remove var="error" scope="session"/>
</c:if>

<div class="card shadow-sm border-0 rounded-4">
    <div class="card-body p-4">
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead class="table-light">
                    <tr>
                        <th>Mã YC</th>
                        <th>Đơn / Khách</th>
                        <th>Linh kiện</th>
                        <th>SL</th>
                        <th>Lý do khách</th>
                        <th>Trạng thái</th>
                        <th>Tình trạng hàng / Hoàn tiền</th>
                        <th>Ngày gửi</th>
                        <th class="text-center">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="r" items="${returnsList}">
                        <tr>
                            <td>#${r.returnId}</td>
                            <td>
                                <div class="fw-semibold"><c:out value="${r.orderCode}"/></div>
                                <small class="text-muted"><c:out value="${r.customerName}"/></small>
                            </td>
                            <td class="text-wrap" style="max-width:180px;"><c:out value="${r.partName}"/>
                                <c:if test="${not empty r.serialNumber}"><br><small class="text-muted">S/N: <c:out value="${r.serialNumber}"/></small></c:if>
                            </td>
                            <td>${r.quantity}</td>
                            <td class="text-wrap" style="max-width:220px;"><c:out value='${r.reason}'/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                    <c:when test="${r.status == 'APPROVED'}"><span class="badge bg-primary">Đã duyệt - chờ nhận hàng</span></c:when>
                                    <c:when test="${r.status == 'RECEIVED'}"><span class="badge bg-info text-dark">Đã nhận hàng - chờ hoàn tiền</span></c:when>
                                    <c:when test="${r.status == 'REFUNDED'}"><span class="badge bg-success">Đã hoàn tiền</span></c:when>
                                    <c:when test="${r.status == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                                    <c:otherwise><span class="badge bg-secondary">${r.status}</span></c:otherwise>
                                </c:choose>
                                <c:if test="${r.status == 'REJECTED' && not empty r.rejectionReason}">
                                    <div class="small text-danger mt-1"><c:out value="${r.rejectionReason}"/></div>
                                </c:if>
                            </td>
                            <td class="small text-wrap" style="max-width:220px;">
                                <c:if test="${not empty r.returnedCondition}">
                                    <div><i class="fas fa-box-open me-1"></i><c:out value="${r.returnedCondition}"/></div>
                                    <div class="text-muted"><fmt:formatDate value="${r.receivedAt}" pattern="dd/MM/yyyy HH:mm"/></div>
                                </c:if>
                                <c:if test="${r.status == 'REFUNDED'}">
                                    <div class="text-success fw-semibold"><fmt:formatNumber value="${r.refundAmount}" pattern="#,##0"/> ₫ (<c:out value="${r.refundMethod}"/>)</div>
                                    <c:if test="${not empty r.refundTransactionCode}"><div>Mã GD: <c:out value="${r.refundTransactionCode}"/></div></c:if>
                                    <div class="text-muted"><fmt:formatDate value="${r.refundedAt}" pattern="dd/MM/yyyy HH:mm"/></div>
                                </c:if>
                            </td>
                            <td><fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm"/></td>
                            <td class="text-center text-nowrap">
                                <c:if test="${r.status == 'PENDING'}">
                                    <form action="${pageContext.request.contextPath}/admin/returns" method="POST" class="d-inline">
                                        <input type="hidden" name="returnId" value="${r.returnId}">
                                        <input type="hidden" name="action" value="approve">
                                        <button type="submit" class="btn btn-sm btn-outline-success" onclick="return confirm('Duyệt yêu cầu này?');">
                                            <i class="fas fa-check"></i> Duyệt
                                        </button>
                                    </form>
                                    <button type="button" class="btn btn-sm btn-outline-danger ms-1" data-bs-toggle="modal" data-bs-target="#rejectModal-${r.returnId}">
                                        <i class="fas fa-times"></i> Từ chối
                                    </button>
                                </c:if>
                                <c:if test="${r.status == 'APPROVED'}">
                                    <button type="button" class="btn btn-sm btn-outline-primary" data-bs-toggle="modal" data-bs-target="#receiveModal-${r.returnId}">
                                        <i class="fas fa-box"></i> Nhận hàng
                                    </button>
                                </c:if>
                                <c:if test="${r.status == 'RECEIVED'}">
                                    <button type="button" class="btn btn-sm btn-outline-success" data-bs-toggle="modal" data-bs-target="#refundModal-${r.returnId}">
                                        <i class="fas fa-money-bill-wave"></i> Hoàn tiền
                                    </button>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
        <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="/admin/returns"/></jsp:include>
    </div>
</div>

<%-- Các modal đặt ngoài bảng --%>
<c:forEach var="r" items="${returnsList}">
    <c:if test="${r.status == 'PENDING'}">
    <div class="modal fade" id="rejectModal-${r.returnId}" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog"><div class="modal-content">
            <form action="${pageContext.request.contextPath}/admin/returns" method="POST">
                <div class="modal-header">
                    <h5 class="modal-title">Từ chối yêu cầu #${r.returnId}</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body">
                    <input type="hidden" name="returnId" value="${r.returnId}">
                    <input type="hidden" name="action" value="reject">
                    <label class="form-label">Lý do từ chối</label>
                    <textarea name="reason" class="form-control" rows="3" required placeholder="Nhập lý do từ chối..."></textarea>
                </div>
                <div class="modal-footer"><button type="submit" class="btn btn-danger">Xác nhận từ chối</button></div>
            </form>
        </div></div>
    </div>
    </c:if>

    <c:if test="${r.status == 'APPROVED'}">
    <div class="modal fade" id="receiveModal-${r.returnId}" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog"><div class="modal-content">
            <form action="${pageContext.request.contextPath}/admin/returns" method="POST">
                <div class="modal-header">
                    <h5 class="modal-title">Nhận hàng hoàn trả - yêu cầu #${r.returnId}</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body">
                    <input type="hidden" name="returnId" value="${r.returnId}">
                    <input type="hidden" name="action" value="receive">
                    <p class="mb-2">Linh kiện: <strong><c:out value="${r.partName}"/></strong> × ${r.quantity}</p>
                    <label class="form-label">Tình trạng linh kiện nhận lại</label>
                    <textarea name="condition" class="form-control" rows="3" required maxlength="450"
                              placeholder="VD: Nguyên seal, đủ phụ kiện / Trầy xước, lỗi không lên nguồn..."></textarea>
                    <div class="form-check mt-3">
                        <input class="form-check-input" type="checkbox" name="restock" value="1" id="restock-${r.returnId}" checked>
                        <label class="form-check-label" for="restock-${r.returnId}">Hàng còn dùng được - nhập lại kho</label>
                    </div>
                    <small class="text-muted">Bỏ chọn nếu hàng lỗi: số lượng được tính vào hàng hư hỏng, không cộng tồn kho.</small>
                </div>
                <div class="modal-footer"><button type="submit" class="btn btn-primary">Xác nhận đã nhận hàng</button></div>
            </form>
        </div></div>
    </div>
    </c:if>

    <c:if test="${r.status == 'RECEIVED'}">
    <div class="modal fade" id="refundModal-${r.returnId}" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog"><div class="modal-content">
            <form action="${pageContext.request.contextPath}/admin/returns" method="POST">
                <div class="modal-header">
                    <h5 class="modal-title">Hoàn tiền - yêu cầu #${r.returnId}</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body">
                    <input type="hidden" name="returnId" value="${r.returnId}">
                    <input type="hidden" name="action" value="refund">
                    <div class="mb-3">
                        <label class="form-label">Số tiền hoàn (₫)</label>
                        <input type="number" name="amount" class="form-control" min="1" step="1" required>
                    </div>
                    <div class="mb-3">
                        <label class="form-label">Phương thức hoàn tiền</label>
                        <select name="method" class="form-select" required>
                            <option value="ORIGINAL_PAYMENT">Hoàn về phương thức thanh toán gốc</option>
                            <option value="BANK_TRANSFER">Chuyển khoản ngân hàng</option>
                            <option value="CASH">Tiền mặt tại cửa hàng</option>
                        </select>
                    </div>
                    <div class="mb-3">
                        <label class="form-label">Mã giao dịch hoàn tiền (bắt buộc nếu không phải tiền mặt)</label>
                        <input type="text" name="txCode" class="form-control" maxlength="100">
                    </div>
                </div>
                <div class="modal-footer"><button type="submit" class="btn btn-success">Xác nhận hoàn tiền</button></div>
            </form>
        </div></div>
    </div>
    </c:if>
</c:forEach>

<jsp:include page="/views/components/footer.jsp" />
