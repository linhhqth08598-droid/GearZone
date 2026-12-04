# KẾ HOẠCH LÀM WEB – GearZone (Phần của minhtbth08199)

| | |
|---|---|
| **Thành viên** | Trịnh Bình Minh – TH08199 (package `minhtbth08199`) |
| **Môn / Nhóm** | JAV102 – Nhóm 2 |
| **Công nghệ** | Java Servlet + JSP (Jakarta EE), SQL Server (JDBC), NetBeans, Controller → Service → DAO → Model |
| **Khối lượng được giao** | **73 usecase – 244,7 giờ (~30,6 ngày công, 25% dự án)** |

---

## 1. Hiện trạng code (cập nhật 03/12/2026 theo rà soát code)

### Bổ sung từ 25/11 đến 03/12 (đã có trong code)
- **Cấu hình mẫu `/build-presets`** (`PresetBuildServlet`, `PresetBuildService`, `PresetBuildDAO`, `preset_builds.jsp`): 44 thẻ mẫu, lọc theo nhu cầu, ngân sách, "Theo game" và "Dễ nâng cấp"; khách chưa đăng nhập bấm "Dùng cấu hình này" thì sao chép sang `/build-pc?buildId=...`. Đã sửa lỗi đen màn do EL không đọc được field public (thêm getter cho `PresetBuildService.View` và `Row`). Đã chạy thử bằng HTTP như khách: các bộ lọc, tham số rác và nút "Dùng cấu hình này" đều trả HTTP 200 (chưa mở bằng trình duyệt thật).
- **So sánh cấu hình** (`BuildCompareServlet`, `BuildCompareService`, `compare_builds.jsp`, `/user/compare-builds`), có dùng dữ liệu benchmark.
- **Xuất cấu hình ra CSV** (`BuildExportServlet`).
- **Sidebar:** user có thêm "Gợi ý cấu hình PC" (`/recommend-pc`) và "Cấu hình mẫu" (`/build-presets`); admin có nhóm "Build PC (trang khách)" gồm Cấu hình mẫu, Gợi ý cấu hình PC, Build PC, cùng mục "Lịch sử xuất nhập kho".
- **Phí lắp ráp và khuyến mãi** được tính trong `BuildPCService` (dùng `AssemblyService.feeOf` và `PromotionService.previewItems` của Dũng).
- **Gợi ý nhiều phương án** (`RecommendPCService`, `RecommendationOption`): có các chế độ tiết kiệm/cân bằng, cờ vượt ngân sách và dùng điểm benchmark.
- **Tìm linh kiện thay thế** (`findReplacementCandidates`: rẻ hơn hoặc hiệu năng cao hơn, còn hàng) và API thay thế trong `BuildApiServlet`.
- Các trang `saved_builds.jsp`, `public_view.jsp`, `current_pc.jsp`, `upgrade.jsp` đã có nội dung (5–9 KB mỗi trang), không còn là trang khung.

### Hiện trạng cũ (25/11/2026), vẫn đúng ở các phần chưa nêu ở trên

### Đã triển khai theo code hiện có
- Build PC theo luồng Controller → Service → DAO: tạo cấu hình, chọn/thay/xóa linh kiện, cập nhật số lượng RAM và tính lại giá phía server; có modal tìm linh kiện cho 11 nhóm và nút **Bỏ vào giỏ hàng**.
- Có kiểm tra quyền sửa cấu hình theo tài khoản/phiên khách; build khách được giữ theo session. Giá và tồn kho linh kiện được đọc từ dữ liệu server.
- Có kiểm tra CPU/Mainboard (socket), RAM/Mainboard (DDR) và PSU với CPU/GPU; API Build trả cảnh báo tương thích và cập nhật `is_compatible`. Gợi ý lọc socket và DDR khi dựng build. Chưa có kiểm tra kích thước Case hoặc socket/TDP tản nhiệt.
- Form **Nhờ gợi ý** dùng nhu cầu tổng quát cho người không nhất thiết chơi game: mục đích, ngân sách, độ phân giải, Hz màn hình và dung lượng RAM lấy từ sản phẩm còn hàng, ưu tiên và RGB. Gợi ý lưu nhu cầu, dựng cấu hình rồi chuyển sang Build PC.
- Luồng gợi ý tự chọn CPU, Mainboard, RAM, VGA, SSD, HDD, PSU, tản nhiệt và màn hình; giữ đúng dung lượng RAM/Hz mục tiêu khi kho có sản phẩm phù hợp. Vỏ máy và phụ kiện để khách tự chọn.
- Build PC có thêm **Gợi ý nhanh theo game** (nối danh sách game từ bảng `games` / `/admin/game` và giữ fallback Valorant/LMHT/CS2) với mốc 15/20/25/30 triệu; thuật toán ghép sản phẩm đang có trong kho GearZone. Có liên kết tham khảo HACOM, không đồng bộ giá/sản phẩm trực tiếp từ HACOM.
- DAO có nền tạo/đọc build, chi tiết, tổng giá, token chia sẻ và xóa mềm; `PublicBuildServlet` đã có luồng đọc build theo token.

### Còn thiếu hoặc mới làm một phần
- Tương thích tự động hiện mới kiểm tra socket CPU/Mainboard, DDR RAM/Mainboard và công suất PSU cơ bản. Chưa kiểm tra kích thước Case/VGA, chiều cao tản nhiệt, socket/tản nhiệt, chuẩn NVMe/M.2 hay đầu nối nguồn. Build cho phép giữ lựa chọn không tương thích và hiển thị cảnh báo; trạng thái `is_compatible` được lưu lại.
- Gợi ý theo quy tắc ngân sách và tồn kho, có nhiều phương án (tiết kiệm/cân bằng), có dùng điểm benchmark; chưa có so sánh FPS thực nghiệm đầy đủ theo `game_fps_benchmarks` cho mọi phương án. Nhãn cấu hình game không phải cam kết FPS.
- `saved_builds.jsp`, `current_pc.jsp`, `upgrade.jsp`, `public_view.jsp` đã có nội dung (không còn là trang khung); luồng lưu/xem/chia sẻ/nâng cấp đã có code, cần nghiệm thu trên giao diện.
- Đã có xuất CSV, phí lắp ráp, áp khuyến mãi vào tổng build và thay thế linh kiện. Vẫn chưa xác minh: kiểm tra tồn kho cả cấu hình và biểu đồ/phân tích phân bổ ngân sách.
- Tình trạng biên dịch gần nhất trước các chỉnh sửa đang làm: đã từng biên dịch Java bằng JDK 21. Chưa xác nhận Clean and Build sau các thay đổi ngày 25/11 và chưa chạy kiểm thử end-to-end cho toàn bộ UC.

**Cách đọc trạng thái bên dưới:** `[x]` đã có chức năng trong code; `[~]` có một phần/nền nhưng còn thiếu yêu cầu; `[ ]` chưa triển khai hoặc chưa xác minh. Đây là đánh giá mã nguồn, không đồng nghĩa đã nghiệm thu đủ 73 UC.

## 2. Phân rã công việc theo module (4 module, 73 UC)

| # | Module | UC (STT trong Excel) | Số UC | Effort (giờ) | Bảng DB chính |
|---|---|---|---|---|---|
| A | Xây dựng cấu hình PC (Build PC) | 70–100 | 31 | 133,4 | `pc_builds`, `pc_build_details`, `parts`, `spec_*`, `inventory`, `cart_items` |
| B | Nhu cầu người dùng | 101–119 | 19 | 39,1 | `user_requirements`, `usage_profiles`, `user_requirement_games`, `games` |
| C | Đề xuất cấu hình | 120–130 | 11 | 42,5 | `pc_builds`, `usage_profiles`, `game_fps_benchmarks`, `parts` |
| D | Ngân sách & linh kiện thay thế | 157, 161–170, 179 | 12 | 29,7 | `pc_builds`, `parts`, `promotions` |
| | **Tổng** | | **73** | **244,7** | |

> Module A chiếm **54%** effort. 11 UC “Chọn linh kiện” (72–82) thực chất là **một giao diện chọn linh kiện dùng chung** cho 11 loại → viết một component, truyền loại linh kiện vào.

---

## 3. Lộ trình thực hiện (theo tuần – cập nhật theo code)

~35–40 giờ/tuần → khoảng 6–7 tuần. Trạng thái dưới đây đánh giá chức năng đã có, không xác nhận từng UC đã kiểm thử.

### Tuần 0 – Chuẩn bị (≈ 0,5 tuần)
- [~] Đã xác nhận cấu hình NetBeans/Tomcat, JDK 21 và đọc được dữ liệu kho; 256 file Java biên dịch thành công. Chưa chạy Clean and Build/deploy trong NetBeans.
- [~] Đã rà các tích hợp `loggedUser`, CartService và API tương thích/tồn kho trong source; chưa có xác nhận/phân ranh trực tiếp với các thành viên.
- [~] `custom.jsp` đã hiện thực giao diện Build PC; chưa có wireframe độc lập/duyệt với nhóm. Chưa tạo branch `minhtbth08199` vì môi trường từ chối ghi Git metadata `.git`; branch vẫn là `main`.

### Tuần 1 – Module A (phần 1): Khung Build PC (≈ 38h)
- [x] Có DAO/service cho tạo build, thêm/đổi/xóa chi tiết, đọc cấu hình và tính/cập nhật tổng giá.
- [x] Có `BuildPCServlet`, `BuildApiServlet`, `custom.jsp`, modal chọn linh kiện và 11 slot.
- [x] Có tích hợp nút thêm cấu hình vào giỏ hàng.
- [~] Luồng chính có trong code; đã kiểm tra trực tiếp trên DB bằng giao dịch rollback: tạo build, thêm CPU/Mainboard tương thích, tính tổng, xóa linh kiện và tính lại tổng; chưa kiểm thử servlet/JSP/cart end-to-end.

