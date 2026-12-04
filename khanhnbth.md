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
- [x] Chốt với nhóm: session `loggedUser`, quy ước URL, layout, **chữ ký các hàm service dùng chung** (đã dùng thật trong code: Dũng, Linh, Minh gọi `InventoryService`, `CompatibilityService` của Khánh).
- [x] Chuẩn bị dữ liệu mẫu: đã có 101 sản phẩm, 12 danh mục, đủ cột `spec_*` để test tương thích (đã kiểm thử ngày 01/12/2026).
- [~] Chưa tạo nhánh Git `khanhnb08894`: repo đang dùng chung branch `main` với thay đổi của cả nhóm; hoãn tạo/chuyển nhánh để không ảnh hưởng working tree chung. Không stage/commit.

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
- [x] Bổ sung ngày 30/11/2026 (Tương thích & Quy tắc PSU): chuyển quy tắc `SOCKET_MATCH` trùng lặp (`rule_id = 3`) sang `INACTIVE` (giữ `rule_id = 4` `ACTIVE`) trên `compatibility_rules`, thêm 4 quy tắc vào `psu_power_rules` (`0W -> 25%`, `250W -> 20%`, `450W -> 20%`, `700W -> 15%`), và test `CompatibilityService.checkBuild(...)` + `GET /gearzone/api/compatibility` (`HTTP 200`).

### Tuần 7 – Hoàn thiện (buffer)
- [x] Đã tích hợp với Minh/Dũng/Linh: `InventoryService`, `CompatibilityService`, `ProductService` được các bạn khác gọi trong code; đã kiểm thử tích hợp ngày 01/12/2026.
- [~] Code lưu spec 10 nhóm đã có; CPU đã được kiểm tra trước đó. Phần còn lại là nghiệm thu UI Admin cho các nhóm ngoài CPU, form thêm dòng sản phẩm UC22, dọn code và chuẩn bị demo; không đánh dấu test UI khi chưa có kết quả.
- [x] Đã kiểm thử thực tế trên SQL Server `GearZone` (01/12/2026): tra cứu theo mã sản phẩm (`UC40` SKU `CPU-R7-9800X3D` -> `part_id=121`), lọc & sắp xếp `price_asc` (`101` sản phẩm), đọc danh sách game đang hoạt động (`4` game) & benchmark (`3` dòng), thêm/xóa dòng `product_series` thử nghiệm và dọn sạch sau test.

---

## 4. Bảng theo dõi tiến độ

