# Tiến độ & Kế hoạch – GearZone (`khanhnb08894`)

| | |
|---|---|
| **Thành viên** | Nguyễn Bá Khánh – TH08894 (package `khanhnb08894`) |
| **Môn / Nhóm** | JAV102 – Nhóm 2 |
| **Công nghệ** | Java Servlet + JSP (Jakarta EE), SQL Server (JDBC), NetBeans, Controller → Service → DAO → Model |
| **Khối lượng được giao** | **114 usecase – 244,6 giờ (~30,6 ngày công, ~25% dự án)** |

---

## 1. Hiện trạng code (cập nhật 27/11/2026)

**Đã có sẵn & đã cập nhật**
- Model cho toàn bộ bảng, util: `FileUploadUtil`, `PaginationUtil`, `FormatUtil`, `Validator`, `Constants`.
- 26 DAO + `PurchaseOrderDetailDTO`: `PartsDAO`, `CategoriesDAO`, `BrandsDAO`, `ProductSeriesDAO`, `PartMediaDAO`, `PartSerialsDAO`, 10 bảng thông số (`SpecCpuDAO`, `SpecMainboardDAO`, `SpecRamDAO`, `SpecVgaDAO`, `SpecStorageDAO`, `SpecPsuDAO`, `SpecCaseDAO`, `SpecCoolerDAO`, `SpecMonitorDAO`, `SpecPeripheralDAO`), `CompatibilityConflictLogsDAO`, `ContactDAO`, `GamesDAO`, `GameFpsBenchmarksDAO`, `InventoryDAO`, `InventoryTransactionsDAO`, `SuppliersDAO`, `PurchaseOrdersDAO`, `PurchaseOrderDetailsDAO`, `SupplierReturnsDAO`.
- 18 Servlet (`HomeServlet`, `ProductServlet`, `CompareServlet`, `CompatibilityApiServlet`, `UploadApiServlet`, `ContactServlet`, `MediaServlet`, `AdminProductServlet`, `AdminCatalogServlet`, `AdminCompatibilityServlet`, `AdminGameServlet`, `AdminInventoryServlet`, `AdminInventoryTransactionsServlet`, `AdminPartSerialsServlet`, `AdminPurchaseServlet`, `AdminPurchaseDetailServlet`, `AdminPurchaseReturnsServlet`, `AdminSupplierServlet`) và 7 Service (`ProductService`, `CatalogService`, `CompatibilityService`, `InventoryService`, `SupplierService`, `GameService`, `SpecService`).
- 16 JSP trong `web/views/khanhnb08894/`: `home.jsp`, `contact.jsp`, `product/` (`list.jsp`, `detail.jsp`, `compare.jsp`), `admin/` (`products.jsp`, `product_form.jsp`, `catalog_brand.jsp`, `catalog_category.jsp`, `compatibility.jsp`, `games.jsp`, `inventory.jsp`, `purchases.jsp`, `purchase_form.jsp`, `suppliers.jsp`, `supplier_returns.jsp`).
- Bổ sung ngày 27/11/2026:
  - Rà và hoàn thiện đầy đủ các trường thông số kỹ thuật (`spec_*`) khi cập nhật sản phẩm (`SpecMainboardDAO.insertFull/updateFull`, `SpecVgaDAO.insertFull/updateFull`, `SpecMonitorDAO.insertFull/updateFull`, `SpecPeripheralDAO.insertFull/updateFull`, `AdminProductServlet.syncSpecByCategory` và modal sửa trong `web/views/khanhnb08894/admin/products.jsp`).
  - `AdminInventoryServlet` + `web/views/khanhnb08894/admin/inventory.jsp`: truyền và hiển thị danh sách **Cảnh báo sắp hết / hết hàng** (`getLowOrOutOfStockItems`) và **Tồn kho lâu ngày** (`getAgingStockItems` với bộ lọc `idleDays`).
  - `ProductServlet` + `web/views/khanhnb08894/product/detail.jsp`: truyền `availableStock` từ `InventoryService.getAvailable(partId)`, hiển thị số lượng sẵn có và bộ chọn số lượng cho cả **Thêm vào giỏ** và **Mua ngay**.
  - Phối hợp sửa lỗi giỏ hàng / mua ngay (`CartService`, `CartServlet`, `CheckoutServlet`, `PromotionService`, `OrderService`, `cart.jsp`, `payment.jsp`): tách riêng chế độ **Mua ngay** (`buyNow=1`) khỏi giỏ hàng chung, giữ các món đang để trong giỏ, không kéo dòng `quantity <= 0` vào đơn hàng, sửa lỗi biên dịch `CartService` & `PromotionService.previewItems(...)`, và cố định độ rộng cột bảng giỏ hàng (`table-layout:fixed` + `<colgroup>`).
  - **Sửa lỗi "sửa linh kiện không lưu" (`/admin/products`, `updateProduct`):** bấm Lưu thay đổi vẫn báo thành công nhưng giá trong DB không đổi (không có câu `UPDATE parts` nào tới SQL Server, POST trả 302 thay vì 303). Nguyên nhân: modal Sửa (và form `product_form.jsp`) gửi `multipart/form-data` kèm field của cả 10 loại linh kiện (~76 phần, kể cả section đang ẩn), vượt giới hạn `maxPartCount = 50` mặc định của Tomcat 10.1 nên Tomcat bỏ parse request, `request.getParameter("action")` trả `null` và servlet rơi xuống `sendRedirect` cuối hàm mà không báo lỗi. Cách sửa: thêm `syncSpecDisabled()` trong `products.jsp` và `product_form.jsp` để **disable input của các section thông số đang ẩn** (input disabled không được gửi), còn ~20–25 phần/request. Đồng thời hết lỗi trùng tên field giữa các section (`socketId`, `formFactor`, `capacityGb`, `hdmiPorts`, `displayportPorts`...) khiến `getParameter` có thể lấy nhầm giá trị của section ẩn. Đã test bằng request thật: sửa #121 (AMD Ryzen 7 9800X3D) giá gốc 10.900.000 / khuyến mãi 10.490.000 và thông số CPU đều lưu vào DB, POST trả 303; request có > 50 phần vẫn bị bỏ qua như cũ.
  - Bổ sung ngày 30/11/2026 (Kho, PO & Trả hàng NCC):
  - Bổ sung `deductStockForSupplierReturn` trong `SupplierService.updateSupplierReturnStatus(...)` (giao dịch JDBC): khi phiếu trả hàng NCC chuyển sang `COMPLETED`, tự trừ tồn kho (`inventory.stock_quantity`), cập nhật trạng thái serial `IN_STOCK` → `DEFECTIVE` / `RETURNED` (nếu có) và ghi biến động `SUPPLIER_RETURN` vào `inventory_transactions`.
  - Siết `PartSerialsDAO.releaseSerials(...)` chỉ nhả serial đang ở trạng thái `'SOLD'`.
  - Đã biên dịch sạch toàn bộ 263 file Java (`javac` JDK 21) và kiểm thử thực tế trên SQL Server `GearZone` (`InventoryService` điều chỉnh `ADJUSTMENT`/`DAMAGED`, cảnh báo hết hàng/tồn lâu ngày, thống kê 12 danh mục, lịch sử PO/NCC, tạo phiếu trả hàng NCC và chuyển `COMPLETED` trừ kho + ghi `SUPPLIER_RETURN`).
