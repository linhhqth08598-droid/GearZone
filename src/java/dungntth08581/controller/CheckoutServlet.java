package dungntth08581.controller;

import dungntth08581.service.CartService;
import dungntth08581.service.OrderService;
import dungntth08581.service.PaymentService;
import fourSome.util.PayOSUtil;
import dungntth08581.service.PromotionService;
import fourSome.model.ShippingAddresses;
import fourSome.model.Users;
import linhhqth08598.service.UserService;

import java.io.IOException;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Đặt hàng (bản gọn, thanh toán khi nhận hàng): /checkout. Địa chỉ lấy từ ShippingAddresses của Linh (UC 223). */
@WebServlet(name = "CheckoutServlet", urlPatterns = {"/checkout"})
public class CheckoutServlet extends HttpServlet {

    private final CartService cartService = new CartService();
    private final OrderService orderService = new OrderService();
    private final UserService userService = new UserService();
    private final PromotionService promotionService = new PromotionService();
    private final PaymentService paymentService = new PaymentService();

    private Users requireLogin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession();
        Users user = (Users) session.getAttribute("loggedUser");
        if (user == null) {
            session.setAttribute("redirectAfterLogin", req.getRequestURI());
            res.sendRedirect(req.getContextPath() + "/auth?action=login");
        }
        return user;
    }

    private boolean isBuyNowMode(HttpServletRequest request) {
        return "1".equals(request.getParameter("buyNow"));
    }

    private Integer getBuyNowPartId(HttpServletRequest request) {
        if (!isBuyNowMode(request)) return null;
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object v = session.getAttribute("buyNowPartId");
        return (v instanceof Integer && (Integer) v > 0) ? (Integer) v : null;
    }

    private Integer getBuyNowQty(HttpServletRequest request) {
        if (!isBuyNowMode(request)) return null;
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object v = session.getAttribute("buyNowQty");
        return (v instanceof Integer && (Integer) v > 0) ? (Integer) v : null;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        int effectiveUserId = (user != null) ? user.getUserId() : 0;
        boolean buyNow = isBuyNowMode(request);
        Integer bnPartId = getBuyNowPartId(request);
        Integer bnQty = getBuyNowQty(request);
        if (buyNow && (bnPartId == null || bnQty == null)) {
            response.sendRedirect(request.getContextPath() + "/checkout");
            return;
        }
        if ("preview".equals(request.getParameter("action"))) {
            List<PromotionService.Item> customItems = null;
            if (buyNow) {
                customItems = cartService.toPromotionItems(cartService.getBuyNowLines(bnPartId, bnQty));
            } else if (user == null) {
                customItems = cartService.toPromotionItemsFromGuest(request.getSession());
            }
            writePreview(request, response, effectiveUserId, customItems);
            return;
        }
        List<CartService.CartLine> lines = buyNow
                ? cartService.getBuyNowLines(bnPartId, bnQty)
                : ((user != null) ? cartService.getCart(user.getUserId()) : cartService.getGuestCart(request.getSession()));
        if (lines.isEmpty()) {
            request.getSession().setAttribute("error", buyNow ? "Sản phẩm mua ngay không còn khả dụng!" : "Giỏ hàng đang trống!");
            response.sendRedirect(request.getContextPath() + "/cart");
            return;
        }
        double total = 0;
        for (CartService.CartLine l : lines) total += l.getLineTotal();
        request.setAttribute("guestCheckout", user == null);
        request.setAttribute("buyNowMode", buyNow);
        request.setAttribute("cartLines", lines);
        request.setAttribute("cartTotal", total);
        request.setAttribute("addresses", (user != null) ? userService.getUserAddresses(user.getUserId()) : java.util.Collections.emptyList());
        java.util.List<int[]> shipLines = new java.util.ArrayList<>();
        for (CartService.CartLine l : lines) shipLines.add(new int[]{l.getPartId(), l.getQuantity()});
        request.setAttribute("shippingMethods", orderService.getShippingMethods(shipLines));
        request.setAttribute("couponCode", request.getParameter("coupon") == null ? "" : request.getParameter("coupon"));
        request.setAttribute("runningPromotions", promotionService.listPromotions(true));
        request.setAttribute("payosEnabled", PayOSUtil.isConfigured());
        request.setAttribute("maxCodAmount", dungntth08581.service.SettingsService.maxCodAmount());
        request.getRequestDispatcher("/views/dungntth08581/checkout/payment.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        HttpSession session = request.getSession();
        boolean buyNow = isBuyNowMode(request);
        Integer bnPartId = getBuyNowPartId(request);
        Integer bnQty = getBuyNowQty(request);

        ShippingAddresses chosen = null;
        if (user != null) {
            try {
                int addrId = Integer.parseInt(request.getParameter("addressId"));
                for (ShippingAddresses a : userService.getUserAddresses(user.getUserId())) {
                    if (a.getAddressId() != null && a.getAddressId() == addrId) { chosen = a; break; }
                }
            } catch (Exception ignored) { }
        } else {
            String gName = request.getParameter("guestName");
            String gPhone = request.getParameter("guestPhone");
            String gAddress = request.getParameter("guestAddress");
            String gEmail = request.getParameter("guestEmail");
            if (gName != null && !gName.trim().isEmpty()
                    && gPhone != null && !gPhone.trim().isEmpty()
                    && gAddress != null && !gAddress.trim().isEmpty()) {
                chosen = new ShippingAddresses();
                chosen.setRecipientName(gName.trim());
                chosen.setPhone(gPhone.trim());
                chosen.setDetailedAddress(gAddress.trim());
                chosen.setWard("");
                chosen.setProvince("");
                session.setAttribute("guestCheckoutEmail", gEmail == null ? "" : gEmail.trim());
            }
        }
        int methodId = 0;
        try { methodId = Integer.parseInt(request.getParameter("shippingMethodId")); } catch (Exception ignored) { }

        String payMethod = PaymentService.METHOD_PAYOS.equals(request.getParameter("paymentMethod")) ? PaymentService.METHOD_PAYOS : PaymentService.METHOD_COD;
        OrderService.PlaceResult r;
        if (user != null) {
            r = orderService.placeOrder(user.getUserId(), chosen, methodId, request.getParameter("note"), request.getParameter("couponCode"), payMethod, buyNow ? bnPartId : null, buyNow ? bnQty : null);
        } else {
            r = orderService.placeGuestOrder(session, chosen, methodId, request.getParameter("note"), request.getParameter("couponCode"), payMethod, buyNow ? bnPartId : null, buyNow ? bnQty : null);
        }
        if (r.error != null) {
            session.setAttribute("error", r.error);
            String cc = request.getParameter("couponCode");
            String qSep = buyNow ? "?buyNow=1" : "";
            if (cc != null && !cc.trim().isEmpty()) {
                qSep += (qSep.isEmpty() ? "?" : "&") + "coupon=" + java.net.URLEncoder.encode(cc.trim(), java.nio.charset.StandardCharsets.UTF_8);
            }
            response.sendRedirect(request.getContextPath() + "/checkout" + qSep);
            return;
        }
        if (user == null) {
            // Khách vãng lai: nhớ đơn vừa đặt trong phiên để OrderServlet cho xem đúng đơn này (không cần đăng nhập)
            @SuppressWarnings("unchecked")
            java.util.Set<Integer> mine = (session.getAttribute("guestOrderIds") instanceof java.util.Set)
                    ? (java.util.Set<Integer>) session.getAttribute("guestOrderIds") : new java.util.LinkedHashSet<Integer>();
            mine.add(r.orderId);
            session.setAttribute("guestOrderIds", mine);
            // Nhớ đơn trong cookie (có chữ ký) để khách xem lại ở "Lịch sử mua hàng" và tự gộp vào tài khoản khi đăng nhập
            fourSome.util.GuestData.addSignedId(request, response, fourSome.util.GuestData.ORDERS, r.orderId);
        }
        if (buyNow) {
            session.removeAttribute("buyNowPartId");
            session.removeAttribute("buyNowQty");
        } else {
            session.setAttribute("cartCount", 0);
            if (user == null) {
                cartService.writeGuestCartToCookie(request, response, java.util.Collections.emptyMap());
            }
        }
        if (PaymentService.METHOD_PAYOS.equals(payMethod)) {
            int ownerId = (user != null) ? user.getUserId() : r.ownerUserId;
            PaymentService.LinkResult lr = paymentService.createLink(ownerId, r.orderId, PaymentCallbackServlet.baseUrl(request));
            if (lr.url != null) { response.sendRedirect(lr.url); return; }
            session.setAttribute("error", "Đơn " + r.orderCode + " đã được tạo nhưng chưa mở được trang thanh toán: " + lr.error + " Bạn có thể bấm \"Thanh toán lại\" bên dưới.");
            response.sendRedirect(request.getContextPath() + "/order?id=" + r.orderId);
            return;
        }
        if (r.needOtp && r.demoOtp != null) {
            session.setAttribute("demoOtp_" + r.orderId, r.demoOtp);   // OTP_DEMO_MODE: hiện mã trên trang đơn (chưa có cổng SMS)
        }
        session.setAttribute("message", "Đặt hàng thành công! Mã đơn: " + r.orderCode);
        response.sendRedirect(request.getContextPath() + "/order?id=" + r.orderId);
    }

    /** AJAX: /checkout?action=preview&code=..&shippingMethodId=.. -> JSON giảm giá để cập nhật tổng tiền (UC 224-226). Chỉ để hiển thị, đặt hàng vẫn tính lại ở server. */
    private void writePreview(HttpServletRequest request, HttpServletResponse response, int userId, List<PromotionService.Item> customItems) throws IOException {
        double fee = 0;
        try {
            int mid = Integer.parseInt(request.getParameter("shippingMethodId"));
            java.util.List<int[]> shipLines = new java.util.ArrayList<>();
            if (customItems != null) {
                for (PromotionService.Item it : customItems) shipLines.add(new int[]{it.partId, it.qty});
            } else {
                for (CartService.CartLine l : cartService.getCart(userId)) shipLines.add(new int[]{l.getPartId(), l.getQuantity()});
            }
            for (OrderService.ShippingMethod m : orderService.getShippingMethods(shipLines)) if (m.getId() == mid) fee = m.getFee();
        } catch (Exception ignored) { }
        PromotionService.Result r = (customItems != null)
                ? promotionService.previewItems(customItems, request.getParameter("code"), fee, userId)
                : promotionService.preview(userId, request.getParameter("code"), fee);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String err = r.getError() == null ? "null" : "\"" + r.getError().replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        response.getWriter().write("{\"subtotal\":" + r.getSubtotal().toPlainString() + ",\"promo\":" + r.getPromoDiscount().add(r.getComboDiscount()).toPlainString()
                + ",\"coupon\":" + r.getCouponDiscount().toPlainString() + ",\"shipDiscount\":" + r.getShippingDiscount().toPlainString()
                + ",\"fee\":" + (long) fee + ",\"error\":" + err + ",\"lines\":" + linesJson(r) + "}");
    }

    private static String q(String v) { return "\"" + (v == null ? "" : v.replace("\\", "\\\\").replace("\"", "\\\"")) + "\""; }

    /** Chi tiết từng khoản giảm: [{"k":"Combo","n":"tên","a":123}, ...] */
    private static String linesJson(PromotionService.Result r) {
        StringBuilder sb = new StringBuilder("[");
        for (String[] l : r.getLines()) {
            if (sb.length() > 1) sb.append(",");
            sb.append("{\"k\":").append(q(l[0])).append(",\"n\":").append(q(l[1])).append(",\"a\":").append(l[2]).append("}");
        }
        return sb.append("]").toString();
    }
}