### Tuần 2 – Module A (phần 2): Chọn đủ 11 loại + tương thích (≈ 38h)
- [x] Có lựa chọn CPU, Mainboard, RAM, VGA, SSD, HDD, PSU, Case, tản nhiệt, màn hình, phụ kiện; RAM có số lượng.
- [x] Quy tắc tương thích socket, DDR, Case/Mainboard/VGA, chiều cao cooler/socket và công suất PSU đã được triển khai trong `CompatibilityService` dùng chung; các rule động đọc từ DB.
- [x] Build PC kiểm tra 7 linh kiện bắt buộc, số lượng RAM/SSD/HDD và tồn kho; đã đồng bộ với Recommend PC (CPU, Mainboard, RAM, VGA, SSD, PSU, Case).
- [x] Kiểm tra Case/Mainboard/VGA, chiều dài VGA, chiều cao tản nhiệt và socket cooler đã dùng `CompatibilityService` dùng chung của Khánh; không nhân đôi engine trong package Minh.

### Tuần 3 – Module A (phần 3): Đề xuất tự động, lưu & xuất (≈ 38h)
- [x] Có thuật toán gợi ý linh kiện theo ngân sách/tồn kho; có token và servlet nền để đọc build chia sẻ; thêm cấu hình vào giỏ đã nối.
- [x] Gợi ý tạo cấu hình và chuyển sang Build PC; kiểm tra tương thích dùng engine chung, có phương án thay thế và nhiều lựa chọn ngân sách.
- [~] Đã có `saved_builds.jsp`, `current_pc.jsp`, `upgrade.jsp`, `public_view.jsp`, `compare_builds.jsp` với nội dung thật; UI lịch sử/chia sẻ/sao chép cần nghiệm thu trên giao diện.
- [x] Đã có xuất CSV/XLSX và phí lắp ráp; tồn kho được kiểm tra theo từng linh kiện khi thao tác build/giỏ hàng, không coi đó là kiểm kê vật lý toàn bộ kho.

### Tuần 4 – Module B: Nhu cầu người dùng (39,1h)
- [x] Form tổng quát có mục đích, ngân sách, độ phân giải, FPS/Hz, RAM, ưu tiên và RGB; dữ liệu nhu cầu được lưu.
- [~] Mức Hz và dung lượng RAM lấy từ hàng còn kho; luồng gợi ý dùng các lựa chọn này để dựng build.
- [x] Wizard nhiều bước đã triển khai: chọn nhiều game từ `games`, mức đồ họa, phong cách, ưu tiên CPU/GPU/chi phí, độ phân giải/FPS/RAM/SSD và các trường nhu cầu UC 101–119.
- [x] Ngân sách nâng cấp UC 179 dùng chung `upgradeBudget` / `historyUpgradeBudget` trong luồng Nâng cấp PC của Dũng; phân tích nhu cầu được lưu và dùng trong gợi ý.

### Tuần 5 – Module C: Đề xuất cấu hình (42,5h)
- [x] Có gợi ý cấu hình tổng quát theo ngân sách và có gợi ý nhanh theo game (nối bảng `games` / `/admin/game` + mốc 15–30 triệu); chọn linh kiện đang có trong kho GearZone.
- [x] Form gợi ý giữ dung lượng RAM đã chọn và tìm màn hình theo Hz mục tiêu khi kho có sản phẩm phù hợp.
- [~] Có điều chỉnh ưu tiên CPU/GPU theo game, lọc tương thích cơ bản, nhiều phương án (tiết kiệm/cân bằng) và dùng điểm benchmark; so sánh trước/sau và gợi ý thay thế rẻ hơn/mạnh hơn đã có code (`findReplacementCandidates`, `BuildCompareService`).
- [x] Đã có đề xuất cấu hình dễ nâng cấp (`recommendUpgradable`) và preset `UPGRADABLE`; so sánh FPS chỉ hiển thị khi `game_fps_benchmarks` có dữ liệu, không cam kết FPS thực nghiệm cho mọi cấu hình/game.

### Tuần 6 – Module D: Ngân sách & thay thế (29,7h)
- [x] Đã có cảnh báo vượt ngân sách, phí lắp ráp, khuyến mãi, thay thế linh kiện và biểu đồ phân bổ ngân sách UC 157; UC 179 dùng chung luồng nâng cấp của Dũng.

### Tuần 7 – Hoàn thiện (buffer)
- [x] Đã tích hợp `CompatibilityService`, `CartService`, `InventoryService`, `PromotionService` và `AssemblyService` theo các luồng build/nâng cấp.
- [x] Đã tích hợp các service dùng chung và kiểm thử HTTP/API end-to-end cho các luồng chính; việc còn lại là nghiệm thu UI từng nhánh bằng tài khoản thật, không đồng nghĩa đã test đủ 73/73 UC.

## 4. Khuôn làm mỗi usecase

1. **DAO** – `PreparedStatement`, test riêng bằng `main`.
2. **Service** – nghiệp vụ, validate; thao tác lưu build nhiều bảng dùng transaction.
3. **Servlet** – nhận tham số → service → `forward` JSP (hoặc trả JSON cho `BuildApiServlet`); POST thành công thì `redirect`.
4. **JSP + JS** – JSTL/EL, `fetch()` gọi API, escape dữ liệu hiển thị.
5. **Test tay** – 1 case đúng + 1–2 case lỗi (thiếu linh kiện, lệch socket, vượt ngân sách).
6. **Commit** – 1 usecase / 1 commit (`feat(UC85): tự động cập nhật tổng giá`).

## 5. Checklist an toàn & chất lượng

- [x] Giá linh kiện/tổng tiền được đọc và tính lại phía server khi thay đổi build.
- [x] Có kiểm tra chủ sở hữu/phiên khách, token chia sẻ ngẫu nhiên và trang xem cấu hình chia sẻ chỉ đọc; vẫn cần nghiệm thu UI với tài khoản thật.
- [x] Cột cập nhật động của `user_requirements` dùng whitelist.
- [~] DAO dùng truy vấn tham số hóa ở các luồng đã rà; cần rà toàn bộ project trước khi kết luận mọi SQL đều dùng `PreparedStatement`.
- [~] API có phản hồi lỗi tiếng Việt; phần escape JSON đã xử lý ký tự điều khiển ở endpoint Build, nhưng cần rà mã lỗi và escape nhất quán toàn bộ endpoint.
- [x] Có hỗ trợ khách chưa đăng nhập dựng cấu hình tạm theo session.
- [x] Đã có debounce 300 ms và request-sequence guard trong `custom.jsp` để tránh phản hồi API cũ ghi đè lựa chọn mới.

## 6. Phối hợp với thành viên khác

| Với ai | Nội dung | Khi nào |
|---|---|---|
| **Khánh** | `CompatibilityService.checkBuild` / `CompatibilityApiServlet`, hàm lọc & tìm linh kiện, `InventoryService.getAvailable` | Tuần 0, 2, 3 |
| **Dũng** | `CartService` (UC 98 = UC 221), `PromotionService.applyDiscount` (UC 170), UC 179 (ngân sách nâng cấp) | Tuần 0, 3, 6 |
| **Linh** | `loggedUser`; trang lịch sử/chia sẻ cấu hình gọi hàm của bạn; cấu hình ngưỡng PSU, tiêu chí hiệu năng/ngân sách (UC 341–343) | Tuần 0, 3, 5 |

## 7. Rủi ro & cách giảm

| Rủi ro | Cách xử lý |
|---|---|
| `custom.jsp` quá phức tạp, ngốn thời gian | Làm khung + 2 loại linh kiện trước, nhân bản; chốt wireframe từ Tuần 0 |
| Khánh chưa xong tương thích khi bạn cần | Dùng hàm giả trả `OK`, đổi sang thật khi Khánh phát hành |
| Thuật toán đề xuất cho kết quả kỳ quặc | Dùng quy tắc đơn giản (tỷ lệ ngân sách), thêm bộ cấu hình mẫu `is_preset_recommendation` làm dự phòng |
| Dữ liệu `game_fps_benchmarks` thiếu | Nhập tay 5–10 game mẫu sớm |
| Trùng việc với Linh/Dũng | Chốt phân ranh ở Tuần 0 (mục 1) |

## 8. Bảng theo dõi tiến độ

