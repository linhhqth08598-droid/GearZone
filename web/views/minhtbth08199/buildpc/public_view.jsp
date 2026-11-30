<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp"/>
<jsp:include page="/views/components/sidebar.jsp"/>
<main class="container py-4">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-4">
        <div><div class="small text-muted">CẤU HÌNH ĐƯỢC CHIA SẺ</div><h1 class="h3 fw-bold mb-0"><c:out value="${build.buildName}"/></h1></div>
        <form method="post" action="${pageContext.request.contextPath}/build-pc">
            <input type="hidden" name="action" value="copyShared"/><input type="hidden" name="token" value="${param.token}"/>
            <button class="btn btn-danger"><i class="fas fa-copy me-1"></i>Sao chép vào Build PC của tôi</button>
        </form>
    </div>
    <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3 p-md-4">
        <div class="table-responsive"><table class="table align-middle"><thead><tr><th>Linh kiện</th><th class="text-end">Số lượng</th><th class="text-end">Đơn giá</th><th class="text-end">Tạm tính</th><th>Tồn kho</th></tr></thead><tbody>
            <c:forEach var="part" items="${parts}"><tr><td><c:out value="${part.partName}"/></td><td class="text-end">${part.quantity}</td><td class="text-end"><fmt:formatNumber value="${part.unitPrice}" type="number" groupingUsed="true"/> ₫</td><td class="text-end"><fmt:formatNumber value="${part.unitPrice * part.quantity}" type="number" groupingUsed="true"/> ₫</td><td><c:choose><c:when test="${part.availableQuantity >= part.quantity}"><span class="badge text-bg-success">Đủ hàng</span></c:when><c:otherwise><span class="badge text-bg-warning">Hiện không đủ hàng</span></c:otherwise></c:choose></td></tr></c:forEach>
        </tbody></table></div>
        <div class="d-flex justify-content-end fs-5 fw-bold">Tổng: <span class="text-danger ms-2"><fmt:formatNumber value="${build.totalPrice}" type="number" groupingUsed="true"/> ₫</span></div>
        <c:if test="${build.estimatedBudget != null}"><div class="text-end text-muted small mt-1">Ngân sách tham khảo: <fmt:formatNumber value="${build.estimatedBudget}" type="number" groupingUsed="true"/> ₫</div></c:if>
    </div></div>
</main>
<jsp:include page="/views/components/footer.jsp"/>
