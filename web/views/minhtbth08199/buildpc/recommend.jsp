<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp" />
<jsp:include page="/views/components/sidebar.jsp" />
<div class="container py-5">
 <div class="row justify-content-center"><div class="col-lg-9">
  <div class="p-4 p-md-5 rounded-4 text-white mb-4" style="background:linear-gradient(125deg,#151d2e,#29446c)">
   <span class="badge text-bg-danger mb-2">GEARZONE PC BUILDER</span><h1 class="fw-bold">Tìm cấu hình phù hợp</h1>
   <p class="mb-0 text-white-50">Cho GearZone biết mục đích sử dụng và ngân sách để được gợi ý cấu hình.</p>
  </div>
  <c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}"/></div></c:if>
  <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-4 p-md-5">
   <h3 class="fw-bold mb-1">Nhu cầu sử dụng</h3><p class="text-muted mb-4">Dành cho mọi nhu cầu. Chọn game nếu muốn ưu tiên benchmark FPS theo game.</p>
   <form method="post" action="${pageContext.request.contextPath}/recommend-pc"><div class="row g-3">
    <div class="col-md-6"><label class="form-label fw-semibold">Mục đích chính *</label><select class="form-select" name="purpose" required>
     <option value="gaming" ${param.purpose == 'gaming' ? 'selected' : ''}>Gaming</option><option value="design" ${param.purpose == 'design' ? 'selected' : ''}>Đồ họa / thiết kế</option><option value="office" ${param.purpose == 'office' ? 'selected' : ''}>Văn phòng</option><option value="streaming" ${param.purpose == 'streaming' ? 'selected' : ''}>Livestream</option><option value="video" ${param.purpose == 'video' ? 'selected' : ''}>Dựng phim / video</option>
    </select></div>
    <div class="col-md-6"><label class="form-label fw-semibold">Ngân sách (₫) *</label><input class="form-control" type="text" inputmode="numeric" id="budgetInput" name="budget" value="${param.budget}" placeholder="VD: 20.000.000" required><div class="form-text">Từ 3.000.000 đến 500.000.000 đồng.</div></div>
   <div class="col-md-6"><label class="form-label fw-semibold">Game muốn chơi <span class="text-muted fw-normal">(tùy chọn, tối đa 5)</span></label>
    <div class="recommend-game-list" id="recommendGameList">
     <label class="recommend-game-option"><input class="form-check-input recommend-game-checkbox" type="checkbox" name="gameProfiles" value="valorant"><span>Valorant</span></label>
     <label class="recommend-game-option"><input class="form-check-input recommend-game-checkbox" type="checkbox" name="gameProfiles" value="lol"><span>Liên Minh Huyền Thoại</span></label>
     <label class="recommend-game-option"><input class="form-check-input recommend-game-checkbox" type="checkbox" name="gameProfiles" value="cs2"><span>Counter-Strike 2</span></label>
     <label class="recommend-game-option"><input class="form-check-input recommend-game-checkbox" type="checkbox" name="gameProfiles" value="minecraft"><span>Minecraft</span></label>
     <label class="recommend-game-option"><input class="form-check-input recommend-game-checkbox" type="checkbox" name="gameProfiles" value="pubg"><span>PUBG: Battlegrounds</span></label>
    </div>
    <div class="form-text">Đánh dấu game muốn chơi. Game có trong kho benchmark sẽ giúp xếp hạng VGA theo FPS; game chưa có dữ liệu vẫn dùng làm tiêu chí tư vấn.</div><div class="small text-danger mt-1 d-none" id="recommendGameLimit">Bạn chỉ có thể chọn tối đa 5 game.</div></div>
   <div class="col-md-6"><label class="form-label fw-semibold">Độ phân giải mục tiêu</label><select class="form-select" name="resolution"><option value="1080p" ${param.resolution == '1440p' || param.resolution == '2K' || param.resolution == '4K' ? '' : 'selected'}>1080p</option><option value="1440p" ${param.resolution == '1440p' ? 'selected' : ''}>1440p</option><option value="2K" ${param.resolution == '2K' ? 'selected' : ''}>2K</option><option value="4K" ${param.resolution == '4K' ? 'selected' : ''}>4K</option></select></div>
    <div class="col-md-6"><label class="form-label fw-semibold">FPS mong muốn</label><select class="form-select" name="fps" required><c:forEach var="hz" items="${fpsOptions}"><option value="${hz}" ${param.fps == hz ? 'selected' : ''}><c:out value="${hz}"/> Hz</option></c:forEach></select><div class="form-text">Lựa chọn theo tần số màn hình đang còn hàng.</div></div>
   <div class="col-md-6"><label class="form-label fw-semibold">RAM mong muốn</label><select class="form-select" name="ram" required><c:forEach var="ramSize" items="${ramOptions}"><option value="${ramSize}" ${param.ram == ramSize ? 'selected' : ''}><c:out value="${ramSize}"/> GB</option></c:forEach></select><div class="form-text">Cấu hình sẽ chọn đúng dung lượng RAM này.</div></div>
   <div class="col-md-6"><label class="form-label fw-semibold">Dung lượng SSD tối thiểu</label><select class="form-select" name="storageGb"><option value="0">Không ưu tiên</option><c:forEach var="capacity" items="${ssdStorageOptions}"><option value="${capacity}" ${param.storageGb == capacity ? 'selected' : ''}><c:out value="${capacity}"/> GB trở lên</option></c:forEach></select><div class="form-text">Chỉ đề xuất SSD còn hàng có dung lượng đạt mức đã chọn.</div></div>
   <div class="col-md-6"><label class="form-label fw-semibold">Mức đồ họa tham khảo</label><select class="form-select" name="graphicsPreset"><option value="LOW" ${param.graphicsPreset == 'LOW' ? 'selected' : ''}>Thấp</option><option value="MEDIUM" ${param.graphicsPreset == 'MEDIUM' ? 'selected' : ''}>Trung bình</option><option value="HIGH" ${empty param.graphicsPreset || param.graphicsPreset == 'HIGH' ? 'selected' : ''}>Cao</option><option value="ULTRA" ${param.graphicsPreset == 'ULTRA' ? 'selected' : ''}>Ultra</option></select></div>
   <div class="col-md-6"><label class="form-label fw-semibold">Phong cách thiết kế</label><select class="form-select" name="designStyle"><option value="ANY" ${empty param.designStyle || param.designStyle == 'ANY' ? 'selected' : ''}>Không ưu tiên</option><option value="MINIMAL" ${param.designStyle == 'MINIMAL' ? 'selected' : ''}>Tối giản</option><option value="BLACK" ${param.designStyle == 'BLACK' ? 'selected' : ''}>Tông đen</option><option value="WHITE" ${param.designStyle == 'WHITE' ? 'selected' : ''}>Tông trắng</option><option value="RGB" ${param.designStyle == 'RGB' ? 'selected' : ''}>RGB</option></select></div>
    <div class="col-md-6"><label class="form-label fw-semibold">Ưu tiên</label><select class="form-select" name="priority"><option value="balanced" ${param.priority == 'gpu' || param.priority == 'cpu' || param.priority == 'cost' ? '' : 'selected'}>Cân bằng</option><option value="gpu" ${param.priority == 'gpu' ? 'selected' : ''}>Hiệu năng đồ họa</option><option value="cpu" ${param.priority == 'cpu' ? 'selected' : ''}>Hiệu năng CPU</option><option value="cost" ${param.priority == 'cost' ? 'selected' : ''}>Tối ưu chi phí</option></select></div>
    <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" name="rgb" value="true" id="rgb" ${param.rgb == 'true' ? 'checked' : ''}><label class="form-check-label" for="rgb">Ưu tiên linh kiện có RGB</label></div></div>
    <div class="col-12 d-flex justify-content-end mt-4"><button class="btn btn-danger btn-lg px-4" type="submit"><i class="fas fa-wand-magic-sparkles me-2"></i>Nhận gợi ý cấu hình</button></div>
   </div></form>
  </div></div>
  <c:if test="${not empty recommendationOptions}">
   <div class="mt-4"><div class="d-flex justify-content-between align-items-end flex-wrap gap-2 mb-3"><div><h2 class="h4 fw-bold mb-1">Chọn phương án cấu hình</h2><p class="text-muted mb-0">So sánh các cách phân bổ cùng ngân sách. Build chỉ được lưu khi bạn chọn.</p></div><span class="badge text-bg-light border">${recommendationOptions.size()} phương án</span></div>
    <div class="row g-3"><c:forEach var="option" items="${recommendationOptions}" varStatus="loop"><div class="col-lg-4"><div class="card h-100 border-0 shadow-sm rounded-4"><div class="card-body d-flex flex-column"><span class="badge text-bg-danger align-self-start mb-2"><c:out value="${option.label}"/></span><div class="fs-4 fw-bold text-danger"><fmt:formatNumber value="${option.totalPrice}" type="number" groupingUsed="true"/> ₫</div><div class="small text-muted mb-3">Ngân sách <fmt:formatNumber value="${option.budget}" type="number" groupingUsed="true"/> ₫</div><ul class="list-unstyled small flex-grow-1 mb-3"><c:forEach var="part" items="${option.parts}"><li class="d-flex justify-content-between gap-2 border-bottom py-2"><span class="text-truncate"><c:out value="${part.partName}"/></span><span class="text-nowrap"><fmt:formatNumber value="${part.salePrice != null ? part.salePrice : part.basePrice}" type="number" groupingUsed="true"/> ₫</span></li></c:forEach></ul><form method="post" action="${pageContext.request.contextPath}/recommend-pc"><input type="hidden" name="action" value="chooseOption"><input type="hidden" name="optionIndex" value="${loop.index}"><button class="btn btn-danger w-100">Chọn cấu hình này</button></form></div></div></div></c:forEach></div>
   </div>
  </c:if>
 </div></div>