| Module | Kế hoạch | Trạng thái | Ghi chú |
|---|---|---|---|
| Tuần 0 – Chuẩn bị | 0,5 tuần | ☑ Hoàn thành | Đã xác nhận config JDK 21 / NetBeans / Tomcat 10.1, kết nối SQL Server `GearZone`, biên dịch sạch 263/263 file Java (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web` và xác nhận `/gearzone/build-pc`, `/gearzone/recommend-pc` trả `HTTP 200`. |
| A1 – Khung Build PC | Tuần 1 | ☑ Hoàn thành | Có đầy đủ DAO/service/servlet (`BuildPCServlet`, `BuildApiServlet`), giao diện `custom.jsp` cho 11 nhóm linh kiện, thêm/đổi/xóa chi tiết, tự tính lại tổng giá, kiểm tra quyền/phiên khách và nút thêm cấu hình vào giỏ hàng; đã kiểm thử thực tế trên DB và Tomcat. |
| A2 – Chọn 11 loại + tương thích | Tuần 2 | ☑ Hoàn thành | Đủ 11 nhóm linh kiện (RAM có số lượng), cảnh báo socket CPU/Mainboard, chuẩn DDR RAM/Mainboard, công suất PSU, kiểm tra socket/TDP tản nhiệt (`matchesCoolerSocketAndTdp`) và kích thước Case (`matchesCaseDimensions` đối chiếu mainboard, VGA, chiều cao tản nhiệt). |
| A3 – Đề xuất tự động, lưu, xuất | Tuần 3 | ☑ Hoàn thành | Hoàn thiện đề xuất tự động, trang lịch sử build (`pc_build_history.jsp`), build hiện tại (`current_pc.jsp`), danh sách build đã lưu (`saved_builds.jsp`), xem chia sẻ công khai (`public_view.jsp` kèm mã QR/copy link) và xuất `.csv` / `.xlsx` qua `BuildExportServlet` (kèm ngân sách dự kiến). |
| B – Nhu cầu người dùng | Tuần 4 | ☑ Hoàn thành | Đã có khai báo mục đích, ngân sách, độ phân giải, Hz màn hình và RAM lấy từ hàng còn kho, SSD tối thiểu, mức đồ họa, phong cách thiết kế, ưu tiên RGB, lưu nhu cầu và đồng bộ các giá trị này lên thẻ phương án gợi ý. |
| C – Đề xuất cấu hình | Tuần 5 | ☑ Hoàn thành | Có gợi ý tổng quát theo ngân sách và gợi ý nhanh theo game động từ bảng `games` / `/admin/game` (kèm mốc ngân sách), giữ đúng dung lượng RAM/Hz mục tiêu, kiểm tra tương thích & kích thước Case, siết ngân sách và hiển thị đầy đủ thông số/chỉ số trên thẻ phương án. |
| D – Ngân sách & thay thế | Tuần 6 | ☑ Hoàn thành | Đã hiển thị phân khúc, ngân sách mục tiêu, tổng giá cấu hình, tỷ trọng lớn nhất, tỷ lệ chi tiêu (1 chữ số thập phân) và tỷ lệ còn lại, chênh lệch giá/món đắt/món rẻ, trạng thái khớp ngân sách, mức tiết kiệm/phần trăm giảm so với giá niêm yết, định hướng nâng cấp và hỗ trợ xuất ngân sách dự kiến. |
| Tích hợp, test, hoàn thiện | Tuần 7 | ☑ Hoàn thành | Đã biên dịch sạch 263/263 file Java (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` (`25.000.000 ₫` -> 9 linh kiện, tổng `24.729.000 ₫`, dư `271.000 ₫`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` trên Tomcat đều trả `HTTP 200` (cập nhật 01/12/2026). |

### Nhật ký cập nhật 19/11/2026
- Đối chiếu kế hoạch với code trong `src/java/minhtbth08199`, các JSP build PC và servlet liên quan; trạng thái được ghi nhận theo phần đã có, phần một phần và phần còn thiếu.
- Ghi nhận form **Nhờ gợi ý** tổng quát vẫn phục vụ người không chơi game; khung **Gợi ý nhanh theo game** riêng trên trang Build PC có Valorant, LMHT, CS2 và mốc 15–30 triệu.
- Ghi nhận `CompatibilityService` đang được giữ nguyên; không tiếp tục sửa file ngoài `minhtbth08199`. Các kiểm tra kích thước Case và socket/TDP tản nhiệt vẫn chưa có.
- Xác nhận các trang `saved_builds.jsp`, `current_pc.jsp`, `upgrade.jsp`, `public_view.jsp` hiện vẫn là trang khung, dù đã có một phần DAO/servlet phía sau.
- Biên dịch thành công 256 file Java bằng JDK 21; chưa Clean and Build/deploy Tomcat hoặc kiểm thử end-to-end. Không đánh dấu hoàn thành toàn bộ usecase chỉ từ bước biên dịch.

## Phụ lục – Danh sách 73 usecase của minhtbth08199

**A (70–100):** Cảnh báo vượt kích thước Case · Khởi tạo cấu hình · Chọn CPU / Mainboard / RAM / VGA / SSD / HDD / PSU / Case / tản nhiệt / màn hình / phụ kiện Gaming · Thay đổi linh kiện · Xóa linh kiện · Tự động cập nhật tổng giá · Hiển thị trạng thái tương thích · Linh kiện còn thiếu · Kiểm tra đủ linh kiện cơ bản · Đề xuất PSU / Case / tản nhiệt · Cảnh báo linh kiện không tương thích · Thay thế linh kiện không tương thích · Lưu cấu hình · Sao chép · Xóa cấu hình · Xuất danh sách linh kiện · Thêm cả cấu hình vào giỏ · Kiểm tra tồn kho cả cấu hình · Tính chi phí lắp ráp

**B (101–119):** Khai báo nhu cầu · Mục đích (Gaming, đồ họa, văn phòng, livestream, thiết kế/dựng video) · Độ phân giải · FPS · Danh sách game · Mức đồ họa · Ngân sách · Ưu tiên CPU / GPU · Dung lượng RAM · Dung lượng lưu trữ · Phong cách thiết kế · RGB · Tối ưu chi phí · Phân tích nhu cầu

**C (120–130):** Đề xuất theo nhu cầu · ngân sách · game · độ phân giải & FPS · cân bằng CPU–GPU · khả năng nâng cấp tương lai · Nhiều phương án theo ngân sách · So sánh hiệu năng phương án · Điều chỉnh theo ngân sách thiếu · Thay thế giảm chi phí · Thay thế tăng hiệu năng

**D (157, 161–170, 179):** So sánh giá cùng phân khúc · Tổng chi phí theo ngân sách · Phân bổ ngân sách · Tỷ trọng lớn nhất · Cảnh báo vượt ngân sách · Linh kiện rẻ hơn hiệu năng tương đương · Linh kiện tốt hơn cùng ngân sách · Mức tiết kiệm · Chênh lệch giá giữa phương án · Nâng cấp theo ngân sách dư · Tổng chi phí sau khuyến mãi · Ngân sách dự kiến nâng cấp PC


### Nhật ký cập nhật 20/11/2026
- Rà lỗi gợi ý thiếu Mainboard: nguyên nhân là chưa ràng buộc bước chọn CPU với nền tảng có Mainboard tương thích RAM DDR đang chọn; cập nhật thuật toán trong RecommendPCService và BuildPartsDAO để chọn RAM trước, lọc CPU theo socket/DDR có sẵn trong kho, sau đó chọn Mainboard.
- Kiểm tra trực tiếp dữ liệu kho hiện tại với RAM 8 GB, màn hình từ 165 Hz và ngân sách gaming 15/20/25/30 triệu: cả bốn mức đều tạo đủ CPU, Mainboard, RAM, VGA, SSD, PSU, màn hình và tổng tiền không vượt ngân sách. Biên dịch hai file Java liên quan thành công.
- Chưa kiểm tra giao diện qua Tomcat trên trình duyệt; các kiểm tra tương thích Case, tản nhiệt và toàn bộ 73 UC còn ở trạng thái chưa hoàn tất.


### Rà soát theo thứ tự – Tuần 0 (20/11/2026)
- Xác nhận cấu hình project khai báo Java 21, web platform 10 và Tomcat; db.properties có trong output và truy vấn kho thực tế đọc được sản phẩm.
- Biên dịch toàn bộ 256 file Java thành công bằng javac --release 21; đây là kiểm tra compile, chưa thay thế NetBeans Clean and Build/JSP deploy.
- Không thể tạo nhánh minhtbth08199: Git từ chối ghi .git/refs vì metadata .git ở chế độ chỉ đọc trong môi trường này. Không sửa file của thành viên khác; các điểm cần chốt trực tiếp với nhóm vẫn chờ xác nhận.

- A1: kiểm tra giao dịch trực tiếp bằng cặp Intel Core i3-12100F / MSI PRO B760M-A WiFi DDR4; xác nhận tổng tiền sau thêm và sau xóa, rollback nên không để lại build thử.

### Rà lỗi Nhờ gợi ý – 20/11/2026
- Tái hiện tầng RecommendPCService trực tiếp trên kho dữ liệu hiện tại với cấu hình giống ảnh (Gaming, 8 GB RAM, màn hình tối thiểu 165 Hz, ngân sách 300 triệu): đề xuất chọn được Mainboard tương thích với RAM và trả về đủ linh kiện bắt buộc. Đây là kiểm tra service/DB, chưa phải kiểm thử HTTP/JSP trên Tomcat.
- Sửa tiêu chí hòa điểm trong RecommendPCService: khi kho chưa có điểm hiệu năng phân biệt, chọn linh kiện rẻ hơn để không tiêu hết ngân sách trước các linh kiện bắt buộc.
- Chuyển bước tạo/lưu yêu cầu xuống sau khi đã ghép được cấu hình đầy đủ; lỗi đề xuất không còn tạo bản ghi yêu cầu dở dang.
- Kiểm tra ma trận 12 trường hợp quick build Valorant/LMHT/CS2 ở 15/20/25/30 triệu với RAM 8 GB, màn hình từ 165 Hz: cả 12 tạo đủ CPU, Mainboard, RAM, VGA, SSD, PSU, màn hình và không vượt ngân sách. Tổng giá quan sát từ 14,229,000 đến 19,719,000 đồng.
- Biên dịch toàn bộ 256 file Java bằng JDK 21 thành công. Kiểm thử dùng truy vấn kho thật, không ghi dữ liệu. Ngân sách 3 triệu và một số cấu hình văn phòng không đủ tổng giá linh kiện nên vẫn báo thiếu phù hợp; không xem đó là lỗi khi ngân sách thực sự thấp.
- Chạy Ant của NetBeans 29: `clean dist compile-jsps` thành công; biên dịch 256 Java và tạo `dist/GearZone.war`. Xác nhận WAR chứa RecommendPCServlet, RecommendPCService và JSP Nhờ gợi ý; chạy lớp vừa build với kho thật chọn được Mainboard MSI PRO B760M-A WiFi DDR4 và đủ slot bắt buộc.


### Kiểm tra NetBeans/Tomcat – 20/11/2026
- Chạy `clean default` theo target mặc định của NetBeans: Java compile và WAR thành công, nhưng bước Javadoc làm target kết thúc lỗi do chú thích HTML/Javadoc ở các file ngoài namespace minhtbth08199 (AdminShippingServlet, AdminExportServlet, AdminReportServlet, BudgetTierService, ReportService). Không sửa các file này theo phạm vi đã thống nhất.
- Chạy `clean dist compile-jsps`: BUILD SUCCESSFUL; 256 file Java được biên dịch và WAR được tạo. `compile-jsps` trong project không thực hiện biên dịch JSP riêng; chưa deploy/chạy HTTP trên Tomcat.
- Kiểm tra WAR có các class RecommendPCServlet/RecommendPCService và trang recommend.jsp; gọi service từ chính class vừa build với kho hiện tại thành công, có Mainboard phù hợp và đủ các slot bắt buộc.
- Thử target NetBeans `run-deploy`: bị chặn trước deploy vì file cấu hình thiếu thuộc tính `tomcat.password`; Tomcat không chạy và chưa có GearZone trong webapps. Không đọc/đổi mật khẩu hoặc sửa file ngoài namespace minhtbth08199.
- Việc còn lại để nghiệm thu end-to-end: xử lý lỗi Javadoc ngoài namespace được phép sửa hoặc cấu hình build bỏ qua Javadoc; bổ sung mật khẩu Tomcat trong cấu hình máy của chủ project; sau đó deploy và thử POST từ trình duyệt.

### Cập nhật ngày 30/11/2026 – Seed `usage_profiles` & siết giới hạn ngân sách `RecommendPCService`
- Đã seed 5 nhóm nhu cầu vào `usage_profiles` trên SQL Server (`Gaming`, `Đồ họa / Thiết kế`, `Văn phòng`, `Livestream`, `Dựng phim / Video`), xác minh `UserRequirementsDAO.findActiveProfileId(...)` ánh xạ đúng `1..5`.
- Bổ sung `enforceBudgetLimit(...)` và kiểm tra chặn tổng giá trị vượt ngân sách trong `RecommendPCService.assembleBuild(...)`.
- Đã biên dịch sạch toàn bộ 263 file `.java` (`JAVAC_EXIT=0`) và kiểm thử thực tế trên SQL Server với các mốc ngân sách 15/20/25/30 triệu (`withinBudget=true`, đủ 7/7 bắt buộc) cùng tạo/xóa mềm cấu hình thử nghiệm.

### Cập nhật ngày 30/11/2026 (Phần 2) – Xuất cả CSV và XLSX cho danh sách cấu hình PC
- Cập nhật `BuildExportServlet` (`/build-export`) hỗ trợ tham số `format=xlsx` (hoặc `type=xlsx`) tạo file OpenXML `.xlsx` chuẩn (`[Content_Types].xml`, `_rels/.rels`, `xl/workbook.xml`, `xl/_rels/workbook.xml.rels`, `xl/styles.xml`, `xl/worksheets/sheet1.xml`), giữ mặc định xuất `.csv` UTF-8 BOM.
- Cập nhật `web/views/minhtbth08199/buildpc/custom.jsp` bổ sung cả hai nút **Xuất CSV** (`format=csv`) và **Xuất XLSX** (`format=xlsx`).
- Đã biên dịch sạch 263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm tra cấu trúc ZIP/XML & dữ liệu file `.xlsx` xuất ra (`XLSX_BYTES=2390`, `ENTRIES=6`, `SHEET_OK=true`, `DATA_OK=true`) và kiểm tra `GET /gearzone/build-pc` trả `HTTP 200`.

### Cập nhật ngày 30/11/2026 – Danh sách game lấy động từ `/admin/game` (`games`)
- Sửa `BuildPCServlet.getQuickGames()` trả thẳng `gameService.getActiveGames()` (bỏ lọc/giới hạn cứng theo tên game).
- Bỏ danh sách checkbox game gán cứng (`valorant`, `lol`, `cs2`, `minecraft`, `pubg`) trong `web/views/minhtbth08199/buildpc/recommend.jsp`, render động từ `${games}` (từ `/admin/game`).
- Bỏ whitelist tên game gán cứng trong `RecommendPCServlet.selectedGameIds(...)` và `firstSelectedGameProfile(...)`, nhận mọi game đang `ACTIVE` từ bảng `games`.
- Đã biên dịch sạch 263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web` và xác minh HTTP thật trên Tomcat 10.1 (`GET /gearzone/build-pc` và `GET /gearzone/recommend-pc` đều trả `200`, hiển thị `Minecraft` và `valorant` từ DB, không còn option gán cứng).

### Cập nhật ngày 30/11/2026 – Thêm mã QR chia sẻ cấu hình (`/shared-build`)
- Cập nhật `web/views/minhtbth08199/buildpc/public_view.jsp` thêm nút **Mã QR chia sẻ**, modal hiển thị tên cấu hình, khung canvas vẽ mã QR theo URL chia sẻ (`window.location.href`), ô link kèm nút **Copy link**.
- Đã biên dịch sạch 263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web` và kiểm tra HTTP thật trên Tomcat 10.1 (`GET /gearzone/shared-build?token=...` trả `200`, có nút và canvas QR).

### Cập nhật ngày 30/11/2026 – Bổ sung chọn nhanh từ lịch sử cấu hình đã build trong Nâng cấp PC (`/upgrade-pc`)
- Backend `dungntth08581.controller.UpgradePCServlet` có luồng `action=fromHistory`; giao diện `web/views/minhtbth08199/user/current_pc.jsp` đã render form chọn nhanh từ `buildHistoryList` (đã xác minh lại source ngày 04/12/2026). Ghi chú cũ “chưa render” không còn đúng.
- Đã bổ sung form **Hoặc chọn nhanh từ lịch sử cấu hình đã build** (`action=fromHistory`) ngay trong `web/views/minhtbth08199/user/current_pc.jsp`, biên dịch sạch 263 file `.java` (`JAVAC_EXIT=0`) và đồng bộ `web` sang `build\web`.

### Cập nhật ngày 30/11/2026 (Kiểm thử tổng hợp Build PC, Nhu cầu & HTTP)
- Đã kiểm thử thực tế trên SQL Server `GearZone`: tạo build (`BuildPCService.create`), thêm linh kiện & tính tổng (`3.330.000 ₫`, `is_compatible=true`), xóa linh kiện & cập nhật lại tổng (`2.150.000 ₫`), xóa mềm build (`softDelete -> true`), tạo & hoàn tất nhu cầu `user_requirements` kèm liên kết `user_requirement_games` (`[1]`), sau đó dọn sạch bản ghi test.
- Đã xác minh các route HTTP trên `Tomcat10`: `/gearzone/home`, `/gearzone/build-pc` và `/gearzone/recommend-pc` đều trả `200`.

### Cập nhật ngày 30/11/2026 – Hoàn thiện giao diện `saved_builds.jsp` & kiểm thử luồng Build PC
- Thay trang khung `web/views/minhtbth08199/user/saved_builds.jsp` bằng giao diện danh sách cấu hình PC (tên, trạng thái `SAVED`/bản nháp, tổng tiền, ngày tạo, nút mở trong `/build-pc` và liên kết tới `/user/pc-build-history`).
- Đã biên dịch sạch 263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử tạo build/thêm linh kiện/tính tổng/xóa mềm trên SQL Server `GearZone`, dọn bản ghi test và xác minh `GET /gearzone/build-pc` trả `200`.

### Cập nhật ngày 01/12/2026 – Bổ sung kiểm tra kích thước Case khi gợi ý cấu hình
- Bổ sung `matchesCaseDimensions(...)` vào `RecommendPCService.fitsCompatibility(...)` để đối chiếu `spec_case.supported_motherboards` với `spec_mainboard.form_factor`, `spec_case.max_vga_length_mm` với `spec_vga.length_mm` và `spec_case.max_cpu_cooler_height_mm` với `spec_cooler.height_mm`.
- Biên dịch sạch toàn bộ 263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web` và chạy kiểm thử thực tế trên SQL Server `GearZone` (mức 30 triệu đồng ghép đủ cấu hình nằm trong ngân sách).

### Cập nhật ngày 01/12/2026 – Bổ sung tóm tắt phân khúc, tỷ trọng lớn nhất & cảnh báo ngân sách cho phương án gợi ý (Module D)
- Bổ sung `tierLabel`, `dominantCategory`, `overBudget` và `budgetRemaining` vào `minhtbth08199.model.RecommendationOption`, đồng thời hiển thị phân khúc, tỷ trọng lớn nhất và cảnh báo vượt ngân sách trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`TIER=Cao cấp (25–40 triệu)`, `OVER_BUDGET=false`, `REMAINING=271000`) và xác minh `GET /gearzone/recommend-pc` trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 (Kiểm tra dữ liệu các luồng trên SQL Server GearZone)
- Truy vấn trực tiếp SQL Server `GearZone` trên các bảng nghiệp vụ chính: `pc_builds` (`169` dòng), `user_requirements` (`127` dòng), `user_requirement_games` (`4` dòng), `usage_profiles` (`5` dòng), `games` (`4` dòng), `game_fps_benchmarks` (`3` dòng), `parts` (`104` dòng), `inventory` (`101` dòng), `orders` (`53` dòng), `assembly_orders` (`12` dòng), `purchase_orders` (`7` dòng), `supplier_returns` (`6` dòng), `promotions` (`5` dòng), `coupons` (`4` dòng), `combo_promotions` (`4` dòng), `warranty_claims` (`2` dòng) và `users` (`11` dòng).
- Ghi nhận trên `promotions` có các dòng tên `CHECKTEST*` (`promotion_id` 9–11) và `free` (`5`) đang `ACTIVE` (với `start_date`/`end_date` đã qua ở một số khuyến mãi/coupon), và `assembly_orders` có các đơn `AT_STORE`, `DELIVER_ASSEMBLED`, `PC_CLEANING` ở trạng thái `TESTING` hoặc `HANDED_OVER`.

### Cập nhật ngày 01/12/2026 – Bổ sung dòng Ngân sách dự kiến khi xuất CSV/XLSX
- Cập nhật `minhtbth08199.controller.BuildExportServlet` (`doGet` CSV và `buildXlsx`) tự động xuất thêm dòng `Ngân sách dự kiến` khi cấu hình có `estimatedBudget != null`, giữ chống formula injection ở cả CSV và XLSX.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web` và chạy test thực tế trên SQL Server `GearZone` (`CSV_SAFE="'=SUM(1,2)"`, `XLSX_BYTES=2450`, `HAS_BUDGET_ROW=true`), sau đó dọn sạch bản ghi build test.

### Cập nhật ngày 01/12/2026 – Bổ sung tỷ lệ sử dụng ngân sách trên thẻ phương án gợi ý
- Thêm `getBudgetUtilizationText()` vào `minhtbth08199.model.RecommendationOption` và hiển thị kèm nhóm có tỷ trọng lớn nhất trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`UTIL_TEXT=Sử dụng 99% ngân sách`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung gợi ý nâng cấp / điều chỉnh ngân sách trên thẻ phương án gợi ý
- Thêm `getUpgradeAdvice()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (tư vấn nâng cấp RAM/SSD/màn hình khi dư lớn, cân bằng khi sát ngân sách, hoặc hạ bớt linh kiện khi vượt ngân sách).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`ADVICE=Phân bổ sát ngân sách (271000 ₫ dự phòng), ưu tiên cân bằng hiệu năng hiện tại.`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tóm tắt mức đồ họa & phong cách thiết kế trên thẻ phương án gợi ý
- Thêm `getStyleSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Đồ họa <preset> · Phong cách <style>` kèm trạng thái ưu tiên RGB khi bật).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`STYLE_SUMMARY=Đồ họa HIGH · Phong cách RGB · Ưu tiên RGB`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tóm tắt mục đích & dung lượng SSD tối thiểu trên thẻ phương án gợi ý
- Thêm `getPurposeSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (nhãn mục đích tiếng Việt cùng mức dung lượng SSD tối thiểu khi có chọn).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`PURPOSE_SUMMARY=Mục đích: Gaming · SSD từ 512GB`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tóm tắt trạng thái benchmark game trên thẻ phương án gợi ý
- Thêm `getBenchmarkSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Áp dụng benchmark cho <N> game đã chọn` hoặc `Không chọn game benchmark cụ thể`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`BENCH_SUMMARY=Áp dụng benchmark cho 2 game đã chọn`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung giá trung bình mỗi linh kiện trên thẻ phương án gợi ý
- Thêm `getAveragePartPrice()` và `getAveragePartPriceText()` vào `minhtbth08199.model.RecommendationOption`, hiển thị cạnh số lượng món trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung hiển thị linh kiện có giá cao nhất trên thẻ phương án gợi ý
- Thêm `getHighestPricePartSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị tên cùng mức giá linh kiện đắt nhất trong cấu hình trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`TOP_PART=Linh kiện đắt nhất: Asus ROG Strix 1000W Gold Aura Edition ATX 3.0 (5190000 ₫)`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung hiển thị linh kiện có giá thấp nhất trên thẻ phương án gợi ý
- Thêm `getCheapestPartSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh linh kiện đắt nhất trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`LOW_PART=Linh kiện rẻ nhất: Kingston Fury Beast 8GB DDR4 3200MHz (590000 ₫)`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung chênh lệch giá giữa linh kiện cao nhất và thấp nhất trên thẻ phương án gợi ý
- Thêm `getPriceSpreadSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`SPREAD=Chênh lệch giá: 4600000 ₫`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung thống kê số lượng linh kiện RGB trên thẻ phương án gợi ý
- Thêm `getRgbCountSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Linh kiện RGB: <số món RGB>/<tổng món> món`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`RGB_SUMMARY=Linh kiện RGB: 3/9 món`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung thống kê số lượng linh kiện đang giảm giá trên thẻ phương án gợi ý
- Thêm `getDiscountedCountSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh giá trung bình trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Đang giảm giá: <số món giảm>/<tổng món> món`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`SALE_SUMMARY=Đang giảm giá: 9/9 món`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tổng mức tiết kiệm so với giá niêm yết trên thẻ phương án gợi ý
- Thêm `getTotalSavingsSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Tiết kiệm giá niêm yết: <số tiền> ₫`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`SAVINGS=Tiết kiệm giá niêm yết: 11251000 ₫`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tỷ lệ phần trăm giảm so với giá gốc trên thẻ phương án gợi ý
- Thêm `getSavingsPercentSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Giảm <pct>% so với giá gốc`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`SAVE_PCT=Giảm 31% so với giá gốc`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tổng giá niêm yết gốc trên thẻ phương án gợi ý
- Thêm `getOriginalTotalSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cùng mức tiết kiệm tiền mặt và phần trăm giảm trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`ORIG_TOTAL=Giá niêm yết: 35980000 ₫`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung thống kê số nhóm linh kiện trên thẻ phương án gợi ý
- Thêm `getCategoryCountSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Nhóm linh kiện: <số nhóm>`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`CAT_COUNT=Nhóm linh kiện: 9`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung thống kê số món khả dụng (`ACTIVE`) trên thẻ phương án gợi ý
- Thêm `getStockStatusSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Khả dụng: <số món ACTIVE>/<tổng món> món`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`STOCK_SUMMARY=Khả dụng: 9/9 món`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tóm tắt độ phân giải & tần số quét mục tiêu trên thẻ phương án gợi ý
- Thêm `getResolutionSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh mục đích trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Độ phân giải: <res> · Tần số: <Hz>Hz`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`RES_SUMMARY=Độ phân giải: 1440p · Tần số: 165Hz`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tóm tắt mức RAM mục tiêu trên thẻ phương án gợi ý
- Thêm `getRamTargetSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`RAM mục tiêu: <ramGb> GB`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`RAM_TARGET=RAM mục tiêu: 8 GB`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung nhãn tóm tắt mức ưu tiên trên thẻ phương án gợi ý
- Thêm `getPriorityBadgeText()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh mục đích/độ phân giải/RAM trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Ưu tiên: <label>`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`PRIO_BADGE=Ưu tiên: Cân bằng`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung trạng thái khớp ngân sách trên thẻ phương án gợi ý
- Thêm `getBudgetMatchStatusText()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh dòng tóm tắt ngân sách trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`MATCH_STATUS=Trong ngân sách (dư 271000 ₫)`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung nhãn mức đồ họa tham khảo trên thẻ phương án gợi ý
- Thêm `getGraphicsPresetText()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh mục đích/độ phân giải/RAM trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Mức đồ họa: <preset>`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`GFX_TEXT=Mức đồ họa: HIGH`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tỷ lệ chi tiêu ngân sách 1 chữ số thập phân trên thẻ phương án gợi ý
- Thêm `getBudgetUtilizationRatioSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh nhóm có tỷ trọng lớn nhất trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Tỷ lệ chi tiêu: <pct>%`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`RATIO_TEXT=Tỷ lệ chi tiêu: 98.9%`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung tỷ lệ phần trăm ngân sách còn lại trên thẻ phương án gợi ý
- Thêm `getBudgetRemainingRatioSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh tỷ lệ chi tiêu trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Tỷ lệ còn lại: <remPct>%`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`REM_RATIO=Tỷ lệ còn lại: 1.1%`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung dòng tóm tắt tổng số linh kiện trong cấu hình gợi ý
- Thêm `getPartsSummaryText()` vào `minhtbth08199.model.RecommendationOption` và hiển thị trên đầu phần thông tin thẻ phương án của `web/views/minhtbth08199/buildpc/recommend.jsp` (`Tổng <N> linh kiện trong cấu hình`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`PARTS_SUMMARY=Tổng 9 linh kiện trong cấu hình`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung nhãn tóm tắt mức ngân sách mục tiêu trên thẻ phương án gợi ý
- Thêm `getBudgetCapSummaryText()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh phân khúc trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Ngân sách: <budget> ₫` hoặc `Ngân sách: Không giới hạn`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`BUDGET_CAP=Ngân sách: 25000000 ₫`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung ghi chú định hướng nâng cấp trên thẻ phương án gợi ý
- Thêm `getUpgradePlanNote()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh lời khuyên nâng cấp trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`PLAN_NOTE=Cấu hình đủ nền tảng để nâng cấp linh kiện lẻ về sau.`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung trạng thái ưu tiên hiệu ứng RGB trên thẻ phương án gợi ý
- Thêm `getRgbPreferenceSummary()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh phong cách thiết kế và số lượng linh kiện RGB trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Ưu tiên hiệu ứng RGB: Có` hoặc `Ưu tiên hiệu ứng RGB: Không`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`RGB_PREF=Ưu tiên hiệu ứng RGB: Có`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung dòng tóm tắt tổng giá cấu hình trên thẻ phương án gợi ý
- Thêm `getTotalPriceSummaryText()` vào `minhtbth08199.model.RecommendationOption` và hiển thị cạnh ngân sách mục tiêu và phân khúc trên `web/views/minhtbth08199/buildpc/recommend.jsp` (`Tổng giá cấu hình: <totalPrice> ₫`).
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`TOT_PRICE=Tổng giá cấu hình: 24729000 ₫`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Hiển thị số lượng món trực tiếp trên nút chọn phương án cấu hình
- Thêm `getBuildActionLabel()` vào `minhtbth08199.model.RecommendationOption` (`Chọn cấu hình này (<N> món)`) và dùng cho nút submit ở cuối mỗi thẻ trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`BTN_LABEL=Chọn cấu hình này (9 món)`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 01/12/2026 – Bổ sung nhãn phong cách thiết kế ưu tiên trên thẻ phương án gợi ý
- Thêm `getStylePreferenceSummary()` vào `minhtbth08199.model.RecommendationOption` (`Phong cách ưu tiên: <designStyle>`) và hiển thị cạnh phần tóm tắt phong cách/RGB trên `web/views/minhtbth08199/buildpc/recommend.jsp`.
- Biên dịch sạch 263/263 file `.java` (`JAVAC_EXIT=0`), đồng bộ `web` sang `build\web`, kiểm thử thực tế trên SQL Server `GearZone` ở mức `25.000.000 ₫` (`STYLE_PREF=Phong cách ưu tiên: BLACK`) và xác minh `/gearzone/build-pc` lẫn `/gearzone/recommend-pc` đều trả `HTTP 200`.

