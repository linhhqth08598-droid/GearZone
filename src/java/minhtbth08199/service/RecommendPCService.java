package minhtbth08199.service;

import fourSome.model.BudgetTierRules;
import fourSome.model.Parts;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import linhhqth08598.service.BudgetTierService;
import minhtbth08199.dao.BuildPartsDAO;

/** Lập cấu hình mẫu theo ngân sách, ưu tiên linh kiện còn hàng và điểm hiệu năng. */
public class RecommendPCService {
    private final BuildPartsDAO catalog = new BuildPartsDAO();
    private final BudgetTierService budgetTierService = new BudgetTierService();
    // Keep the recommendation aligned with Build PC: Case is required; HDD, cooler, monitor and peripherals are optional.
    // Pick RAM before the motherboard so the selected board can match its DDR generation.
    private static final int[] CATEGORIES = {3, 1, 2, 4, 5, 6, 7, 8, 9, 10};
    // Must match Build PC's seven required slots: CPU, Mainboard, RAM, VGA, SSD, PSU and Case.
    private static final int[] REQUIRED_CATS = {1, 2, 3, 4, 5, 7, 8};
    private static final String[] REQUIRED_LABELS = {"CPU", "Mainboard", "RAM", "Card đồ họa", "SSD", "Nguồn", "Vỏ máy (Case)"};

    public List<Integer> availableRamSizes() {
        return catalog.findAvailableRamCapacities();
    }

    public List<Integer> availableMonitorRefreshRates() {
        return catalog.findAvailableMonitorRefreshRates();
    }

    public List<Integer> availableSsdCapacities() {
        return catalog.findAvailableSsdCapacities();
    }

    public List<Parts> findReplacementCandidates(int categoryId, int excludePartId, String mode,
                                                 Double maxPrice, Integer minPerfScore, int limit) {
        if (categoryId < 1 || categoryId > 11) {
            return List.of();
        }
        String cleanMode = mode == null ? "BALANCED" : mode.trim().toUpperCase(java.util.Locale.ROOT);
        String orderBy = switch (cleanMode) {
            case "LOWER_COST", "SAVING", "EQUAL_PERF_CHEAPER" ->
                "COALESCE(p.sale_price, p.base_price) ASC, COALESCE(p.gaming_performance_score, 0) DESC";
            case "HIGHER_PERF", "UPGRADE_SPARE" ->
                "COALESCE(p.gaming_performance_score, 0) DESC, COALESCE(p.sale_price, p.base_price) ASC";
            default ->
                "COALESCE(p.gaming_performance_score, 0) DESC, COALESCE(p.sale_price, p.base_price) ASC";
        };

        StringBuilder sql = new StringBuilder(
                "SELECT TOP (?) p.* FROM parts p "
                + "JOIN categories c ON c.category_id = p.category_id "
                + "JOIN inventory i ON i.part_id = p.part_id "
                + "WHERE p.category_id = ? AND p.part_id <> ? "
                + "AND c.status = 'ACTIVE' AND p.status = 'ACTIVE' AND i.status = 'ACTIVE' "
                + "AND (i.stock_quantity - i.reserved_quantity) > 0 ");
        if (maxPrice != null && Double.isFinite(maxPrice) && maxPrice > 0) {
            sql.append("AND COALESCE(p.sale_price, p.base_price) <= ? ");
        }
        if (minPerfScore != null && minPerfScore > 0) {
            sql.append("AND COALESCE(p.gaming_performance_score, 0) >= ? ");
        }
        sql.append("ORDER BY ").append(orderBy);

        List<Parts> out = new ArrayList<>();
        try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
             java.sql.PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setInt(idx++, Math.max(1, Math.min(limit, 20)));
            ps.setInt(idx++, categoryId);
            ps.setInt(idx++, excludePartId);
            if (maxPrice != null && Double.isFinite(maxPrice) && maxPrice > 0) {
                ps.setDouble(idx++, maxPrice);
            }
            if (minPerfScore != null && minPerfScore > 0) {
                ps.setInt(idx++, minPerfScore);
            }
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Parts p = new Parts();
                    p.setPartId(rs.getInt("part_id"));
                    p.setCategoryId(rs.getInt("category_id"));
                    p.setPartName(rs.getString("part_name"));
                    p.setBasePrice(rs.getDouble("base_price"));
                    double sale = rs.getDouble("sale_price");
                    p.setSalePrice(rs.wasNull() ? null : sale);
                    p.setIsRgb(rs.getBoolean("is_rgb"));
                    p.setGamingPerformanceScore(rs.getInt("gaming_performance_score"));
                    p.setStatus(rs.getString("status"));
                    out.add(p);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }

    public double calculateReplacementSavings(Parts currentPart, Parts replacementPart) {
        if (currentPart == null || replacementPart == null) {
            return 0.0;
        }
        return price(currentPart) - price(replacementPart);
    }

    public double calculateTotalWithAssembly(double buildTotalPrice, String assemblyMode) {
        double base = Math.max(0.0, buildTotalPrice);
        if ("AT_STORE".equalsIgnoreCase(assemblyMode)) {
            return base + dungntth08581.service.AssemblyService.feeOf(dungntth08581.service.AssemblyService.AT_STORE);
        }
        if ("DELIVER_ASSEMBLED".equalsIgnoreCase(assemblyMode)) {
            return base + dungntth08581.service.AssemblyService.feeOf(dungntth08581.service.AssemblyService.DELIVER);
        }
        return base;
    }