</div>
<style>
.recommend-game-list{max-height:150px;overflow-y:auto;border:1px solid #dce3ec;border-radius:.65rem;background:#f8fafc;padding:.35rem .55rem}
.recommend-game-option{display:flex;align-items:center;gap:.55rem;padding:.45rem .35rem;border-radius:.4rem;cursor:pointer}
.recommend-game-option:hover{background:#eef2f7}
.recommend-game-option .form-check-input{margin:0;flex:0 0 auto}
</style>
<script>
(function () {
    const gameList = document.getElementById('recommendGameList');
    if (gameList) {
        const gameBoxes = Array.from(gameList.querySelectorAll('.recommend-game-checkbox'));
        const limitMessage = document.getElementById('recommendGameLimit');
        gameBoxes.forEach(function (box) {
            box.addEventListener('change', function () {
                if (gameBoxes.filter(function (item) { return item.checked; }).length > 5) {
                    box.checked = false;
                    limitMessage.classList.remove('d-none');
                } else {
                    limitMessage.classList.add('d-none');
                }
            });
        });
    }
    const budgetInput = document.getElementById('budgetInput');
    if (!budgetInput) return;
    function formatDots(raw) {
        const digits = (raw || '').replace(/\D+/g, '');
        if (!digits) return '';
        return digits.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    }
    budgetInput.value = formatDots(budgetInput.value);
    budgetInput.addEventListener('input', function () {
        this.value = formatDots(this.value);
    });
    if (budgetInput.form) {
        budgetInput.form.addEventListener('submit', function () {
            budgetInput.value = (budgetInput.value || '').replace(/\D+/g, '');
        });
    }
})();
</script>
<jsp:include page="/views/components/footer.jsp" />