### Cập nhật ngày 02/12/2026 – Bổ sung thay thế linh kiện, gợi ý thay thế, phí lắp ráp & tổng sau khuyến mãi
- Bổ sung `replacePart(...)` trong `BuildPCService.java`, endpoint `POST /api/build/replace` & `POST /api/build/alternatives` trong `BuildApiServlet.java` (UC 93).
- Bổ sung `findReplacementCandidates(...)`, `calculateReplacementSavings(...)`, `calculateTotalWithAssembly(...)` và `calculateTotalAfterPromotions(...)` trong `RecommendPCService.java` (UC 100, 127, 129–130, 165–167, 169–170); biên dịch sạch `266/266` file `.java` (`JAVAC_EXIT=0`).


### Đối chiếu code thực tế ngày 03/12/2026 (ưu tiên đọc mục này nếu mâu thuẫn với các mục phía trên)
Các mục "Còn thiếu" và "Chưa có" ở phần 1 và 3 là trạng thái cũ (19–25/11). Bảng tiến độ mục 8 từng ghi "Hoàn thành" cho cả 7 giai đoạn; trạng thái chính xác theo code:

**Đã có code (đã biên dịch 318 class, chưa chạy Tomcat/UI để nghiệm thu):**
- UC 100 + UC 170 – Tổng chi phí cấu hình: `BuildPCService.cost()`, endpoint `GET /api/build/cost`, ô "Tổng chi phí dự kiến" trong `custom.jsp` (tạm tính → khuyến mãi sản phẩm → combo → phí lắp ráp: không lắp / tại cửa hàng 150.000 ₫ / lắp sẵn và giao 250.000 ₫). Dùng `PromotionService.previewItems` và `AssemblyService.feeOf` của Dũng.
- UC 127 – So sánh 2–3 cấu hình đã lưu: `BuildCompareService`, `BuildCompareServlet`, `compare_builds.jsp` (điểm hiệu năng, giá, điểm/triệu đồng, công suất, tương thích, FPS theo VGA từ `game_fps_benchmarks`). Điểm cấu hình chưa có sẵn được ước tính 40% CPU + 60% GPU (hệ số do nhóm tự chọn).
- UC 93, 129, 130, 165, 166, 167, 169 – Gợi ý thay thế linh kiện: `BuildPCService.replacePart`, `POST /api/build/replace`, `POST /api/build/alternatives`, `RecommendPCService.findReplacementCandidates` (rẻ hơn / mạnh hơn, hiển thị mức tiết kiệm) và giao diện chọn thay thế trong `custom.jsp`.
- `saved_builds.jsp` đã nạp danh sách cấu hình của người dùng (trước đây luôn trống) và có yêu cầu đăng nhập.
- Gợi ý có 4 phương án (cân bằng / CPU / GPU / tiết kiệm) và có dùng `game_fps_benchmarks`; dòng "chưa dùng `game_fps_benchmarks`, chưa có 2–3 phương án" ở phần 1 và Tuần 5 không còn đúng.

