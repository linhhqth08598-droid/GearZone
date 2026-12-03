package minhtbth08199.controller;

import fourSome.model.Users;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import minhtbth08199.service.BuildCompareService;

/** UC 127: so sánh hiệu năng giữa 2-3 cấu hình đã lưu của người dùng. */
@WebServlet(name = "BuildCompareServlet", urlPatterns = {"/user/compare-builds"})
public class BuildCompareServlet extends HttpServlet {

    private final BuildCompareService service = new BuildCompareService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        String ctx = request.getContextPath();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            String url = request.getRequestURI() + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
            session.setAttribute("redirectAfterLogin", url);
            response.sendRedirect(ctx + "/auth?action=login");
            return;
        }

        Set<Integer> ids = new LinkedHashSet<>();
        String[] raw = request.getParameterValues("id");
        if (raw != null) {
            for (String s : raw) {
                try { ids.add(Integer.parseInt(s.trim())); } catch (NumberFormatException ignored) { }
            }
        }
        try {
            request.setAttribute("cmp", service.compare(user.getUserId(), new ArrayList<>(ids)));
        } catch (IllegalArgumentException e) {
            session.setAttribute("error", e.getMessage());
            response.sendRedirect(ctx + "/user/saved-builds");
            return;
        }
        request.getRequestDispatcher("/views/minhtbth08199/user/compare_builds.jsp").forward(request, response);
    }
}