- **Lưu ý cho cả nhóm:** form `multipart/form-data` nào có hơn 50 field đều gặp lỗi tương tự (lỗi im lặng, không có exception). Nếu cần, có thể thêm `maxPartCount="-1"` vào `<Connector port="8080">` trong `conf/server.xml` của từng máy, nhưng cách an toàn hơn là chỉ gửi các field cần thiết.

---

## 2. Phân rã công việc theo module (5 module, 114 UC)

| # | Module | UC (STT trong Excel) | Số UC | Effort (giờ) | Bảng DB chính |
|---|---|---|---|---|---|
| A | Danh mục, thương hiệu, sản phẩm & thông số | 19–40 | 22 | 59,2 | `categories`, `brands`, `product_series`, `parts`, `spec_*`, `part_media` |
| B | Kiểm tra tương thích | 41–69 | 29 | 53,6 | `compatibility_rules`, `compatibility_conflict_logs`, `psu_power_rules`, `spec_*` |
| C | Lọc, sắp xếp, so sánh | 131–156, 158–160 | 29 | 47,3 | `parts`, `spec_*`, `part_reviews`, `game_fps_benchmarks` |
| D | Quản lý kho | 197–208, 210–215, 345 | 19 | 49,4 | `inventory`, `inventory_transactions`, `parts`, `orders` |
| E | Nhà cung cấp & đơn nhập hàng | 311–325 | 15 | 35,1 | `suppliers`, `purchase_orders`, `purchase_order_details`, `supplier_returns` |
| | **Tổng** | | **114** | **244,6** | |