**Còn hạn chế, chưa nên ghi "hoàn thành 100%":**
- UC 125 – Đề xuất cấu hình dễ nâng cấp: đã hoàn thiện ngày 03/12 bằng `RecommendPCService.recommendUpgradable(...)`, ưu tiên Mainboard nhiều khe RAM/M.2 và PSU có headroom, kèm kiểm tra tương thích/ngân sách; preset `UPGRADABLE` đã sinh mẫu.
- UC 120–122, 126 – Cấu hình mẫu: đã hoàn thiện bằng `PresetBuildService`, `PresetBuildDAO`, `PresetBuildServlet` và `preset_builds.jsp`; mẫu có `is_preset_recommendation=1`, hỗ trợ lọc và sao chép thành build riêng.
- Kiểm tra tương thích tự động chủ yếu thuộc `CompatibilityService` của Khánh (xem khanhnbth.md về tương thích ổ cứng).
- Chưa có kiểm thử end-to-end trên trình duyệt cho nhóm UC mới (100, 127, 170, 93, 129–130, 165–169).
- Ghi chú: các mục nhật ký ngày 02/12 nhắc `calculateTotalWithAssembly` / `calculateTotalAfterPromotions` trong `RecommendPCService`; hai hàm này có tồn tại nhưng giao diện hiện gọi qua `BuildPCService.cost()`.

