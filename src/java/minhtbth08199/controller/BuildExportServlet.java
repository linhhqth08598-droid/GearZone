package minhtbth08199.controller;

import fourSome.model.PcBuilds;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import minhtbth08199.model.BuildPartItem;
import minhtbth08199.service.BuildPCService;

/** Xuất danh sách cấu hình CSV theo quyền sở hữu build hiện có. */
@WebServlet(name = "BuildExportServlet", urlPatterns = {"/build-export"})
public class BuildExportServlet extends HttpServlet {
    private final BuildPCService service = new BuildPCService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int buildId;
        try {
            buildId = Integer.parseInt(request.getParameter("buildId"));
        } catch (RuntimeException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Mã cấu hình không hợp lệ");
            return;
        }
        PcBuilds build = service.get(buildId);
        if (build == null || !BuildPCServlet.canAccess(request, build)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        List<BuildPartItem> items = service.getSelectedParts(buildId);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=gearzone-build-" + buildId + ".csv");
        try (PrintWriter out = response.getWriter()) {
            out.write('\ufeff');
            out.println("Cấu hình," + csv(build.getBuildName()));
            out.println("Mã linh kiện,Tên linh kiện,Số lượng,Đơn giá,Thành tiền,Tồn khả dụng,Trạng thái tồn kho");
            for (BuildPartItem item : items) {
                long line = Math.round(item.getUnitPrice() * item.getQuantity());
                String stockStatus = item.getAvailableQuantity() >= item.getQuantity() ? "Đủ hàng" : "Thiếu hàng";
                out.println(item.getPartId() + "," + csv(item.getPartName()) + "," + item.getQuantity() + ","
                        + Math.round(item.getUnitPrice()) + "," + line + "," + item.getAvailableQuantity() + "," + csv(stockStatus));
            }
            out.println("Tổng tiền,,,," + Math.round(build.getTotalPrice() == null ? 0 : build.getTotalPrice()) + ",,");
        }
    }

    private String csv(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