    public double calculateTotalAfterPromotions(int userId, String couponCode, double shippingFee) {
        dungntth08581.service.PromotionService promoService = new dungntth08581.service.PromotionService();
        dungntth08581.service.PromotionService.Result res = promoService.preview(userId, couponCode, Math.max(0.0, shippingFee));
        double goodsAfterPromo = res.getSubtotal().subtract(res.getGoodsDiscount()).max(java.math.BigDecimal.ZERO).doubleValue();
        double effectiveShipping = Math.max(0.0, shippingFee) - res.getShippingDiscount().max(java.math.BigDecimal.ZERO).doubleValue();
        return Math.max(0.0, goodsAfterPromo) + Math.max(0.0, effectiveShipping);
    }

    public List<Parts> recommend(double budget, String purpose, String priority, String game, int ramGb, int fps) {
        return recommend(budget, purpose, priority, game, ramGb, fps, List.of(), "1080p", "HIGH", 0, false, "ANY");
    }

    public List<Parts> recommend(double budget, String purpose, String priority, String game, int ramGb, int fps,
                                 List<Integer> gameIds, String resolution, String graphicsPreset, int storageGb,
                                 boolean wantsRgb, String designStyle) {
        if (budget < 3_000_000) throw new IllegalArgumentException("Ngân sách quá thấp để đề xuất cấu hình.");
        double[] weights = resolveWeights(budget, purpose, priority, game);
        if (ramGb < 1 || ramGb > 256) throw new IllegalArgumentException("Dung lượng RAM hỗ trợ tối đa 256 GB.");
        Map<Integer, Integer> ramCapacityByPart = catalog.findAvailableRamCapacitiesByPartId();
        Map<Integer, Integer> refreshRateByPart = catalog.findAvailableMonitorRefreshRatesByPartId();
        Map<Integer, Integer> ssdCapacityByPart = catalog.findAvailableSsdCapacitiesByPartId();
        Map<Integer, Integer> benchmarkByVga = catalog.findAverageFpsByVga(gameIds, resolution, graphicsPreset);
        int[] required = REQUIRED_CATS;
        String[] labels = REQUIRED_LABELS;
        Map<Integer, List<Parts>> candidatesByCat = new HashMap<>();
        Map<Integer, Double> minPriceByCat = new HashMap<>();
        for (int req : required) {
            List<Parts> list = catalog.findAvailable(req, "", 5000);
            if (req == 5 && storageGb > 0) list.removeIf(part -> ssdCapacityByPart.getOrDefault(part.getPartId(), 0) < storageGb);
            if (req == 4) {
                for (Parts part : list) {
                    Integer benchmark = benchmarkByVga.get(part.getPartId());
                    if (benchmark != null && benchmark > 0) part.setGamingPerformanceScore(benchmark);
                }
            }
            for (Parts part : list) {
                int preferenceBoost = wantsRgb && Boolean.TRUE.equals(part.getIsRgb()) ? 1 : 0;
                if (matchesDesignStyle(part.getPartName(), designStyle)) preferenceBoost++;
                if (preferenceBoost > 0) part.setGamingPerformanceScore(
                        (part.getGamingPerformanceScore() == null ? 0 : part.getGamingPerformanceScore()) + preferenceBoost);
            }
            candidatesByCat.put(req, list);
            minPriceByCat.put(req, minimumPrice(list, req, ramGb, fps, ramCapacityByPart, refreshRateByPart));
        }
        double ramReserve = minPriceByCat.get(3);
        if (!Double.isFinite(ramReserve)) throw new IllegalArgumentException("Không còn RAM " + ramGb + " GB trong kho.");
        double totalMinRequired = 0;
        for (int req : required) {
            double mp = minPriceByCat.get(req);
            if (!Double.isFinite(mp)) {
                throw new IllegalArgumentException("Kho hiện tại chưa đủ linh kiện còn hàng cho nhóm bắt buộc: " + labels[indexOfRequired(required, req)] + ".");
            }
            totalMinRequired += mp;
        }
        if (totalMinRequired > budget) {
            throw new IllegalArgumentException("Ngân sách hiện tại chưa đủ để ghép đủ 7/7 linh kiện bắt buộc (tối thiểu cần khoảng " + formatVnd(totalMinRequired) + ").");
        }
        return assembleBuild(budget, weights, priority, ramGb, fps, required, labels,
                candidatesByCat, minPriceByCat, ramCapacityByPart, refreshRateByPart);
    }