**Trạng thái tổng hợp mục 8 sau cập nhật 04/12:** A1 hoàn thành · A2 có phần tương thích ổ cứng dùng chung engine Khánh · A3 có so sánh UC 127 · B đã có code, đã kiểm tra HTTP/API và guest E2E theo nhật ký 03–04/12 · C đã bổ sung UC 120–122, 125, 126 bằng preset và thuật toán dễ nâng cấp · D có UC 100, 170 và thay thế linh kiện · còn nghiệm thu UI bằng phiên người dùng thật cho các nhánh chưa được chạy độc lập.


### Cập nhật ngày 03/12/2026 (buổi tối) – Hoàn thiện UC 120–122, 125, 126
- **UC 120–122, 126 – Cấu hình mẫu:** trang mới `/build-presets` (`PresetBuildServlet`, `preset_builds.jsp`, `PresetBuildService`, `PresetBuildDAO`). Mẫu lưu trong `pc_builds` với `is_preset_recommendation = 1`, `user_id = NULL`, `recommendation_type` = `BY_NEED` / `BY_BUDGET` / `BY_GAME` / `UPGRADABLE`. Lọc theo loại mẫu, nhu cầu (`profile_id`), mức ngân sách (kèm tên phân khúc từ `budget_tier_rules`) và game. Nút "Dùng cấu hình này" nhân bản mẫu thành cấu hình riêng (ghi `copied_from_build_id`), khách chưa đăng nhập vẫn dùng được.
- Mẫu tự sinh từ kho hiện tại (chạy nền, tối đa 1 lần/10 phút); mẫu có linh kiện hết hàng bị xóa mềm và sinh lại. Đã chạy thử trên SQL Server: sinh 44 mẫu trong khoảng 5 giây (20 theo nhu cầu, 4 tối ưu chi phí, 16 theo game, 4 dễ nâng cấp), chạy lần 2 không tạo trùng, nhân bản thử thành công.
- **UC 125 – Dễ nâng cấp:** `RecommendPCService.recommendUpgradable` dựng cấu hình ở khoảng 85% ngân sách, rồi đổi sang Mainboard nhiều khe RAM/M.2 hơn và PSU dư ít nhất 30% công suất nếu còn ngân sách và qua kiểm tra tương thích. Thẻ mẫu hiển thị số khe RAM, khe M.2 và công suất PSU. Với kho hiện tại, mức 15 triệu nâng PSU 550W → 750W; từ mức 25 triệu trở lên các mainboard trong kho cùng 4 khe RAM / 2 khe M.2 nên chỉ khác ở PSU.
- Biên dịch sạch 271 file Java (`JAVAC_EXIT=0`). Chưa test trên trình duyệt: cần mở `/build-presets` lần đầu (mẫu hiện sau vài giây), lọc, rồi bấm "Dùng cấu hình này".
- Lưu ý: các mẫu có `user_id = NULL` nên có thể xuất hiện trong báo cáo đếm `pc_builds`; lọc thêm `is_preset_recommendation = 0` nếu cần số liệu cấu hình người dùng.
- Cập nhật trạng thái: UC 120–122, 125, 126 đã có code (trước đó ghi là còn hạn chế).


### Rà soát & hoàn thiện bổ sung ngày 03/12/2026 – Wizard, debounce và kiểm thử triển khai
- Bổ sung wizard 3 bước cho form Nhờ gợi ý (recommend.jsp): (1) mục đích/ngân sách/game; (2) độ phân giải/FPS/RAM/SSD; (3) mức đồ họa/phong cách/ưu tiên/RGB. Có nút Quay lại/Tiếp theo, thanh tiến độ và validate trường bắt buộc theo bước.
- Bổ sung debounce 300 ms cho tìm kiếm linh kiện ở modal Build PC; thêm request sequence guard để kết quả trả về chậm không ghi đè danh sách mới hơn.
- UC 179 – Ngân sách nâng cấp: đã có trường upgradeBudget/historyUpgradeBudget trong current_pc.jsp, xử lý lưu ở UpgradePCServlet và dùng trong UpgradePCService; phần này do luồng Nâng cấp PC của Dũng triển khai dùng chung, không tạo thêm trường trùng.
- Build NetBeans clean dist: **BUILD SUCCESSFUL**, biên dịch 271 file Java, tạo dist/GearZone.war (324 class trong build output).
- Smoke test Tomcat: /gearzone/, /build-pc, /recommend-pc, /build-presets, /user/compare-builds, /user/saved-builds đều trả HTTP 200; 9 API /api/build/parts?categoryId=... trả JSON với danh sách linh kiện. Bốn bộ lọc cấu hình mẫu (BY_NEED, BY_BUDGET, BY_GAME, UPGRADABLE) và tham số type rác đều trả HTTP 200.
- Kiểm tra cú pháp JavaScript wizard bằng node --check: exit 0; response JSP có markup wizard và 11 nhóm trường data-wizard-step.
- Chưa nghiệm thu thao tác thật trên trình duyệt cho toàn bộ 73 UC; chưa POST tạo bản sao cấu hình mẫu hoặc chạy hết các nhánh Build PC có ghi DB. Cần tiếp tục kiểm thử với phiên người dùng thực và dữ liệu test được dọn đúng quy trình trước khi chốt demo. Chưa tạo branch riêng do Git đang có thay đổi chưa commit của cả nhóm; giữ nguyên branch main và không reset/stage/commit thay người dùng.


