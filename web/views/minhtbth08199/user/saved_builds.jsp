<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp"/>
<jsp:include page="/views/components/sidebar.jsp"/>

<div class="container py-4">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
        <div>
            <h3 class="fw-bold mb-0"><i class="fas fa-bookmark text-danger me-2"></i>Cấu hình PC đã lưu</h3>
            <small class="text-muted">Danh sách cấu hình đã lưu (SAVED) hoặc bản nháp của bạn.</small>
        </div>
        <div class="d-flex gap-2">
            <a href="${pageContext.request.contextPath}/user/pc-build-history" class="btn btn-outline-secondary btn-sm">
                <i class="fas fa-history me-1"></i>Lịch sử cấu hình
            </a>
            <a href="${pageContext.request.contextPath}/build-pc" class="btn btn-danger btn-sm">
                <i class="fas fa-plus me-1"></i>Tạo cấu hình mới
            </a>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty buildHistoryList}">
            <div class="text-center py-5 bg-white rounded-4 shadow-sm">
                <p class="text-muted mb-3">Chưa có cấu hình PC nào trong danh sách.</p>
                <a href="${pageContext.request.contextPath}/build-pc" class="btn btn-danger">Tạo cấu hình ngay</a>
            </div>
        </c:when>
        <c:otherwise>
            <div class="row g-3">
                <c:forEach var="b" items="${buildHistoryList}">
                    <div class="col-md-6">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-4 d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                    <h5 class="fw-bold mb-0"><c:out value="${b.buildName}"/></h5>
                                    <span class="badge ${b.status == 'SAVED' ? 'bg-success' : 'bg-warning text-dark'}"><c:out value="${b.status}"/></span>
                                </div>
                                <div class="text-danger fw-bold fs-5 mb-2">
                                    <fmt:formatNumber value="${b.totalPrice}" type="currency" currencySymbol="₫" maxFractionDigits="0"/>
                                </div>
                                <div class="small text-muted mb-3">
                                    Ngày tạo: <fmt:formatDate value="${b.createdAt}" pattern="dd/MM/yyyy HH:mm"/>
                                </div>
                                <div class="mt-auto d-flex flex-wrap gap-2">
                                    <a href="${pageContext.request.contextPath}/build-pc?buildId=${b.buildId}" class="btn btn-sm btn-outline-primary">Mở trong Build PC</a>
                                    <a href="${pageContext.request.contextPath}/user/pc-build-history" class="btn btn-sm btn-outline-secondary">Quản lý / Chia sẻ</a>
                                </div>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<jsp:include page="/views/components/footer.jsp"/>