    private List<Parts> assembleBuild(double budget, double[] weights, String priority, int ramGb, int fps,
                                      int[] required, String[] labels,
                                      Map<Integer, List<Parts>> candidatesByCat,
                                      Map<Integer, Double> minPriceByCat,
                                      Map<Integer, Integer> ramCapacityByPart,
                                      Map<Integer, Integer> refreshRateByPart) {
        List<Parts> picked = new ArrayList<>();
        Map<Integer, Parts> byCategory = new HashMap<>();
        double used = 0;
        double carryOver = 0;
        for (int index=0; index<CATEGORIES.length; index++) {
            int cat = CATEGORIES[index];
            // Cost mode keeps only the seven mandatory slots; optional parts must not inflate the total.
            if ("cost".equals(priority) && !isRequiredCategory(cat)) continue;
            List<Parts> candidates = candidatesByCat.getOrDefault(cat, catalog.findAvailable(cat, "", 5000));
            double baseCap = budget * weights[index];
            double cap = (cat == 3) ? budget : (baseCap + carryOver);
            double reservedForLaterRequired = sumRemainingMinRequired(required, minPriceByCat, byCategory, cat);
            double availableForPart = budget - used - reservedForLaterRequired;
            Parts choice = null;
            for (Parts p : candidates) {
                double price = price(p);
                if (!matchesRequestedSpecs(cat, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                if (!fitsCompatibility(cat, p, byCategory)) continue;
                if (price <= Math.min(cap, availableForPart) && betterChoice(cat, p, choice, budget, priority)) choice=p;
            }
            // Keep the selected RAM capacity and requested display refresh rate even in fallback.
            if (choice == null) for (Parts p : candidates) {
                double price = price(p);
                if (!matchesRequestedSpecs(cat, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                if (!fitsCompatibility(cat, p, byCategory)) continue;
                if (price <= availableForPart && betterChoice(cat, p, choice, budget, priority)) choice=p;
            }
            if (choice != null && price(choice) <= budget-used) {
                double chosenPrice = price(choice);
                picked.add(choice);
                byCategory.put(cat, choice);
                used += chosenPrice;
                if (cat != 3) {
                    carryOver = Math.max(0, cap - chosenPrice);
                }
            } else if (cat != 3) {
                carryOver += baseCap;
            }
        }
        used = ensureAllRequiredPicked(picked, byCategory, required, candidatesByCat, budget, used, priority,
                ramGb, fps, ramCapacityByPart, refreshRateByPart);
        upgradeWithRemainingBudget(picked, byCategory, required, candidatesByCat, budget, used,
                priority, ramGb, fps, ramCapacityByPart, refreshRateByPart);
        used = ensureAllRequiredPicked(picked, byCategory, required, candidatesByCat, budget,
                totalPickedPrice(picked), priority, ramGb, fps, ramCapacityByPart, refreshRateByPart);
        fitPsuToSelectedLoad(picked, byCategory, candidatesByCat, budget);
        enforceBudgetLimit(picked, byCategory, required, candidatesByCat, budget,
                ramGb, fps, ramCapacityByPart, refreshRateByPart);
        used = totalPickedPrice(picked);
        logBuildDiagnostic(budget, used, byCategory, required, labels);
        if (picked.isEmpty()) throw new IllegalStateException("Không tìm thấy linh kiện còn hàng phù hợp ngân sách này.");
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < required.length; i++) if (!byCategory.containsKey(required[i])) missing.add(labels[i]);
        if (!missing.isEmpty()) throw new IllegalArgumentException("Ngân sách hoặc tồn kho hiện tại chưa đủ để tạo build đầy đủ. Chưa chọn được: " + String.join(", ", missing) + ". Hãy thử mức ngân sách cao hơn.");
        if (totalPickedPrice(picked) > budget + 0.01) {
            throw new IllegalArgumentException("Tổng cấu hình (" + formatVnd(totalPickedPrice(picked)) + ") vượt quá ngân sách (" + formatVnd(budget) + ").");
        }
        return picked;
    }

    private void enforceBudgetLimit(List<Parts> picked, Map<Integer, Parts> byCategory,
                                    int[] required, Map<Integer, List<Parts>> candidatesByCat,
                                    double budget, int ramGb, int fps,
                                    Map<Integer, Integer> ramCapacityByPart,
                                    Map<Integer, Integer> refreshRateByPart) {
        for (int guard = 0; guard < 32 && totalPickedPrice(picked) > budget + 0.01; guard++) {
            boolean changed = false;
            int[] downgradeOrder = {4, 1, 2, 5, 7, 10, 3, 9, 6};
            for (int cat : downgradeOrder) {
                Parts current = byCategory.get(cat);
                if (current == null) continue;
                double curPrice = price(current);
                double needReduction = totalPickedPrice(picked) - budget;
                List<Parts> candidates = candidatesByCat.getOrDefault(cat, catalog.findAvailable(cat, "", 5000));
                Parts cheaper = null;
                for (Parts p : candidates) {
                    double pPrice = price(p);
                    if (pPrice >= curPrice) continue;
                    if (!matchesRequestedSpecs(cat, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                    Map<Integer, Parts> trial = new HashMap<>(byCategory);
                    trial.put(cat, p);
                    if (!fitsCompatibility(cat, p, trial)) continue;
                    if (cheaper == null || (curPrice - pPrice >= needReduction && pPrice > price(cheaper))
                            || (price(cheaper) - curPrice < needReduction && pPrice < price(cheaper))) {
                        cheaper = p;
                    }
                }
                if (cheaper != null) {
                    byCategory.put(cat, cheaper);
                    for (int i = 0; i < picked.size(); i++) {
                        if (picked.get(i).getPartId() == current.getPartId()) {
                            picked.set(i, cheaper);
                            break;
                        }
                    }
                    changed = true;
                    break;
                }
            }
            if (!changed) {
                for (int i = picked.size() - 1; i >= 0 && totalPickedPrice(picked) > budget + 0.01; i--) {
                    Parts p = picked.get(i);
                    boolean isReq = false;
                    for (int r : required) if (r == p.getCategoryId()) isReq = true;
                    if (!isReq) {
                        byCategory.remove(p.getCategoryId());
                        picked.remove(i);
                        changed = true;
                        break;
                    }
                }
            }
            if (!changed) break;
        }
    }

    private void fitPsuToSelectedLoad(List<Parts> picked, Map<Integer, Parts> byCategory,
                                      Map<Integer, List<Parts>> candidatesByCat, double budget) {
        Parts cpu = byCategory.get(1);
        Parts vga = byCategory.get(4);
        Parts currentPsu = byCategory.get(7);
        if (currentPsu == null || (cpu == null && vga == null)) return;
        if (fitsCompatibility(7, currentPsu, byCategory)) return;

        double otherCost = totalPickedPrice(picked) - price(currentPsu);
        List<Parts> psuList = candidatesByCat.getOrDefault(7, catalog.findAvailable(7, "", 5000));
        for (Parts candidate : psuList) {
            if (otherCost + price(candidate) > budget) continue;
            if (fitsCompatibility(7, candidate, byCategory)) {
                byCategory.put(7, candidate);
                for (int i = 0; i < picked.size(); i++) {
                    if (picked.get(i).getPartId() == currentPsu.getPartId()) {
                        picked.set(i, candidate);
                        return;
                    }
                }
                picked.add(candidate);
                return;
            }
        }
    }

    private void logBuildDiagnostic(double budget, double used, Map<Integer, Parts> byCategory,
                                  int[] required, String[] labels) {
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < required.length; i++) {
            if (!byCategory.containsKey(required[i])) {
                missing.add(labels[i] + "(cat=" + required[i] + ")");
            }
        }
        StringBuilder pickedSummary = new StringBuilder();
        for (Map.Entry<Integer, Parts> entry : byCategory.entrySet()) {
            if (pickedSummary.length() > 0) pickedSummary.append(", ");
            pickedSummary.append("cat").append(entry.getKey())
                         .append("=").append(entry.getValue().getPartName())
                         .append("(").append(formatVnd(price(entry.getValue()))).append(")");
        }
        System.out.println("[RecommendPCService] budget=" + formatVnd(budget)
                + ", totalPicked=" + formatVnd(totalPickedPrice(new ArrayList<>(byCategory.values())))
                + ", used=" + formatVnd(used)
                + ", pickedCount=" + byCategory.size()
                + ", missingRequired=" + (missing.isEmpty() ? "NONE" : String.join("; ", missing))
                + ", parts=[" + pickedSummary + "]");
    }

    private int indexOfRequired(int[] required, int cat) {
        for (int i = 0; i < required.length; i++) if (required[i] == cat) return i;
        return 0;
    }

    private double sumRemainingMinRequired(int[] required, Map<Integer, Double> minPriceByCat,
                                           Map<Integer, Parts> byCategory, int currentCat) {
        double sum = 0;
        for (int req : required) {
            if (req == currentCat || byCategory.containsKey(req)) continue;
            double mp = minPriceByCat.getOrDefault(req, 0.0);
            if (Double.isFinite(mp)) sum += mp;
        }
        return sum;
    }

    private double totalPickedPrice(List<Parts> picked) {
        double sum = 0;
        for (Parts p : picked) sum += price(p);
        return sum;
    }

    private double ensureAllRequiredPicked(List<Parts> picked, Map<Integer, Parts> byCategory,
                                          int[] required, Map<Integer, List<Parts>> candidatesByCat,
                                          double budget, double used, String priority, int ramGb, int fps,
                                          Map<Integer, Integer> ramCapacityByPart,
                                          Map<Integer, Integer> refreshRateByPart) {
        double currentUsed = used;
        for (int req : required) {
            if (byCategory.containsKey(req)) continue;
            double rem = budget - currentUsed;
            List<Parts> candidates = candidatesByCat.getOrDefault(req, catalog.findAvailable(req, "", 5000));
            Parts best = null;
            for (Parts p : candidates) {
                double pPrice = price(p);
                if (pPrice > rem) continue;
                if (!matchesRequestedSpecs(req, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
                if (!fitsCompatibility(req, p, byCategory)) continue;
                if (best == null || ("cost".equals(priority) ? pPrice < price(best) : (score(p) > score(best) || (score(p) == score(best) && pPrice < price(best))))) {
                    best = p;
                }
            }
            if (best != null) {
                picked.add(best);
                byCategory.put(req, best);
                currentUsed += price(best);
            }
        }
        return currentUsed;
    }

    private String formatVnd(double v) {
        return java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN")).format(Math.round(v)) + " ₫";
    }

    private int remainingRequiredCount(int currentIndex, Map<Integer, Parts> byCategory) {
        int[] required = REQUIRED_CATS;
        int count = 0;
        for (int req : required) {
            if (byCategory.containsKey(req)) continue;
            for (int i = currentIndex; i < CATEGORIES.length; i++) {
                if (CATEGORIES[i] == req) { count++; break; }
            }
        }
        return count;
    }

    private double[] resolveWeights(double budget, String purpose, String priority, String game) {
        double[] weights = "office".equals(purpose)
                ? new double[]{.14, .16, .09, .02, .11, .06, .12, .035, .025, .16}
                : new double[]{.12, .20, .09, .28, .07, .035, .11, .035, .025, .035};
        BudgetTierRules tier = budgetTierService.findTier(BigDecimal.valueOf(budget));
        if (tier != null && !"office".equals(purpose)) {
            double cpuW = tier.getCpuPercent() / 100.0;
            double gpuW = tier.getGpuPercent() / 100.0;
            double ramW = tier.getRamPercent() / 100.0;
            double stoW = tier.getStoragePercent() / 100.0;
            double othW = tier.getOtherPercent() / 100.0;
            weights = new double[]{
                ramW,
                cpuW,
                othW * 0.45,
                gpuW,
                stoW * 0.75,
                stoW * 0.25,
                othW * 0.25,
                othW * 0.30,
                othW * 0.15,
                0.06
            };
        }
        if ("cs2".equals(game)) { weights[1] += .06; weights[3] -= .06; }
        if ("valorant".equals(game) || "lol".equals(game)) { weights[1] += .03; weights[3] -= .03; }
        if ("cpu".equals(priority)) { weights[1] += .04; weights[3] -= .04; }
        if ("gpu".equals(priority)) { weights[3] += .05; weights[1] -= .05; }
        if ("cost".equals(priority)) { weights[1] -= .02; weights[3] -= .04; weights[5] += .02; weights[7] += .02; }
        return weights;
    }

    public double price(Parts p) { return p.getSalePrice()!=null ? p.getSalePrice() : p.getBasePrice(); }
    private boolean isRequiredCategory(int category) {
        for (int required : REQUIRED_CATS) {
            if (required == category) return true;
        }
        return false;
    }

    private boolean betterChoice(int category, Parts candidate, Parts current, double budget, String priority) {
        if (current == null) return true;
        if ("cost".equals(priority)) return price(candidate) < price(current);
        // Preserve more budget for core components while honoring exact RAM/Hz requirements.
        if (category == 3 || category == 10) return price(candidate) < price(current);
        int candidateScore = score(candidate);
        int currentScore = score(current);
        if (candidateScore != currentScore) return candidateScore > currentScore;
        // Khi kho chưa có điểm hiệu năng phân biệt (score bằng nhau), nếu ngân sách đủ lớn (>= 22 triệu)
        // thì ưu tiên linh kiện tầm cao hơn trong khung cap thay vì dồn về linh kiện rẻ nhất.
        if (budget >= 22_000_000) return price(candidate) > price(current);
        return price(candidate) < price(current);
    }

    private void upgradeWithRemainingBudget(List<Parts> picked, Map<Integer, Parts> byCategory,
                                            int[] required, Map<Integer, List<Parts>> candidatesByCat,
                                            double budget, double used, String priority, int ramGb, int fps,
                                            Map<Integer, Integer> ramCapacityByPart,
                                            Map<Integer, Integer> refreshRateByPart) {
        if ("cost".equals(priority)) return;
        double remaining = budget - used;
        if (remaining < 1_000_000) return;

        // Ưu tiên nâng cấp các linh kiện cốt lõi (VGA -> CPU -> Mainboard -> SSD -> Màn hình) bằng ngân sách còn dư
        // nhưng luôn chừa tối thiểu đủ tiền cho các nhóm bắt buộc chưa có
        int[] upgradeOrder = "cpu".equals(priority)
                ? new int[]{1, 4, 2, 5, 10}
                : new int[]{4, 1, 2, 5, 10};

        for (int cat : upgradeOrder) {
            Parts current = byCategory.get(cat);
            if (current == null) continue;
            double minNeededForOtherMissing = 0;
            for (int req : required) {
                if (req == cat || byCategory.containsKey(req)) continue;
                double mp = minimumPrice(candidatesByCat.getOrDefault(req, catalog.findAvailable(req, "", 5000)),
                        req, ramGb, fps, ramCapacityByPart, refreshRateByPart);
                if (Double.isFinite(mp)) minNeededForOtherMissing += mp;
            }
            double usableRemaining = remaining - minNeededForOtherMissing;
            if (usableRemaining < 500_000) continue;
            double currentPrice = price(current);
            double maxAllowed = currentPrice + usableRemaining;
            List<Parts> candidates = candidatesByCat.getOrDefault(cat, catalog.findAvailable(cat, "", 5000));
            Parts upgraded = current;

            for (Parts p : candidates) {
                double pPrice = price(p);
                if (pPrice <= currentPrice || pPrice > maxAllowed) continue;
                if (!matchesRequestedSpecs(cat, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;

                Map<Integer, Parts> trial = new HashMap<>(byCategory);
                trial.remove(cat);
                if (!fitsCompatibility(cat, p, trial)) continue;
                trial.put(cat, p);
                // Đảm bảo PSU đã chọn vẫn đủ công suất nếu nâng cấp CPU hoặc VGA
                if ((cat == 1 || cat == 4) && trial.containsKey(7)
                        && !fitsCompatibility(7, trial.get(7), trial)) {
                    continue;
                }

                int curScore = score(upgraded);
                int candScore = score(p);
                if (candScore > curScore || (candScore == curScore && pPrice > price(upgraded))) {
                    upgraded = p;
                }
            }

            if (upgraded != current) {
                double delta = price(upgraded) - currentPrice;
                remaining -= delta;
                byCategory.put(cat, upgraded);
                for (int i = 0; i < picked.size(); i++) {
                    if (picked.get(i).getPartId() == current.getPartId()) {
                        picked.set(i, upgraded);
                        break;
                    }
                }
            }
        }
    }
    /**
     * UC 125: cấu hình có khả năng nâng cấp trong tương lai.
     * Dựng cấu hình cân bằng ở khoảng 85% ngân sách, rồi dùng phần dư để đổi sang Mainboard
     * nhiều khe RAM / M.2 hơn và PSU dư công suất (>= 130% mức hiện tại), vẫn kiểm tra tương thích.
     */
    public List<Parts> recommendUpgradable(double budget, String purpose, int ramGb, int fps, List<Integer> gameIds) {
        List<Parts> base;
        try {
            base = recommend(budget * 0.85, purpose, "balanced", "general", ramGb, fps,
                    gameIds, "1080p", "HIGH", 0, false, "ANY");
        } catch (IllegalArgumentException tooTight) {
            base = recommend(budget, purpose, "balanced", "general", ramGb, fps,
                    gameIds, "1080p", "HIGH", 0, false, "ANY");
        }
        List<Parts> result = new ArrayList<>(base);
        Map<Integer, Parts> selected = new HashMap<>();
        for (Parts p : result) selected.put(p.getCategoryId(), p);

        Parts board = selected.get(2);
        if (board != null) {
            int currentRank = boardHeadroomRank(board.getPartId());
            for (Parts cand : headroomCandidates(2)) {
                if (cand.getPartId() == board.getPartId()) continue;
                if (boardHeadroomRank(cand.getPartId()) <= currentRank) continue;
                if (totalPickedPrice(result) - price(board) + price(cand) > budget) continue;
                if (!fitsCompatibility(2, cand, selected)) continue;
                swap(result, selected, board, cand);
                break;
            }
        }
        Parts psu = selected.get(7);
        if (psu != null) {
            int needWatts = (int) Math.ceil(psuWatts(psu.getPartId()) * 1.3);
            for (Parts cand : headroomCandidates(7)) {          // công suất tăng dần
                if (cand.getPartId() == psu.getPartId() || psuWatts(cand.getPartId()) < needWatts) continue;
                if (totalPickedPrice(result) - price(psu) + price(cand) > budget) continue;
                if (!fitsCompatibility(7, cand, selected)) continue;
                swap(result, selected, psu, cand);
                break;
            }
        }
        return result;
    }

    /** Dòng tóm tắt dư địa nâng cấp: khe RAM, khe M.2, công suất PSU. */
    public String upgradeHeadroomSummary(List<Parts> parts) {
        int ramSlots = 0, m2 = 0, watts = 0;
        for (Parts p : parts) {
            if (p.getCategoryId() == 2) {
                int[] s = boardSlots(p.getPartId());
                ramSlots = s[0]; m2 = s[1];
            } else if (p.getCategoryId() == 7) {
                watts = psuWatts(p.getPartId());
            }
        }
        return "Mainboard " + ramSlots + " khe RAM · " + m2 + " khe M.2 · PSU " + watts + "W";
    }

    private void swap(List<Parts> result, Map<Integer, Parts> selected, Parts oldPart, Parts newPart) {
        result.removeIf(p -> p.getPartId() == oldPart.getPartId());
        result.add(newPart);
        selected.put(newPart.getCategoryId(), newPart);
    }

    private int boardHeadroomRank(int partId) {
        int[] s = boardSlots(partId);
        return s[0] * 10 + s[1];
    }

    private int[] boardSlots(int partId) {
        String sql = "SELECT ram_slots, m2_slots_count FROM spec_mainboard WHERE part_id = ?";
        try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
             java.sql.PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, partId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new int[]{rs.getInt(1), rs.getInt(2)};
            }
        } catch (Exception e) { e.printStackTrace(); }
        return new int[]{0, 0};
    }

    private int psuWatts(int partId) {
        String sql = "SELECT wattage FROM spec_psu WHERE part_id = ?";
        try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
             java.sql.PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, partId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    /** Mainboard: nhiều khe nhất trước. PSU: công suất tăng dần. Chỉ lấy hàng còn bán và còn kho. */
    private List<Parts> headroomCandidates(int categoryId) {
        String order = categoryId == 2
                ? "ORDER BY s.ram_slots DESC, s.m2_slots_count DESC, COALESCE(p.sale_price, p.base_price) ASC"
                : "ORDER BY s.wattage ASC, COALESCE(p.sale_price, p.base_price) ASC";
        String spec = categoryId == 2 ? "spec_mainboard" : "spec_psu";
        String sql = "SELECT p.* FROM parts p JOIN " + spec + " s ON s.part_id = p.part_id "
                + "JOIN categories c ON c.category_id = p.category_id "
                + "JOIN inventory i ON i.part_id = p.part_id "
                + "WHERE p.category_id = ? AND c.status = 'ACTIVE' AND p.status = 'ACTIVE' AND i.status = 'ACTIVE' "
                + "AND (i.stock_quantity - i.reserved_quantity) > 0 " + order;
        List<Parts> out = new ArrayList<>();
        try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
             java.sql.PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Parts p = new Parts();
                    p.setPartId(rs.getInt("part_id"));
                    p.setCategoryId(rs.getInt("category_id"));
                    p.setPartName(rs.getString("part_name"));
                    p.setBasePrice(rs.getDouble("base_price"));
                    double sale = rs.getDouble("sale_price");
                    p.setSalePrice(rs.wasNull() ? null : sale);
                    p.setIsRgb(rs.getBoolean("is_rgb"));
                    p.setGamingPerformanceScore(rs.getInt("gaming_performance_score"));
                    p.setStatus(rs.getString("status"));
                    out.add(p);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    public List<String> compatibilityNotes(List<Parts> parts) {
        List<String> notes = new ArrayList<>();
        for (Parts p : parts) if (!catalog.hasCompatibilitySpecs(p.getCategoryId(), p.getPartId()))
            notes.add("Chưa có thông số tương thích của " + p.getPartName() + " trong dữ liệu kho; cần xác nhận thủ công.");
        notes.add("Chuẩn DDR4/DDR5 của RAM hệ thống phải khớp với Mainboard. Bộ nhớ GDDR trên card đồ họa là bộ nhớ riêng, không cần cùng chuẩn DDR với RAM.");
        return notes;
    }
    private boolean fitsCompatibility(int category, Parts candidate, Map<Integer, Parts> selected) {
        if (category == 1 && selected.containsKey(3)) {
            Parts ram = selected.get(3);
            if (catalog.hasCompatibilitySpecs(1, candidate.getPartId()) && catalog.hasCompatibilitySpecs(3, ram.getPartId())
                    && !catalog.hasCompatibleMainboardFor(candidate.getPartId(), ram.getPartId())) return false;
        }
        if (category == 2) {
            if (selected.containsKey(1)) {
                Parts cpu = selected.get(1);
                if (catalog.hasCompatibilitySpecs(1, cpu.getPartId()) && catalog.hasCompatibilitySpecs(2, candidate.getPartId())
                        && !catalog.isCpuMainboardCompatible(cpu.getPartId(), candidate.getPartId())) return false;
            }
            if (selected.containsKey(3)) {
                Parts ram = selected.get(3);
                boolean haveRamAndBoardSpecs = catalog.hasCompatibilitySpecs(3, ram.getPartId())
                        && catalog.hasCompatibilitySpecs(2, candidate.getPartId());
                if (haveRamAndBoardSpecs) {
                    if (!catalog.isRamMainboardCompatible(ram.getPartId(), candidate.getPartId())) return false;
                } else {
                    String ramDdr = ddrType(ram.getPartName());
                    String boardDdr = ddrType(candidate.getPartName());
                    if (ramDdr != null && boardDdr != null && !ramDdr.equals(boardDdr)) return false;
                }
            }
            return true;
        }
        if (category == 3 && selected.containsKey(2)) {
            Parts board = selected.get(2);
            if (catalog.hasCompatibilitySpecs(3, candidate.getPartId()) && catalog.hasCompatibilitySpecs(2, board.getPartId())) {
                return catalog.isRamMainboardCompatible(candidate.getPartId(), board.getPartId());
            }
            String ramDdr = ddrType(candidate.getPartName());
            String boardDdr = ddrType(board.getPartName());
            return ramDdr == null || boardDdr == null || ramDdr.equals(boardDdr);
        }
        if (category == 7 && selected.containsKey(1) && selected.containsKey(4)
                && catalog.hasCompatibilitySpecs(7, candidate.getPartId())) {
            return catalog.isPsuEnough(candidate.getPartId(), selected.get(1).getPartId(), selected.get(4).getPartId());
        }
        if (category == 9 && selected.containsKey(1)) {
            if (!matchesCoolerSocketAndTdp(candidate.getPartId(), selected.get(1).getPartId())) return false;
        }
        if (category == 8) {
            if (!matchesCaseDimensions(candidate.getPartId(), selected)) return false;
        }
        if (category == 2 && selected.containsKey(8)) {
            if (!matchesCaseDimensions(selected.get(8).getPartId(), Map.of(2, candidate))) return false;
        }
        if (category == 4 && selected.containsKey(8)) {
            if (!matchesCaseDimensions(selected.get(8).getPartId(), Map.of(4, candidate))) return false;
        }
        if (category == 9 && selected.containsKey(8)) {
            if (!matchesCaseDimensions(selected.get(8).getPartId(), Map.of(9, candidate))) return false;
        }
        return true;
    }

    private boolean matchesCaseDimensions(int caseId, Map<Integer, Parts> selected) {
        String caseSql = "SELECT supported_motherboards, max_vga_length_mm, max_cpu_cooler_height_mm FROM spec_case WHERE part_id = ?";
        String supportedMb = null;
        int maxVgaMm = 0;
        int maxCoolerMm = 0;
        try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
             java.sql.PreparedStatement ps = con.prepareStatement(caseSql)) {
            ps.setInt(1, caseId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return true;
                supportedMb = rs.getString("supported_motherboards");
                maxVgaMm = rs.getInt("max_vga_length_mm");
                maxCoolerMm = rs.getInt("max_cpu_cooler_height_mm");
            }
        } catch (Exception ignored) {
            return true;
        }

        Parts mainPart = selected.get(2);
        if (mainPart != null && supportedMb != null && !supportedMb.isBlank()) {
            try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
                 java.sql.PreparedStatement ps = con.prepareStatement("SELECT form_factor FROM spec_mainboard WHERE part_id = ?")) {
                ps.setInt(1, mainPart.getPartId());
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String ff = rs.getString("form_factor");
                        if (ff != null && !ff.isBlank()) {
                            String normFf = ff.trim().toUpperCase(java.util.Locale.ROOT);
                            boolean matched = false;
                            for (String token : supportedMb.toUpperCase(java.util.Locale.ROOT).split("[,;/\\s]+")) {
                                if (!token.isBlank() && token.equals(normFf)) {
                                    matched = true;
                                    break;
                                }
                            }
                            if (!matched) return false;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        Parts vgaPart = selected.get(4);
        if (vgaPart != null && maxVgaMm > 0) {
            try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
                 java.sql.PreparedStatement ps = con.prepareStatement("SELECT length_mm FROM spec_vga WHERE part_id = ?")) {
                ps.setInt(1, vgaPart.getPartId());
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int vgaLen = rs.getInt("length_mm");
                        if (vgaLen > 0 && vgaLen > maxVgaMm) return false;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        Parts coolerPart = selected.get(9);
        if (coolerPart != null && maxCoolerMm > 0) {
            try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
                 java.sql.PreparedStatement ps = con.prepareStatement("SELECT height_mm FROM spec_cooler WHERE part_id = ?")) {
                ps.setInt(1, coolerPart.getPartId());
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int coolerH = rs.getInt("height_mm");
                        if (coolerH > 0 && coolerH > maxCoolerMm) return false;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return true;
    }

    private boolean matchesCoolerSocketAndTdp(int coolerId, int cpuId) {
        String sql = "SELECT cl.supported_sockets, cl.max_tdp_cooling_watts, c.tdp_watts, s.socket_name "
                + "FROM spec_cooler cl "
                + "CROSS JOIN spec_cpu c "
                + "LEFT JOIN socket_types s ON s.socket_id = c.socket_id "
                + "WHERE cl.part_id = ? AND c.part_id = ?";
        try (java.sql.Connection con = fourSome.url.DBConnect.getConnection();
             java.sql.PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, coolerId);
            ps.setInt(2, cpuId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return true;
                String sockets = rs.getString("supported_sockets");
                String socketName = rs.getString("socket_name");
                if (sockets != null && !sockets.isBlank() && socketName != null && !socketName.isBlank()) {
                    if (!sockets.toLowerCase(java.util.Locale.ROOT).contains(socketName.trim().toLowerCase(java.util.Locale.ROOT))) {
                        return false;
                    }
                }
                int maxTdp = rs.getInt("max_tdp_cooling_watts");
                int cpuTdp = rs.getInt("tdp_watts");
                if (maxTdp > 0 && cpuTdp > maxTdp) {
                    return false;
                }
            }
        } catch (Exception ignored) {
        }
        return true;
    }
    private String ddrType(String name) {
        if (name == null) return null;
        String normalized = name.toUpperCase(java.util.Locale.ROOT).replaceAll("\\s+", "");
        if (normalized.contains("DDR5")) return "DDR5";
        if (normalized.contains("DDR4")) return "DDR4";
        return null;
    }
    private int score(Parts p) { return p.getGamingPerformanceScore()==null ? 0 : p.getGamingPerformanceScore(); }
    private boolean matchesDesignStyle(String partName, String style) {
        if (partName == null || style == null || "ANY".equals(style)) return false;
        String name = partName.toLowerCase(java.util.Locale.ROOT);
        return switch (style) {
            case "MINIMAL" -> name.contains("minimal") || name.contains("compact") || name.contains("mini");
            case "BLACK" -> name.contains("black") || name.contains("đen");
            case "WHITE" -> name.contains("white") || name.contains("trắng");
            case "RGB" -> name.contains("rgb") || name.contains("argb");
            default -> false;
        };
    }
    private boolean matchesRequestedSpecs(int category, Parts part, int ramGb, int fps,
                                          Map<Integer, Integer> ramCapacityByPart,
                                          Map<Integer, Integer> refreshRateByPart) {
        if (category == 3) return ramCapacityByPart.getOrDefault(part.getPartId(), -1) == ramGb;
        if (category == 10) return refreshRateByPart.getOrDefault(part.getPartId(), -1) >= fps;
        return true;
    }

    private double minimumPrice(List<Parts> parts, int category, int ramGb, int fps,
                                Map<Integer, Integer> ramCapacityByPart,
                                Map<Integer, Integer> refreshRateByPart) {
        double minimum = Double.POSITIVE_INFINITY;
        for (Parts p : parts) {
            if (!matchesRequestedSpecs(category, p, ramGb, fps, ramCapacityByPart, refreshRateByPart)) continue;
            minimum = Math.min(minimum, price(p));
        }
        return minimum;
    }
}