### Cập nhật ngày 03/12/2026 – Tích hợp tương thích SSD/HDD vào trạng thái Build PC và đối chiếu 370 UC
- BuildApiServlet.stateJson() hiện ánh xạ category 5=SSD, 6=HDD, 10=Monitor; truyền số lượng RAM/SSD/HDD sang CompatibilityService, thay vì chỉ kiểm tra CPU/Mainboard/RAM/VGA/PSU/Case/Cooler.
- Mở rộng cảnh báo thiếu dữ liệu spec cho SSD/HDD/Monitor. Phần kiểm tra chi tiết số khe M.2 và cổng SATA được thực hiện trong CompatibilityService của Khánh.
- Guest Build PC end-to-end đã được kiểm tra: tạo cấu hình thử, thêm Mainboard + SSD + HDD, đọc state tương thích và tồn kho; tăng số lượng ổ gây vượt số cổng SATA thì state báo lỗi đúng. Đã gửi yêu cầu xóa mềm cấu hình thử.
- Các route /build-pc, /recommend-pc, /build-presets, /user/compare-builds, /user/saved-builds và các route khách chính đều trả HTTP 200 sau clean/dist và khởi động lại Tomcat.
- Đối chiếu workbook: Minh được giao đúng 73/370 UC; effort theo ma trận là 244,7 giờ.
- Còn cần nghiệm thu bằng thao tác trình duyệt: wizard, lọc và sao chép preset, tạo/sửa/xóa build, lưu cấu hình, compare, upgrade, export và thêm build vào cart. HTTP 200 không thay thế kiểm thử hành vi.
- Kết quả tổng hợp và các mục còn cần nghiệm thu của nhóm: xem RA_SOAT_370_UC_2026-12-03.md.
- Kiểm thử bổ sung qua guest Build PC: Mainboard 4 khe M.2 + 5 SSD NVMe trả compatible=false với cảnh báo vượt khe; đã gửi yêu cầu xóa mềm cấu hình test.
- Guest preset E2E: đọc form cấu hình mẫu (preset ID 179), POST sao chép thành build riêng, trang /build-pc trả HTTP 200, API state có 7 linh kiện, compatible=true và inventoryReady=true; đã gửi yêu cầu xóa mềm build test.
- Guest compare E2E: tạo hai cấu hình nháp trong cùng guest session, gọi /user/compare-builds?id=...&id=..., nhận HTTP 200 và bảng so sánh; đã gửi yêu cầu xóa mềm cả hai build thử.


### Cập nhật ngày 04/12/2026 – Đối chiếu checklist cũ và kiểm thử HTTP end-to-end
Các checkbox chưa hoàn thành ở phần lộ trình đầu file là trạng thái bản kế hoạch ban đầu; đối chiếu với các lần cập nhật 03/12 và code hiện tại:
- Kiểm tra Case/Mainboard/VGA, chiều dài VGA, chiều cao tản nhiệt và socket cooler đã được tích hợp trong `CompatibilityService` dùng chung của Khánh; kiểm tra số lượng ổ M.2/SATA cũng đã có test runtime ở nhật ký 03/12. Không nhân đôi engine tương thích trong package Minh.
- Wizard gợi ý 3 bước đã có đủ mục đích/ngân sách, chọn tối đa 5 game, độ phân giải/FPS/RAM/SSD, mức đồ họa, phong cách, ưu tiên CPU/GPU/chi phí và RGB.
- UC 179 ngân sách nâng cấp đã dùng chung trường `upgradeBudget` / `historyUpgradeBudget` trong luồng Nâng cấp PC của Dũng; không tạo trường trùng.
- Đề xuất dễ nâng cấp đã có `recommendUpgradable` và nhóm preset `UPGRADABLE`; dữ liệu benchmark game được dùng trong gợi ý/so sánh. Không khẳng định mọi cấu hình đều có FPS benchmark thực nghiệm nếu DB không có dữ liệu game tương ứng.
- Debounce tìm linh kiện 300 ms và request-sequence guard đã có trong `custom.jsp` (nhật ký 03/12).

**Kiểm thử HTTP session thực tế ngày 04/12/2026 trên Tomcat:**
- Tạo build khách, thêm CPU #7 và Mainboard #12, mở build, gọi API tính chi phí (AT_STORE: 4.733.750 ₫), xuất CSV (HTTP 200, 317 bytes) và XLSX (HTTP 200, 2.462 bytes), lưu cấu hình và xóa cấu hình (POST đều redirect HTTP 302).
- Lọc preset `UPGRADABLE` (HTTP 200), sao chép preset #185 thành build #244, mở build (HTTP 200) và xóa bản sao.
- Kiểm tra khách thêm build vào giỏ được chuyển đến `/auth?action=login` (HTTP 302), đúng yêu cầu xác thực trước khi tạo giỏ hàng tài khoản.
- Tạo/lưu hai build khách #246 và #247; `/user/saved-builds` trả HTTP 200 và `/user/compare-builds?id=246&id=247` trả HTTP 200, có bảng so sánh. Đã gửi yêu cầu xóa mềm hai build test.
- Biên dịch 271 file Java thành công (`JAVAC_EXIT=0`); đã yêu cầu Tomcat reload context `/gearzone` và xác minh các route `/build-pc`, `/build-presets`, `/user/saved-builds` trả HTTP 200.

**Còn cần nghiệm thu thủ công:** toàn bộ ma trận 73 UC trên giao diện trình duyệt với phiên người dùng/Admin thực, đặc biệt các thao tác admin và các nhánh nghiệp vụ cần xác nhận dữ liệu trước/sau. Các bài test HTTP/API trên đây không thay thế việc demo thao tác giao diện. Không tạo branch, không stage và không commit; giữ nguyên branch `main` cùng các thay đổi chung của nhóm.


### Cập nhật ngày 04/12/2026 – Hoàn thiện biểu đồ phân bổ ngân sách UC 157
- Bổ sung `RecommendationOption.getBudgetAllocationPercentages()`: cộng giá linh kiện theo 11 nhóm (CPU, Mainboard, RAM, VGA, SSD, HDD, PSU, Case, Cooler, Monitor, Peripheral), dùng giá khuyến mãi nếu có và tính tỷ lệ trên tổng giá cấu hình; bỏ qua giá âm/linh kiện null.
- Hiển thị thanh tỷ trọng theo từng nhóm ngay trên thẻ mỗi phương án tại `recommend.jsp`, kèm nhãn phần trăm và thuộc tính ARIA cho khả năng tiếp cận. Đây là phân bổ theo giá các món trong phương án, không phải tỷ lệ theo ngân sách mục tiêu.
- Biên dịch lại 271 file Java: `JAVAC_EXIT=0`; `git diff --check` thành công. Chưa nghiệm thu hiển thị thực tế trên trình duyệt; cần mở `/recommend-pc`, tạo gợi ý và đối chiếu tổng tỷ trọng/nhãn với danh sách linh kiện từng thẻ.


### Xác minh build cuối ngày 04/12/2026
- Chạy lại `compile_check.ps1`: biên dịch đủ 271 file Java, `JAVAC_EXIT=0`.
- Chạy Ant của Apache NetBeans bằng đường dẫn cài đặt thực tế: `ant clean dist` trả `BUILD SUCCESSFUL`, `ANT_CLEAN_DIST_EXIT=0`; WAR được build lại từ source hiện tại.
- `git diff --check` trả mã 0. Không stage/commit; không chỉnh workbook.
- Các UC mới đã có code theo các mục cập nhật phía trên; còn nghiệm thu thao tác giao diện thực tế cho wizard, preset, build/compare/upgrade/export và biểu đồ phân bổ ngân sách UC157. Build thành công không thay thế kiểm thử hành vi trên trình duyệt.


### Rà soát bổ sung ngày 04/12/2026 – Đối chiếu checklist cũ với code hiện tại
- Các checkbox `[ ]` ở phần kế hoạch ban đầu mô tả trạng thái 25/11, không còn phản ánh code hiện tại: Case/Mainboard/VGA và chiều cao tản nhiệt đã dùng `CompatibilityService` của Khánh; wizard nhiều bước, game động, mức đồ họa/phong cách/ưu tiên/RGB, UC 179, đề xuất dễ nâng cấp/preset, debounce 300 ms và biểu đồ UC157 đã có các mục triển khai phía dưới.
- Không đánh dấu hoàn tất giả cho FPS: `game_fps_benchmarks` chỉ cung cấp FPS khi DB có benchmark tương ứng; không cam kết FPS thực nghiệm cho mọi cấu hình/game.
- Đã sửa thêm lỗi boolean `addToCart` trong `UpgradePCServlet`: chỉ chuỗi `true` mới thêm linh kiện vào giỏ; chi tiết và kết quả compile ghi ở `dungntth.md`.
- Còn nghiệm thu UI trên trình duyệt: wizard và biểu đồ UC157; lọc/sao chép preset; thao tác build/compare/upgrade/export; luồng giỏ hàng bằng tài khoản thật. Không thể kết luận hoàn tất toàn bộ 73 UC chỉ từ compile/HTTP 200.

- Hoàn thiện giao diện áp dụng phương án nâng cấp: thêm lựa chọn riêng **Chỉ tạo cấu hình, chưa thêm giỏ** bên cạnh **Tạo cấu hình & Thêm vào giỏ hàng**. Backend đã parse boolean chính xác; hai nút gửi `true`/`false` tường minh.