---

## 3. Lộ trình thực hiện (theo tuần – cập nhật 27/11/2026)

### Tuần 0 – Chuẩn bị (≈ 0,5 tuần)
- [x] Import `GearZone.sql`, chạy được `DBConnect`, build NetBeans + Tomcat 10+.
- [ ] Chốt với nhóm: session `loggedUser`, quy ước URL, layout, **chữ ký các hàm service dùng chung**.
- [ ] Chuẩn bị dữ liệu mẫu: ít nhất 5–10 sản phẩm/loại linh kiện, có đủ cột `spec_*` để test tương thích.
- [ ] Tạo nhánh Git `khanhnb08894`.

### Tuần 1 – Module A (phần 1): Danh mục & sản phẩm (≈ 30h)
- [x] `CategoriesDAO`, `BrandsDAO`, `ProductSeriesDAO` + `CatalogService`: thêm danh mục, sửa tên, thêm thương hiệu và thêm dòng sản phẩm (`product_series`) (UC 19–22).
- [x] `PartsDAO` + 10 `Spec*DAO` + `SpecService` + `ProductService` (đã triển khai các hàm tìm/lọc/đọc spec/thêm/sửa/đổi trạng thái).
- [x] `AdminProductServlet` + `products.jsp`, `product_form.jsp`: cập nhật giá/trạng thái bán (`ACTIVE`/`HIDDEN`/`DISCONTINUED`), ghi nhật ký thao tác admin (`UPDATE_PRODUCT` vào `staff_audit_logs`), rà và lưu đầy đủ các trường `spec_*` khi cập nhật linh kiện (`insertFull`/`updateFull` và modal sửa), và đã test ẩn/hiện/cập nhật linh kiện trên web; đã sửa lỗi sửa linh kiện không lưu vào DB (giới hạn 50 phần multipart của Tomcat – xem bổ sung 27/11) và test lại sửa giá/khuyến mãi + thông số CPU lưu được.

### Tuần 2 – Module A (phần 2) + hiển thị cho khách (≈ 29h)
- [x] `UploadApiServlet` (`/api/upload`): hỗ trợ upload ảnh (`<= 10MB`), video (`<= 50MB`) hoặc link media vào bảng `part_media` và đặt ảnh chính (`is_primary`) (UC 34–35); đã test `GET` và `POST` thành công.
- [x] Cập nhật giá & giá khuyến mãi (UC 36–37) và thông số (UC 33) qua modal Sửa: đã test lưu được vào DB (thông số mới kiểm tra với CPU; các loại linh kiện khác cần test lại sau khi sửa lỗi multipart).
- [x] Tra cứu theo mã sản phẩm (UC 40): đã hỗ trợ tra cứu theo `product_code` qua `ProductService.findByProductCode`, lọc từ khóa `q` (`product_code LIKE ?`) và truy cập trực tiếp `/product?code=<SKU>` hoặc `/product?sku=<SKU>` (27/11/2026).
- [x] `ProductServlet` + `list.jsp` + `detail.jsp`: đã có bộ lọc đa tiêu chí, sắp xếp, phân trang (`PaginationUtil`), hiển thị số lượng sẵn có và bộ chọn số lượng khi thêm vào giỏ / mua ngay.

### Tuần 3 – Module B: Kiểm tra tương thích (53,6h)
- [x] `CompatibilityService` đã có engine kiểm tra nhiều cặp linh kiện, áp dụng quy tắc động `compatibility_rules`, gợi ý thay thế, hỗ trợ `checkBuild(List<Integer>)` và ghi log xung đột vào `compatibility_conflict_logs`.
- [x] `CompatibilityApiServlet` + `AdminCompatibilityServlet` + `compatibility.jsp`: đã kết nối kiểm tra tương thích JSON và quản lý quy tắc; đã test thêm quy tắc (`SOCKET_MATCH`, `RAM_DDR_MATCH`, `CASE_VGA_LENGTH`, `CASE_COOLER_HEIGHT`, `COOLER_SOCKET`) và gọi `/api/compatibility`.

