package minhtbth08199.controller;

import fourSome.model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import minhtbth08199.dao.UserRequirementsDAO;
import minhtbth08199.service.RecommendPCService;
import minhtbth08199.service.BuildPCService;
import fourSome.model.PcBuilds;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;
import fourSome.model.Games;
import khanhnb08894.service.GameService;
import minhtbth08199.dao.UserRequirementGamesDAO;
import minhtbth08199.model.RecommendationOption;

@WebServlet("/recommend-pc")
public class RecommendPCServlet extends HttpServlet {
    private final UserRequirementsDAO dao = new UserRequirementsDAO();
    private final RecommendPCService recommend = new RecommendPCService();
    private final BuildPCService buildService = new BuildPCService();
    private final GameService gameService = new GameService();
    private final UserRequirementGamesDAO requirementGames = new UserRequirementGamesDAO();

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        setOptions(request);
        Object flashError = request.getSession().getAttribute("recommendError");
        if (flashError != null) { request.setAttribute("error", flashError); request.getSession().removeAttribute("recommendError"); }
        request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp").forward(request, response);
    }

    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        setOptions(request);
        if ("chooseOption".equals(request.getParameter("action"))) {
            chooseRecommendation(request, response);
            return;
        }
        boolean preset = "true".equals(request.getParameter("preset"));
        try {
            double budget = parseBudget(request.getParameter("budget"));
            if (!Double.isFinite(budget) || budget < 3_000_000 || budget > 500_000_000) throw new IllegalArgumentException("Ngân sách phải từ 3 triệu đến 500 triệu đồng.");
            if (preset && budget != 15_000_000 && budget != 20_000_000
                    && budget != 25_000_000 && budget != 30_000_000) {
                throw new IllegalArgumentException("Gợi ý nhanh theo game chỉ hỗ trợ mức 15, 20, 25 hoặc 30 triệu đồng.");
            }
            String gameValue = request.getParameter("gameProfile");
            List<Integer> selectedGameIds = selectedGameIds(request, preset, gameValue);
            String game = preset ? normalizeGameChoice(gameValue) : firstSelectedGameProfile(request);
            if (preset && (game == null || game.isBlank())) {
                throw new IllegalArgumentException("Vui lòng chọn game hợp lệ từ danh sách.");
            }
            String resolution = allowed(request.getParameter("resolution") == null && preset ? "1080p" : request.getParameter("resolution"), "1080p", "1440p", "2K", "4K");
            List<Integer> refreshRates = recommend.availableMonitorRefreshRates();
            List<Integer> ramSizes = recommend.availableRamSizes();
            String fpsValue = request.getParameter("fps");
            if (preset) fpsValue = availableOrPreferred(refreshRates, fpsValue, 144, "màn hình");
            String fps = allowedNumber(fpsValue, refreshRates);
            String purpose = allowed(request.getParameter("purpose"), "gaming", "design", "office", "streaming", "video");
            String ramValue = request.getParameter("ram");
            if (preset) ramValue = availableOrPreferred(ramSizes, ramValue, 16, "RAM");
            int ram = Integer.parseInt(allowedNumber(ramValue, ramSizes));
            String priority = allowed(request.getParameter("priority"), "balanced", "gpu", "cpu", "cost");
            String graphicsPreset = allowedOrDefault(request.getParameter("graphicsPreset"), "HIGH", "LOW", "MEDIUM", "HIGH", "ULTRA");
            String designStyle = allowedOrDefault(request.getParameter("designStyle"), "ANY", "ANY", "MINIMAL", "BLACK", "WHITE", "RGB");
            List<Integer> storageOptions = new ArrayList<>(recommend.availableSsdCapacities());
            storageOptions.add(0, 0);
            String storageValue = request.getParameter("storageGb");
            if (preset && (storageValue == null || storageValue.isBlank())) storageValue = "0";
            int storageGb = Integer.parseInt(allowedNumber(storageValue, storageOptions));

            Users user = (Users) request.getSession().getAttribute("loggedUser");
            boolean wantsRgb = "true".equals(request.getParameter("rgb"));
            if (!preset) {
                List<RecommendationOption> options = new ArrayList<>();
                Set<String> seen = new HashSet<>();
                List<String> variantOrder = new ArrayList<>();
                variantOrder.add(priority);
                for (String candidate : List.of("balanced", "cpu", "gpu", "cost")) {
                    if (!variantOrder.contains(candidate)) variantOrder.add(candidate);
                }
                for (String variant : variantOrder) {
                    try {
                        var parts = recommend.recommend(budget, purpose, variant, game, ram, Integer.parseInt(fps),
                                selectedGameIds, resolution, graphicsPreset, storageGb, wantsRgb, designStyle);
                        String signature = parts.stream().map(p -> Integer.toString(p.getPartId())).sorted().reduce((a, b) -> a + "," + b).orElse("");
                        if (seen.add(signature)) {
                            double total = parts.stream().mapToDouble(recommend::price).sum();
                            options.add(new RecommendationOption(variant, priorityLabel(variant), parts, budget, purpose,
                                    game, ram, Integer.parseInt(fps), selectedGameIds, resolution, graphicsPreset,
                                    storageGb, wantsRgb, designStyle, total));
                        }
                    } catch (IllegalArgumentException unavailableVariant) {
                        // A variant may not fit the stock/budget; keep the other complete options.
                    }
                    if (options.size() == 3) break;
                }
                if (options.isEmpty()) throw new IllegalArgumentException("Kho và ngân sách hiện tại chưa ghép được phương án phù hợp.");
                request.getSession().setAttribute("pendingRecommendationOptions", options);
                request.setAttribute("recommendationOptions", options);
                request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp").forward(request, response);
                return;
            }
            // Quick game preset intentionally keeps its one-click flow.
            var suggestedParts = recommend.recommend(budget, purpose, priority, game, ram, Integer.parseInt(fps),
                    selectedGameIds, resolution, graphicsPreset, storageGb, wantsRgb, designStyle);
            RecommendationOption option = new RecommendationOption(priority, priorityLabel(priority), suggestedParts,
                    budget, purpose, game, ram, Integer.parseInt(fps), selectedGameIds, resolution,
                    graphicsPreset, storageGb, wantsRgb, designStyle,
                    suggestedParts.stream().mapToDouble(recommend::price).sum());
            PcBuilds build = createChosenBuild(request, option);

            String quickBuildSelection = preset
                    ? "&gameBudget=" + java.net.URLEncoder.encode(Long.toString((long) budget), java.nio.charset.StandardCharsets.UTF_8)
                        + "&gameProfile=" + java.net.URLEncoder.encode(gameValue, java.nio.charset.StandardCharsets.UTF_8) + "#game-builder"
                    : "";
            response.sendRedirect(request.getContextPath() + "/build-pc?buildId=" + build.getBuildId() + quickBuildSelection);
            return;
        } catch (IllegalArgumentException ex) {
            showError(request, response, preset, ex.getMessage());
        } catch (RuntimeException ex) {
            showError(request, response, preset, "Chưa tạo được cấu hình. Vui lòng kiểm tra kho linh kiện và thử lại.");
        }
    }

    @SuppressWarnings("unchecked")
    private void chooseRecommendation(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession();
        Object pending = session.getAttribute("pendingRecommendationOptions");
        int index;
        try { index = Integer.parseInt(request.getParameter("optionIndex")); }
        catch (RuntimeException e) { response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Phương án không hợp lệ"); return; }
        if (!(pending instanceof List<?> list) || index < 0 || index >= list.size()
                || !(list.get(index) instanceof RecommendationOption option)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Phương án gợi ý đã hết hạn. Hãy gửi lại nhu cầu.");
            return;
        }
        try {
            PcBuilds build = createChosenBuild(request, option);
            session.removeAttribute("pendingRecommendationOptions");
            response.sendRedirect(request.getContextPath() + "/build-pc?buildId=" + build.getBuildId());
        } catch (IllegalArgumentException e) {
            session.setAttribute("recommendError", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/recommend-pc");
        } catch (RuntimeException e) {
            session.setAttribute("recommendError", "Kho đã thay đổi hoặc không thể tạo build. Hãy tạo lại gợi ý.");
            response.sendRedirect(request.getContextPath() + "/recommend-pc");
        }
    }

    private PcBuilds createChosenBuild(HttpServletRequest request, RecommendationOption option) {
        Users user = (Users) request.getSession().getAttribute("loggedUser");
        for (var part : option.getParts()) {
            if (!buildService.isAvailablePart(part.getPartId()))
                throw new IllegalArgumentException("Linh kiện " + part.getPartName() + " vừa hết hàng. Vui lòng tạo lại gợi ý.");
        }
        int requirementId = dao.create(user == null ? null : user.getUserId());
        Integer profileId = dao.findActiveProfileId(option.getPurpose());
        if (profileId != null) dao.updateField(requirementId, "profile_id", profileId);
        dao.updateField(requirementId, "budget", option.getBudget());
        dao.updateField(requirementId, "target_resolution", option.getResolution());
        dao.updateField(requirementId, "target_fps", Integer.toString(option.getRefreshRateHz()));
        dao.updateField(requirementId, "desired_ram_gb", option.getRamGb());
        dao.updateField(requirementId, "desired_storage_gb", option.getStorageGb());
        dao.updateField(requirementId, "graphics_preset", option.getGraphicsPreset());
        dao.updateField(requirementId, "design_style", option.getDesignStyle());
        dao.updateField(requirementId, "wants_rgb", option.isWantsRgb());
        dao.updateField(requirementId, "optimize_cost", "cost".equals(option.getPriority()));
        dao.updateField(requirementId, "cpu_priority", "cpu".equals(option.getPriority()) ? 5 : "gpu".equals(option.getPriority()) ? 2 : 3);
        dao.updateField(requirementId, "gpu_priority", "gpu".equals(option.getPriority()) ? 5 : "cpu".equals(option.getPriority()) ? 2 : 3);
        dao.complete(requirementId, ("general".equals(option.getGame()) ? "Nhu cầu: " + option.getPurpose() : "Game: " + option.getGame())
                + "; " + option.getResolution() + " ở " + option.getRefreshRateHz() + " Hz; đồ họa "
                + option.getGraphicsPreset() + "; ưu tiên " + option.getPriority() + ".");
        requirementGames.replaceGames(requirementId, option.getGameIds());

        String label = "general".equals(option.getGame()) ? purposeLabel(option.getPurpose()) : gameDisplayLabel(option.getGame());
        PcBuilds build = buildService.create(user == null ? null : user.getUserId(),
                "Build " + label + " - " + (int) (option.getBudget() / 1_000_000) + " triệu · " + option.getLabel(), option.getBudget());
        for (var part : option.getParts()) buildService.setPart(build.getBuildId(), part.getPartId(), 1);
        if (user == null) {
            @SuppressWarnings("unchecked") Set<Integer> guestIds = (Set<Integer>) request.getSession().getAttribute("guestBuildIds");
            if (guestIds == null) { guestIds = new LinkedHashSet<>(); request.getSession().setAttribute("guestBuildIds", guestIds); }
            guestIds.add(build.getBuildId());
        }
        return build;
    }

    private String priorityLabel(String priority) {
        return switch (priority) { case "cpu" -> "Ưu tiên CPU"; case "gpu" -> "Ưu tiên đồ họa"; case "cost" -> "Tối ưu chi phí"; default -> "Cân bằng"; };
    }

    private void showError(HttpServletRequest request, HttpServletResponse response, boolean preset, String message) throws ServletException, IOException {
        if (preset) {
            request.getSession().setAttribute("gameBuildError", message);
            String budget = request.getParameter("budget");
            String game = request.getParameter("gameProfile");
            String selection = (budget == null ? "" : "?gameBudget=" + java.net.URLEncoder.encode(budget, java.nio.charset.StandardCharsets.UTF_8))
                    + (game == null ? "" : (budget == null ? "?" : "&") + "gameProfile=" + java.net.URLEncoder.encode(game, java.nio.charset.StandardCharsets.UTF_8));
            response.sendRedirect(request.getContextPath() + "/build-pc" + selection + "#game-builder");
        } else {
            request.setAttribute("error", message);
            jakarta.servlet.RequestDispatcher dispatcher = request.getRequestDispatcher("/views/minhtbth08199/buildpc/recommend.jsp");
            if (dispatcher == null) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Application is reloading. Please refresh the page and try again.");
                return;
            }
            dispatcher.forward(request, response);
        }
    }

    private double parseBudget(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập ngân sách hợp lệ.");
        }
        String cleaned = raw.trim().replaceAll("[\\s.,_₫đĐ]", "");
        return Double.parseDouble(cleaned);
    }

    private String normalizeGameChoice(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Một lựa chọn không hợp lệ. Vui lòng kiểm tra lại biểu mẫu.");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Một lựa chọn không hợp lệ. Vui lòng kiểm tra lại biểu mẫu.");
        }
        String lower = trimmed.toLowerCase(java.util.Locale.ROOT);
        if ("valorant".equals(lower)) {
            return "valorant";
        }
        if ("lol".equals(lower) || "liên minh huyền thoại".equals(lower)
                || "lien minh huyen thoai".equals(lower) || "league of legends".equals(lower)) {
            return "lol";
        }
        if ("cs2".equals(lower) || "counter-strike 2".equals(lower) || "counter strike 2".equals(lower)) {
            return "cs2";
        }
        if ("minecraft".equals(lower)) return "minecraft";
        if ("pubg".equals(lower) || "pubg: battlegrounds".equals(lower) || "pubg battlegrounds".equals(lower)) return "pubg";
        return trimmed;
    }

    private String gameDisplayLabel(String game) {
        if (game == null || game.isBlank()) {
            return "Gaming";
        }
        return switch (game.toLowerCase(java.util.Locale.ROOT)) {
            case "valorant" -> "Valorant";
            case "lol" -> "Liên Minh Huyền Thoại";
            case "cs2" -> "Counter-Strike 2";
            case "minecraft" -> "Minecraft";
            case "pubg" -> "PUBG: Battlegrounds";
            default -> game;
        };
    }

    private String purposeLabel(String purpose) {
        return switch (purpose) { case "gaming" -> "Gaming"; case "design" -> "Đồ họa"; case "office" -> "Văn phòng"; case "streaming" -> "Livestream"; default -> "Dựng video"; };
    }

    private String allowed(String value, String... choices) {
        if (value != null) for (String choice : choices) if (choice.equals(value)) return value;
        throw new IllegalArgumentException("Một lựa chọn không hợp lệ. Vui lòng kiểm tra lại biểu mẫu.");
    }

    private String allowedNumber(String value, List<Integer> choices) {
        if (value != null) for (Integer choice : choices) if (choice.toString().equals(value)) return value;
        throw new IllegalArgumentException("Mức Hz, dung lượng RAM hoặc SSD không còn phù hợp với danh sách hiện tại. Vui lòng chọn lại.");
    }

    private String allowedOrDefault(String value, String fallback, String... choices) {
        if (value == null || value.isBlank()) return fallback;
        return allowed(value, choices);
    }

    private List<Integer> selectedGameIds(HttpServletRequest request, boolean preset, String presetName) {
        List<Games> active = gameService.getActiveGames();
        Set<Integer> activeIds = new HashSet<>();
        for (Games item : active) activeIds.add(item.getGameId());
        List<Integer> ids = new ArrayList<>();
        if (preset) {
            String normalized = normalizeGameChoice(presetName);
            for (Games item : active) {
                if (normalizeGameChoice(item.getGameName()).equals(normalized)) {
                    ids.add(item.getGameId());
                    break;
                }
            }
            return ids;
        }
        String[] values = request.getParameterValues("gameProfiles");
        if (values == null) return ids;
        if (values.length > 5) throw new IllegalArgumentException("Chỉ chọn tối đa 5 game để gợi ý.");
        for (String value : values) {
            if (value == null || value.isBlank()) continue;
            String profile = normalizeGameChoice(value);
            for (Games item : active) {
                if (normalizeGameChoice(item.getGameName()).equals(profile) && activeIds.contains(item.getGameId())) {
                    if (!ids.contains(item.getGameId())) ids.add(item.getGameId());
                    break;
                }
            }
        }
        return ids;
    }

    private String firstSelectedGameProfile(HttpServletRequest request) {
        String[] values = request.getParameterValues("gameProfiles");
        if (values == null || values.length == 0) return "general";
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return normalizeGameChoice(value);
            }
        }
        return "general";
    }

    private String gameName(int gameId) {
        for (Games item : gameService.getActiveGames()) if (item.getGameId() == gameId) return item.getGameName();
        return "general";
    }

    private String preferredOption(List<Integer> options, int preferred) {
        if (options.contains(preferred)) return Integer.toString(preferred);
        if (options.isEmpty()) throw new IllegalArgumentException("Kho chưa có RAM hoặc màn hình phù hợp để gợi ý.");
        return Integer.toString(options.get(0));
    }

    private String availableOrPreferred(List<Integer> options, String requested, int preferred, String label) {
        if (options.isEmpty()) throw new IllegalArgumentException("Kho chưa có " + label + " phù hợp đang còn hàng.");
        if (requested != null) {
            try {
                int value = Integer.parseInt(requested);
                if (options.contains(value)) return Integer.toString(value);
            } catch (NumberFormatException ignored) {
                // Quick builds derive these values from current stock when the posted choice is stale or malformed.
            }
        }
        return preferredOption(options, preferred);
    }

    private void setOptions(HttpServletRequest request) {
        request.setAttribute("fpsOptions", recommend.availableMonitorRefreshRates());
        request.setAttribute("ramOptions", recommend.availableRamSizes());
        request.setAttribute("ssdStorageOptions", recommend.availableSsdCapacities());
        request.setAttribute("games", gameService.getActiveGames());
    }
}