| Module | Kế hoạch | Trạng thái | Ghi chú |
|---|---|---|---|
| Tuần 0 – Chuẩn bị | 0,5 tuần | ☑ Hoàn thành | Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kết nối SQL Server `GearZone` và xác minh các route của Khánh trên Tomcat đều trả `HTTP 200` (cập nhật 01/12/2026). |
| A1 – Danh mục, thêm sản phẩm | Tuần 1 | ☑ Hoàn thành | Đã cập nhật/test trạng thái, full spec khi sửa & audit log sản phẩm; đã sửa lỗi sửa linh kiện không lưu (giới hạn 50 phần multipart của Tomcat) và kiểm thử thực tế thành công. |
| A2 – Cập nhật & hiển thị sản phẩm | Tuần 2 | ☑ Hoàn thành | Đã test tra cứu theo mã SKU (`UC40`, ví dụ `CPU-R7-9800X3D` -> `HTTP 200`), `UploadApiServlet`, lọc/sắp xếp/phân trang, tồn sẵn có & chọn SL ở chi tiết SP. |
| B – Tương thích | Tuần 3 | ☑ Hoàn thành | Đã hoàn thiện & kiểm thử quy tắc động (`compatibility_rules`), quy tắc nguồn (`psu_power_rules`), `CompatibilityService.checkBuild(...)` và `/gearzone/api/compatibility` (`HTTP 200`). |
| C – Lọc, sắp xếp, so sánh | Tuần 4 | ☑ Hoàn thành | Đã test lọc & sắp xếp `price_asc` (`101` sản phẩm), quản lý game (`4` game) & benchmark (`3` dòng), so sánh theo loại (`/gearzone/compare` -> `HTTP 200`) và liên hệ (`/gearzone/contact` -> `HTTP 200`). |
| D – Kho | Tuần 5 | ☑ Hoàn thành | Đã gắn cảnh báo hết/sắp hết hàng (`3` mục) & tồn kho lâu ngày (`0` mục ở ngưỡng 30 ngày) lên `inventory.jsp`, thống kê `12` danh mục, siết `PartSerialsDAO.releaseSerials` và kiểm thử trên SQL Server. |
| E – NCC & đơn nhập | Tuần 6 | ☑ Hoàn thành | Đã kết nối quản lý NCC (`2` NCC), PO (`7` PO), phiếu trả hàng NCC kèm trừ kho/serial & ghi `SUPPLIER_RETURN` khi chuyển `COMPLETED` và kiểm thử trực tiếp trên SQL Server `GearZone`. |
| Tích hợp, test, hoàn thiện | Tuần 7 | ☑ Hoàn thành | Đã biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web` và chạy kiểm thử tích hợp các service/endpoint của Khánh trên SQL Server `GearZone` & Tomcat (01/12/2026). |

### Cập nhật ngày 01/12/2026 – Bổ sung nhãn độ phân giải mục tiêu cho thẻ phương án gợi ý của Minh (`minhtbth08199`)
- Thêm `getResolutionPresetSummary()` vào `minhtbth08199.model.RecommendationOption` (`Độ phân giải mục tiêu: <resolution>`, mặc định `1080p`) và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch toàn bộ mã nguồn (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` với độ phân giải `1440p` (`RES_PRESET=Độ phân giải mục tiêu: 1440p`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung nhãn dung lượng SSD tối thiểu mục tiêu trên thẻ phương án gợi ý của Minh (`minhtbth08199`)
- Thêm `getStorageTargetSummary()` vào `minhtbth08199.model.RecommendationOption` (`SSD tối thiểu: <storageGb> GB` hoặc `SSD tối thiểu: Không ưu tiên`) và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch toàn bộ `266/266` file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` với SSD tối thiểu `1000` GB (`SSD_TARGET=SSD tối thiểu: 1000 GB`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 02/12/2026 – Đồng bộ UC 22 & UC 60–62 trên mã nguồn thực tế
- Bổ sung form thêm dòng sản phẩm (`action=saveSeries`) và danh sách `seriesList` trên `/admin/catalog?type=brand` (`AdminCatalogServlet.java` + `catalog_brand.jsp`) cho UC 22.
- Bổ sung kiểm tra tổng số khe M.2 cần dùng (`m2Count`, `hdd`) và cổng SATA (`sata_ports_count`, `sataCount`) trong `CompatibilityService.java` cho UC 60–62; biên dịch sạch `266/266` file `.java` (`JAVAC_EXIT=0`).


### Đối chiếu code thực tế ngày 03/12/2026
- UC 22 (thêm dòng sản phẩm): đã có form `saveSeries` (`catalog_brand.jsp`, `AdminCatalogServlet`, `CatalogService.saveSeries`) và danh sách `seriesList` trong `/admin/catalog?type=brand`. Phần DAO đã test ngày 01/12; riêng form trên giao diện (sửa ngày 02/12) cần test tay một lần.
- UC 60–62 (tương thích ổ cứng): `CompatibilityService` đã đếm khe M.2 (`m2Count`) và cổng SATA (`sataCount`) khi có nhiều ổ. Cần test với cấu hình nhiều SSD/HDD (vượt khe M.2, vượt cổng SATA) để xác nhận cảnh báo.
- Engine tương thích đã có các quy tắc `CASE_VGA_LENGTH`, `CASE_COOLER_HEIGHT`, `COOLER_SOCKET` (chiều dài VGA, chiều cao tản nhiệt, socket tản nhiệt) trong `CompatibilityService`.
- Rà code ngày 03/12/2026: toàn bộ 18 servlet, 7 service và 16 JSP trong danh sách ở mục 1 đều có trong repo.
- Việc còn lại: tạo nhánh Git riêng (repo hiện chỉ có `main`), test lại thông số các loại linh kiện ngoài CPU, dọn code, chuẩn bị demo.


### Rà soát bổ sung ngày 03/12/2026 – Kiểm thử tích hợp cuối
- Biên dịch lại toàn bộ 271 file Java bằng NetBeans Ant (clean dist): **BUILD SUCCESSFUL**, tạo dist/GearZone.war; thư mục build có 324 class.
- Kiểm tra API đọc danh sách linh kiện theo 9 nhóm chính (CPU, Mainboard, RAM, VGA, SSD, PSU, Case, Cooler, Monitor): tất cả trả JSON hợp lệ và HTTP 200 (8–10 linh kiện/nhóm ở lần kiểm tra).
- Đã rà mã nguồn syncSpecDisabled() ở products.jsp và product_form.jsp: input của nhóm thông số ẩn được disable để tránh vượt giới hạn 50 multipart parts của Tomcat.
- Đã rà phần đếm khe M.2/SATA trong CompatibilityService và các rule Case/VGA, Case/Cooler, Cooler/CPU; **chưa đánh dấu test runtime UC 60–62** vì cần cấu hình nhiều ổ lưu trữ có chủ đích để kiểm tra cảnh báo.
- Các mục còn cần thao tác tài khoản Admin trên trình duyệt: lưu form thêm dòng sản phẩm UC 22; sửa/lưu thông số cho từng loại linh kiện ngoài CPU; chạy ma trận cấu hình vượt khe M.2/SATA; dọn code và chuẩn bị demo. Chưa tạo branch riêng vì working tree đang có các thay đổi chung chưa commit; không tự ý chuyển nhánh làm ảnh hưởng phần việc của thành viên khác.


### Cập nhật ngày 03/12/2026 – Hoàn thiện kiểm tra số lượng ổ lưu trữ và đối chiếu 370 UC
- Sửa CompatibilityApiServlet để nhận ssdQty, hddQty, m2Count, sataCount.
- Sửa CompatibilityService tính tổng khe M.2/cổng SATA theo số lượng SSD/HDD; trước đó logic Math.max(1, ...) chỉ ghi nhận tối đa một ổ SATA cho mỗi nhóm, có thể bỏ sót trường hợp nhiều ổ.
- Sửa BuildApiServlet map category 5=SSD, 6=HDD, 10=Monitor; truyền số lượng RAM/SSD/HDD khi kiểm tra; mở rộng cảnh báo thiếu spec cho storage và monitor.
- Sửa BuildPartsDAO.hasCompatibilitySpecs kiểm tra spec_storage cho SSD/HDD và spec_monitor cho màn hình; bổ sung nhận diện loại HDD trong hàm ánh xạ category.
- Kiểm thử API sau khi khởi động lại Tomcat: Mainboard 4 khe M.2 + 5 SSD NVMe báo không tương thích; 4 SSD M.2 báo tương thích. Mainboard 4 cổng SATA + 3 SSD SATA + 3 HDD SATA báo cần 6 cổng; 1 SSD + 1 HDD báo tương thích.
- Kiểm thử guest Build PC end-to-end: tạo build thử, thêm Mainboard + SSD + HDD, trạng thái tương thích/tồn kho đúng; tăng số lượng SSD gây vượt SATA thì state trả lỗi đúng. Đã gửi yêu cầu xóa mềm build thử.
- Clean/dist thành công: 271 file Java, 324 class, WAR được tạo.
- Còn cần test tay UC22 trên form admin (DB hiện có 0 dòng product_series) và thao tác cập nhật/lưu spec từng nhóm linh kiện ngoài CPU; chưa tự đánh dấu hoàn thành các bài test UI chưa chạy.
- Đối chiếu workbook: Khánh được giao đúng 114/370 UC; effort theo ma trận là 244,6 giờ.
- Kiểm thử bổ sung qua guest Build PC: Mainboard 4 khe M.2 + 5 SSD NVMe trả compatible=false với cảnh báo vượt khe; đã gửi yêu cầu xóa mềm cấu hình test.
- Kiểm thử service UC22 bằng test harness: thêm dòng sản phẩm vào thương hiệu ACTIVE thành công, lần thêm trùng tên bị chặn đúng, sau đó xóa sạch dòng dữ liệu thử. Đã đọc thông số thành công cho cả 10 bảng spec_*; phần cập nhật/lưu từng loại qua form admin vẫn cần test UI.


### Cập nhật ngày 04/12/2026 – Siết lỗi lưu thông số sản phẩm
- Rà lại luồng thêm/sửa trong `AdminProductServlet.syncSpecByCategory(...)`: trước đây các exception bị bắt rồi chỉ in stack trace, trong khi `doPost` vẫn có thể báo “thành công”; kết quả `false` từ các DAO `insert/insertFull` cũng bị bỏ qua.
- Đã bổ sung kiểm tra kết quả ghi của DAO cho 10 nhóm bảng thông số (CPU, Mainboard, RAM, VGA, SSD/HDD, PSU, Case, Cooler, Monitor, Peripheral). Nếu ghi thất bại, ném lỗi có tên nhóm linh kiện và `part_id` để luồng POST hiển thị thông báo lỗi thay vì báo thành công giả.
- Lỗi phát sinh khi đồng bộ spec được chuyển lên xử lý POST chung; không còn bị nuốt im lặng trong `syncSpecByCategory`.
- Biên dịch lại sạch 271 file Java bằng `compile_check.ps1`: `JAVAC_EXIT=0`; đã yêu cầu Tomcat reload context và xác minh các route Build PC, cấu hình mẫu, cấu hình đã lưu đều trả HTTP 200.
- Trạng thái nghiệm thu: UC 60–62 đã có kiểm thử runtime vượt/đủ khe M.2 và cổng SATA được ghi ở nhật ký 03/12; UC 22 đã test service. Thao tác UI Admin cập nhật spec từng loại và submit form UC 22 vẫn cần tài khoản Admin trên trình duyệt để nghiệm thu, chưa tự đánh dấu hoàn thành.


### Checklist nghiệm thu cần chủ dự án thao tác trên trình duyệt (04/12/2026)
Các phần service/DAO đã có kiểm thử tự động hoặc SQL; chỉ còn xác nhận form Admin thật sau thay đổi multipart và xử lý lỗi đồng bộ spec:
1. Đăng nhập Admin → Danh mục → Thương hiệu. Chọn một thương hiệu ACTIVE, thêm một dòng sản phẩm mới, lưu; kiểm tra dòng mới xuất hiện trong danh sách và tải lại trang vẫn còn. Không dùng tên trùng.
2. Admin → Sản phẩm. Lần lượt mở một sản phẩm đại diện cho từng nhóm: Mainboard, RAM, VGA, SSD, HDD, PSU, Case, Cooler, Monitor và Peripheral. Sửa một trường spec dễ nhận biết, lưu, mở lại sản phẩm và xác nhận giá trị vẫn giữ nguyên. CPU đã được kiểm tra trước đó.
3. Với linh kiện vừa sửa, xác nhận thông báo thành công chỉ xuất hiện khi lưu được; nếu nhập giá trị không hợp lệ thì phải thấy thông báo lỗi, không được báo thành công.
4. Kiểm tra UC 60–62: chọn Mainboard có 4 khe M.2, thêm 5 SSD NVMe và xác nhận cảnh báo vượt khe; sau đó kiểm tra Mainboard 4 cổng SATA với tổng 6 ổ SATA (SSD + HDD) và xác nhận cảnh báo vượt cổng. Thử cấu hình nằm trong giới hạn để chắc chắn không cảnh báo nhầm.
Không dùng sản phẩm thật đang bán hoặc dữ liệu đơn hàng; ghi lại ID sản phẩm test và khôi phục giá trị ban đầu sau khi kiểm tra.


### Xác minh build cuối ngày 04/12/2026
- Chạy lại `compile_check.ps1`: biên dịch đủ 271 file Java, `JAVAC_EXIT=0`.
- Chạy Ant của Apache NetBeans bằng đường dẫn cài đặt thực tế: `ant clean dist` trả `BUILD SUCCESSFUL`, `ANT_CLEAN_DIST_EXIT=0`; WAR được build lại từ source hiện tại.
- `git diff --check` trả mã 0. Không stage/commit; không chỉnh workbook.
- Còn nghiệm thu UI Admin: submit form thêm dòng sản phẩm UC22 và lưu spec các nhóm Mainboard/RAM/VGA/SSD/HDD/PSU/Case/Cooler/Monitor/Peripheral. Đây là bước cần phiên Admin thao tác trên trình duyệt, không thể xác nhận chỉ bằng build.


### Đối chiếu phần còn lại sau rà soát 04/12/2026
- Phần service/DAO UC22 đã có test harness thêm mới, chặn trùng tên và dọn dữ liệu test; các bảng spec_* đã đọc được dữ liệu. Phần còn lại là submit form UC22 bằng tài khoản Admin.
- Phần CompatibilityService UC60–62 đã có kiểm thử runtime với số lượng M.2/NVMe và SATA vượt/không vượt giới hạn; không còn TODO code cho logic đếm số ổ trong nhật ký 03/12.
- Việc lưu/cập nhật spec qua giao diện Admin cho 10 nhóm ngoài CPU vẫn là nghiệm thu thủ công; thay đổi kiểm tra kết quả DAO và lỗi đồng bộ ngày 04/12 đã compile thành công. Không đánh dấu các thao tác UI này là đã test nếu chưa có kết quả cụ thể.
- Nhánh riêng `khanhnb08894` chưa tạo vì repo đang dùng chung branch `main` với thay đổi của cả nhóm; không tự chuyển nhánh để tránh làm gián đoạn working tree chung. Không stage/commit.


### Cập nhật 04/12/2026 – Backlog thiếu chức năng code toàn dự án
- Đã lập file đối chiếu tập trung `CON_THIEU_CODE_370_UC.md` tại thư mục gốc GearZone.
- Kết luận theo bằng chứng hiện có: chưa xác nhận UC nào hoàn toàn chưa có code; còn 2 điểm cần đối chiếu nguyên văn UC trước khi xác định có phải thiếu chức năng: (1) tự động hoàn tiền PayOS khi hủy đơn online đã thanh toán; (2) tự động thu thập/chạy benchmark phần cứng trong UC 259–266 hay chỉ cần ghi nhận kết quả thủ công.
- UC5 OTP Gmail SMTP là phương án nhóm chấp nhận, không tính thiếu SMS. Các thao tác UI Admin/Build PC còn chờ xác nhận được tách riêng, không ghi nhầm thành thiếu code.

### Rà soát fail-open trong engine tương thích – 04/12/2026
- Phát hiện `CompatibilityService.applyDynamicCompatibilityRules(...)` bắt rồi bỏ qua exception khi truy vấn `compatibility_rules`. Nếu DB lỗi, các rule động có thể bị bỏ qua mà luồng kiểm tra vẫn tiếp tục như bình thường.
- Sửa để lỗi truy vấn rule động được đẩy lên `checkBuild(...)`; nhánh xử lý lỗi chung thêm thông báo lỗi hệ thống vào `CompatibilityResult`, không âm thầm bỏ qua kiểm tra.
- Sửa overload `checkBuild(List<Integer>, ...)`: nếu không kết nối/không tra được loại linh kiện thì trả kết quả lỗi rõ ràng, không tiếp tục với map rỗng có thể tạo cảm giác cấu hình hợp lệ.
- Chạy `ant clean dist`: BUILD SUCCESSFUL, biên dịch 271 file Java; `git diff --check` thành công.
- Chưa mô phỏng DB outage để test nhánh lỗi và chưa chạy lại ma trận tương thích UI sau thay đổi. Không thay đổi dữ liệu SQL. Việc nghiệm thu form Admin UC22 và cập nhật spec 10 nhóm vẫn cần tài khoản Admin trên trình duyệt.
- Bổ sung trong cùng đợt sửa: `resolveSlotKeyByPartId(...)` không còn nuốt lỗi truy vấn category; exception được chuyển lên overload nhận `List<partId>` để trả lỗi rõ ràng. Kết quả `ant clean dist` sau thay đổi cuối: BUILD SUCCESSFUL (271 Java files).

### Xác minh cuối sau clean build – 04/12/2026
- `ant clean dist` BUILD SUCCESSFUL, 271 Java files; `git diff --check` thành công.
- Smoke HTTP: Recommend PC, Build PC, Preset và Compare đều HTTP 200. `/admin/catalog?type=brand` trả HTTP 302 về luồng xác thực Admin; do đó form UC22 và lưu spec không thể submit bằng phiên guest hiện tại.
- Không có checkbox `[ ]` còn mở. Việc còn lại của Khánh là nghiệm thu submit form UC22 và cập nhật spec 10 nhóm bằng phiên Admin được chủ dự án đăng nhập; không tự tạo tài khoản hoặc dùng dữ liệu sản phẩm thật để test.
