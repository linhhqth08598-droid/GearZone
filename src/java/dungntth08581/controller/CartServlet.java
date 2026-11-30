package dungntth08581.controller;

import dungntth08581.service.CartService;
import fourSome.model.Users;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Giỏ hàng (bản gọn): xem, đổi số lượng, xóa dòng. Thanh toán (checkout) do Dũng làm tiếp. */
@WebServlet(name = "CartServlet", urlPatterns = {"/cart"})
public class CartServlet extends HttpServlet {

    private final CartService service = new CartService();

    private Users requireLogin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            session.setAttribute("redirectAfterLogin", req.getRequestURI());
            res.sendRedirect(req.getContextPath() + "/auth?action=login");
        }
        return user;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        if (user == null) {
            service.getGuestCartMap(request, request.getSession(), false);
        }
        java.util.List<CartService.CartLine> lines = (user != null)
                ? service.getCart(user.getUserId())
                : service.getGuestCart(request.getSession());
        double total = 0;
        for (CartService.CartLine l : lines) total += l.getLineTotal();
        request.getSession().setAttribute("cartCount", lines.size());
        request.setAttribute("cartLines", lines);
        request.setAttribute("cartTotal", total);
        request.setAttribute("compat", (user != null)
                ? service.checkCompatibility(user.getUserId())
                : service.checkGuestCompatibility(request.getSession()));   // UC 219
        request.getRequestDispatcher("/views/dungntth08581/checkout/cart.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        HttpSession session = request.getSession();
        if ("add".equals(request.getParameter("action"))) {
            try {
                int partId = Integer.parseInt(request.getParameter("partId"));
                String q = request.getParameter("quantity");
                int qty = (q == null || q.isEmpty()) ? 1 : Integer.parseInt(q);
                boolean isBuyNow = "1".equals(request.getParameter("buyNow"));
                if (isBuyNow) {
                    String err = (user != null)
                            ? service.prepareBuyNow(user.getUserId(), partId, qty)
                            : service.prepareGuestBuyNow(partId, qty);
                    if (err == null) {
                        session.setAttribute("buyNowPartId", partId);
                        session.setAttribute("buyNowQty", qty);
                        response.sendRedirect(request.getContextPath() + "/checkout?buyNow=1");
                    } else {
                        session.setAttribute("error", err);
                        String back = request.getHeader("Referer");
                        String target = request.getContextPath() + "/product";
                        if (back != null) {
                            int i = back.indexOf(request.getContextPath() + "/");
                            if (i >= 0 && back.startsWith("http") && !back.contains("/cart")) target = back.substring(i);
                        }
                        response.sendRedirect(target);
                    }
                    return;
                }
                String err = (user != null)
                        ? service.addPart(user.getUserId(), partId, qty)
                        : service.addGuestPart(session, partId, qty);
                if (err == null) {
                    if (user == null) {
                        service.writeGuestCartToCookie(request, response, service.getGuestCartMap(session, false));
                    }
                    int cnt = (user != null) ? service.countLines(user.getUserId()) : service.getGuestCart(session).size();
                    session.setAttribute("cartCount", cnt);
                    session.setAttribute("message", "Đã thêm vào giỏ hàng.");
                } else {
                    session.setAttribute("error", err);
                }
            } catch (NumberFormatException e) {
                session.setAttribute("error", "Dữ liệu không hợp lệ!");
            }
            // Ở lại trang đang xem (danh sách / chi tiết / trang chủ) khi thêm vào giỏ
            String ctx = request.getContextPath();
            String back = request.getHeader("Referer");
            String target = ctx + "/product";
            if (back != null) {
                int i = back.indexOf(ctx + "/");
                if (i >= 0 && back.startsWith("http") && !back.contains("/cart")) target = back.substring(i);
            }
            response.sendRedirect(target);
            return;
        }
        try {
            if ("remove".equals(request.getParameter("action"))) {
                if (user != null) {
                    int cartId = Integer.parseInt(request.getParameter("cartId"));
                    service.remove(user.getUserId(), cartId);
                } else {
                    int partId = Integer.parseInt(request.getParameter("partId"));
                    service.removeGuestPart(session, partId);
                    service.writeGuestCartToCookie(request, response, service.getGuestCartMap(session, false));
                }
                session.setAttribute("message", "Đã xóa khỏi giỏ hàng.");
            } else if ("update".equals(request.getParameter("action"))) {
                int reqQty = Integer.parseInt(request.getParameter("quantity"));
                int itemId = Integer.parseInt(request.getParameter(user != null ? "cartId" : "partId"));
                boolean ok = (user != null)
                        ? service.updateQuantity(user.getUserId(), itemId, reqQty)
                        : service.updateGuestQuantity(session, itemId, reqQty);
                if (user == null && ok) {
                    service.writeGuestCartToCookie(request, response, service.getGuestCartMap(session, false));
                }
                if ("1".equals(request.getParameter("ajax"))) {
                    double total = 0, lineTotal = 0; boolean shortage = false; int available = 0; boolean removed = false;
                    java.util.List<CartService.CartLine> currentLines = (user != null)
                            ? service.getCart(user.getUserId())
                            : service.getGuestCart(session);
                    for (CartService.CartLine l : currentLines) {
                        total += l.getLineTotal();
                        int matchId = (user != null) ? l.getCartId() : l.getPartId();
                        if (matchId == itemId) { lineTotal = l.getLineTotal(); shortage = l.isShortage(); available = l.getAvailable(); }
                    }
                    if (ok && reqQty == 0) {
                        removed = true;
                    }
                    session.setAttribute("cartCount", currentLines.size());
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"success\":" + ok + ",\"removed\":" + removed
                            + ",\"cartCount\":" + currentLines.size() + ",\"lineTotal\":" + (long) lineTotal
                            + ",\"total\":" + (long) total + ",\"shortage\":" + shortage + ",\"available\":" + available + "}");
                    return;
                }
                if (!ok && reqQty < 0) {
                    session.setAttribute("error", "Số lượng không được nhỏ hơn 0!");
                }
            }
        } catch (NumberFormatException e) {
            session.setAttribute("error", "Dữ liệu không hợp lệ!");
        }
        response.sendRedirect(request.getContextPath() + "/cart");
    }
}