### Tuần 4 – Module C: Lọc, sắp xếp, so sánh (47,3h)
- [x] `ProductService.filterAndSortParts(...)` + `ProductServlet` + `list.jsp`: câu SQL lọc động + sắp xếp + phân trang giữ tham số (UC 131–156).
- [x] `GameService` + `AdminGameServlet` + `games.jsp` + `CompareServlet` + `compare.jsp` + mục sidebar **So sánh linh kiện**: so sánh theo từng loại danh mục, hiệu năng/giá và FPS benchmark VGA (UC 158–160); đã test thêm game & benchmark trên `/admin/game`.

### Tuần 5 – Module D: Quản lý kho (49,4h)
- [x] `InventoryService` + `AdminInventoryServlet` + `inventory.jsp` + `AdminInventoryTransactionsServlet`: đã có `getAvailable`, `reserve`, `release`, `exportStock`, `importStock`, điều chỉnh kiểm kê/lỗi/thất thoát (`adjustStock`), cảnh báo sắp hết/hết hàng (`getLowOrOutOfStockItems`), tồn lâu ngày (`getAgingStockItems`), thống kê tồn kho theo danh mục (`getCategoryStockSummary` – UC 345), luồng Serial cơ bản, layout admin cho lịch sử biến động kho và đã gắn hiển thị cảnh báo sắp hết/hết hàng + tồn lâu ngày lên `inventory.jsp`.
- [x] Đã test điều chỉnh kho (`ADJUSTMENT`, `DAMAGED`), cảnh báo hết hàng/tồn lâu ngày, thống kê 12 danh mục và siết `PartSerialsDAO.releaseSerials` chỉ nhả serial đang `SOLD`.

### Tuần 6 – Module E: Nhà cung cấp & đơn nhập (35,1h)
- [x] `SupplierService`, `AdminSupplierServlet`, `AdminPurchaseServlet`, `AdminPurchaseDetailServlet`, `AdminPurchaseReturnsServlet`, `purchases.jsp` và `supplier_returns.jsp` đã kết nối quản lý NCC, PO, mốc thời gian chốt/nhận hàng, lịch sử giao dịch theo NCC và phiếu trả hàng NCC (kèm trừ tồn kho, đổi trạng thái serial & ghi `SUPPLIER_RETURN` khi phiếu chuyển `COMPLETED`).
- [x] Đã test luồng tạo phiếu trả hàng NCC và chuyển `COMPLETED` trừ kho + ghi giao dịch `SUPPLIER_RETURN` trên SQL Server `GearZone`.

### Tuần 7 – Hoàn thiện (buffer)
- [ ] Tích hợp với Minh/Dũng/Linh, test toàn bộ 114 UC, dọn code, chuẩn bị demo.

---

## 4. Bảng theo dõi tiến độ

| Module | Kế hoạch | Trạng thái | Ghi chú |
|---|---|---|---|
| Tuần 0 – Chuẩn bị | 0,5 tuần | ◐ Một phần | Build/DB đã chạy; Tomcat10 đã khởi động & trả HTTP 200 |
| A1 – Danh mục, thêm sản phẩm | Tuần 1 | 🔄 Gần xong | Đã cập nhật/test trạng thái, full spec khi sửa & audit log sản phẩm; đã sửa lỗi sửa linh kiện không lưu (Tomcat giới hạn 50 phần multipart) |
| A2 – Cập nhật & hiển thị sản phẩm | Tuần 2 | 🔄 Gần xong | Đã làm `UploadApiServlet`, lọc/sắp xếp/phân trang, tồn sẵn có & chọn SL ở chi tiết SP; sửa giá/khuyến mãi đã lưu được vào DB (còn UC 40) |
| B – Tương thích | Tuần 3 | 🔄 Gần xong | Đã làm & test quy tắc động + `/api/compatibility` |
| C – Lọc, sắp xếp, so sánh | Tuần 4 | 🔄 Gần xong | Đã làm & test `/admin/game`, so sánh theo loại & bộ lọc/phân trang |
| D – Kho | Tuần 5 | ✅ Hoàn thành code & test | Đã gắn cảnh báo/tồn lâu ngày lên `inventory.jsp` & test điều chỉnh/báo cáo kho |
| E – NCC & đơn nhập | Tuần 6 | ✅ Hoàn thành code & test | Đã bổ sung trừ kho/serial khi `COMPLETED` trả hàng NCC & test trên SQL Server |
| Tích hợp, test, hoàn thiện | Tuần 7 | ☐ | |