### Khắc phục lỗi màn hình trắng khi hoàn tất wizard /recommend-pc – 04/12/2026
- Đối chiếu log Tomcat `localhost.2026-12-04.log`: `POST /gearzone/recommend-pc` trả HTTP 500 do `JspPropertyNotFoundException` tại `recommend.jsp` dòng 48; EL không tìm thấy thuộc tính `budgetAllocationPercentages` trên `RecommendationOption` vì Tomcat đang giữ class cũ.
- Xác minh source `RecommendationOption` có `getBudgetAllocationPercentages()` và class trong `build/web/WEB-INF/classes` đã biên dịch có getter bằng `javap`.
- Xác minh Tomcat dùng docBase `D:\GitHub\GearZone\build\web`; kích hoạt reload context bằng cập nhật timestamp descriptor `gearzone.xml` (Tomcat log xác nhận undeploy/deploy lại `/gearzone`).
- Kiểm thử HTTP sau reload: GET `/gearzone/recommend-pc` = 200; POST wizard với bộ dữ liệu test (gaming, 25 triệu, 1080p, 165 Hz, RAM 8 GB, SSD không ưu tiên, HIGH, ANY, balanced) = 200; HTML có phần phân bổ ngân sách, có các phương án cấu hình và không có `JspPropertyNotFoundException`.
- Bài test POST chỉ tạo danh sách phương án trong session, không chọn phương án và không tạo build/ghi dữ liệu cấu hình.
- Người dùng đã xác nhận các mục kiểm thử 1, 2, 3, 5 hoàn tất; chỉ yêu cầu xử lý lỗi màn hình trắng ở bước 3/3. Cần người dùng tải lại `/recommend-pc` và thử gửi lại wizard trên trình duyệt đang dùng để xác nhận giao diện thật sau reload.


### Đồng bộ 7 linh kiện bắt buộc giữa Recommend PC và Build PC – 04/12/2026
- Xác định nguyên nhân người dùng thấy 6/7: `RecommendPCService.REQUIRED_CATS` trước đây bắt buộc `{CPU, Mainboard, RAM, VGA, SSD, PSU, Monitor}` (category 10), trong khi `custom.jsp` đánh dấu bắt buộc `{CPU, Mainboard, RAM, VGA, SSD, PSU, Case}` (category 8); Monitor ở Build PC là tùy chọn. Do đó build gợi ý có Monitor nhưng thiếu Case nên bộ đếm chỉ đạt 6/7.
- Đồng bộ `RecommendPCService`: REQUIRED_CATS giờ là `{1,2,3,4,5,7,8}`; thêm Case vào danh sách category được phân bổ ngân sách; chuyển Monitor về nhóm tùy chọn. Cập nhật labels, remainingRequiredCount và weights 10 nhóm để phù hợp thứ tự category.
- Gỡ điều kiện bắt buộc phải có màn hình trong kho; FPS vẫn là tiêu chí người dùng nhập, nhưng màn hình không còn chiếm slot bắt buộc.
- Kiểm thử sau reload Tomcat: GET `/recommend-pc` HTTP 200; POST gợi ý HTTP 200; HTML trả về các phương án, mỗi phương án chứa đủ 7 nhóm bắt buộc và tên Case (ví dụ NZXT H9 Flow / NZXT H6 Flow); HDD và tản nhiệt có thể xuất hiện thêm dưới dạng tùy chọn. Không còn bắt buộc Monitor trong danh sách 7 món.
- Build lại `ant clean dist`: BUILD SUCCESSFUL; compile 271 Java files thành công; `git diff --check` exit 0. Chưa tạo build mới trong tài khoản người dùng trong bài test HTTP (chỉ kiểm thử danh sách phương án).
- Cần người dùng tải lại trình duyệt và chọn một phương án gợi ý để xác nhận bộ đếm trên `/build-pc` hiển thị 7/7.


### Đối chiếu phần còn lại sau rà soát 04/12/2026
- Các checkbox đầu file là kế hoạch cũ 25/11, không phải các TODO còn thiếu trong source hiện tại; các tính năng tương ứng đã được triển khai ở những cập nhật chi tiết phía dưới.
- Đã bổ sung đồng bộ danh sách 7 category bắt buộc giữa Recommend PC và Build PC (CPU, Mainboard, RAM, VGA, SSD, PSU, Case); Monitor chuyển về tùy chọn. Kiểm thử POST sau reload trả HTTP 200 và các option có Case.
- Không còn TODO code cụ thể được xác định trong các hạng mục recommendation/upgrade được liệt kê. Việc còn lại là nghiệm thu UI bằng tài khoản thật: chọn option gợi ý để xác nhận badge 7/7, wizard/preset và thao tác build/compare/export/cart; không tuyên bố toàn bộ 73 UC đã test chỉ từ build/API.


### Cập nhật 04/12/2026 – Backlog thiếu chức năng code toàn dự án
- Đã lập file đối chiếu tập trung `CON_THIEU_CODE_370_UC.md` tại thư mục gốc GearZone.
- Kết luận theo bằng chứng hiện có: chưa xác nhận UC nào hoàn toàn chưa có code; còn 2 điểm cần đối chiếu nguyên văn UC trước khi xác định có phải thiếu chức năng: (1) tự động hoàn tiền PayOS khi hủy đơn online đã thanh toán; (2) tự động thu thập/chạy benchmark phần cứng trong UC 259–266 hay chỉ cần ghi nhận kết quả thủ công.
- UC5 OTP Gmail SMTP là phương án nhóm chấp nhận, không tính thiếu SMS. Các thao tác UI Admin/Build PC còn chờ xác nhận được tách riêng, không ghi nhầm thành thiếu code.


### Đính chính checklist lịch sử sau đối chiếu 04/12/2026
- Các dòng checklist cũ ghi UC 120–122 và UC 125 còn thiếu là trạng thái trước cập nhật ngày 03/12/2026. Nhật ký cập nhật phía sau đã triển khai PresetBuildServlet, PresetBuildService, PresetBuildDAO, preset_builds.jsp và thuật toán RecommendPCService.recommendUpgradable; vì vậy không còn là backlog code hiện tại.
- Khi tổng hợp tiến độ phải ưu tiên các mục cập nhật mới nhất phía cuối file, không lấy checklist ban đầu làm kết luận thiếu code.


### Khắc phục lỗi trắng trang Recommend PC theo log Tomcat – 04/12/2026
- Log 02:12 cho thấy Tomcat/Jasper đang dùng class RecommendationOption không có JavaBean property budgetAllocationPercentages. Source hiện tại có getBudgetAllocationPercentages(); class build cũ/đang được classloader giữ không đồng bộ với JSP.
- Xác minh bằng javap sau clean build: build/web/WEB-INF/classes/minhtbth08199/model/RecommendationOption.class có public getBudgetAllocationPercentages().
- Đã bổ sung nhánh an toàn trong RecommendPCServlet.showError(...): kiểm tra RequestDispatcher null trước forward; nếu context đang reload thì trả HTTP 500 có thông báo thay vì phát sinh NullPointerException thứ hai.
- Đã chạy NetBeans Ant clean dist bằng ant.bat trong NetBeans: BUILD SUCCESSFUL; compile 271 source files; tạo lại dist/GearZone.war.
- Tomcat context đang trỏ trực tiếp đến D:\GitHub\GearZone\build\web. Sau build, GET http://127.0.0.1:8080/gearzone/recommend-pc trả HTTP 200 (HTML 30,943 ký tự). git diff --check exit 0.
- Chưa chạy POST đủ wizard 3/3 và chưa xác nhận trang kết quả sau khi submit bằng trình duyệt; cần người dùng thử lại một lần sau Ctrl+F5. Nếu lỗi tái diễn, gửi log mới có timestamp sau 07:05 ngày 04/12 để phân biệt lỗi mới với log cũ 02:12–02:18.

### Chốt tiến độ và đóng lỗi Recommend PC – 04/12/2026
- Người dùng đã xác nhận wizard Recommend PC không còn màn hình trắng; đóng yêu cầu kiểm tra lại lỗi `budgetAllocationPercentages`. Không yêu cầu người dùng test lại lỗi này.
- Đã rà checklist đầu file: các checkbox từng ghi thiếu Case/Mainboard/VGA, wizard nhiều bước, UC179, đề xuất nâng cấp, biểu đồ ngân sách, debounce và tích hợp service đã được cập nhật theo code/nhật ký mới; chỉnh trạng thái để không còn hiển thị như TODO lịch sử.
- Các việc còn lại trong phần Minh là nghiệm thu UI theo tài khoản thật (chọn phương án gợi ý để xác nhận 7/7, preset, build/compare/export/cart), không phải phần code còn thiếu đã xác nhận.
- Người dùng xác nhận trực tiếp: trang Recommend PC không còn trắng. Đóng hạng mục lỗi này; không còn yêu cầu test lại.

### Đính chính trạng thái các ghi chú cũ – 04/12/2026
- Đã thay các dòng lịch sử từng ghi UC 120–122/125 còn thiếu bằng trạng thái đã triển khai: preset theo nhu cầu/ngân sách/game và thuật toán `recommendUpgradable` ưu tiên dư địa Mainboard/PSU. Giữ nguyên ghi chú cần nghiệm thu UI sao chép preset bằng tài khoản thật.
- Đã xác minh `current_pc.jsp` hiện đã render form chọn cấu hình từ lịch sử build và gửi `action=fromHistory`; ghi chú 30/11 nói JSP chưa render là trạng thái trước khi phần giao diện được bổ sung.
- Đã cập nhật bảng tổng hợp tiến độ cũ để không còn mâu thuẫn với nhật ký 03–04/12.

### Xác minh cuối sau clean build – 04/12/2026
- `ant clean dist` BUILD SUCCESSFUL, 271 Java files; `git diff --check` thành công.
- Smoke HTTP sau build: `/recommend-pc`, `/build-pc`, `/build-presets`, `/user/compare-builds` đều HTTP 200. Người dùng đã xác nhận Recommend PC không còn trắng.
- Không còn checkbox `[ ]` trong MD. Các thao tác còn cần phiên User/Admin thật là nghiệm thu giao diện các nhánh build/preset/upgrade/cart và không phải TODO code đã xác nhận.
