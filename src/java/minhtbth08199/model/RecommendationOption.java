package minhtbth08199.model;

import fourSome.model.Parts;
import java.util.List;

/** Một phương án gợi ý tạm, chỉ tạo build sau khi khách chọn. */
public class RecommendationOption {
    private final String priority;
    private final String label;
    private final List<Parts> parts;
    private final double budget;
    private final String purpose;
    private final String game;
    private final int ramGb;
    private final int refreshRateHz;
    private final List<Integer> gameIds;
    private final String resolution;
    private final String graphicsPreset;
    private final int storageGb;
    private final boolean wantsRgb;
    private final String designStyle;
    private final double totalPrice;

    public RecommendationOption(String priority, String label, List<Parts> parts, double budget, String purpose,
                                String game, int ramGb, int refreshRateHz, List<Integer> gameIds,
                                String resolution, String graphicsPreset, int storageGb,
                                boolean wantsRgb, String designStyle, double totalPrice) {
        this.priority = priority;
        this.label = label;
        this.parts = List.copyOf(parts);
        this.budget = budget;
        this.purpose = purpose;
        this.game = game;
        this.ramGb = ramGb;
        this.refreshRateHz = refreshRateHz;
        this.gameIds = List.copyOf(gameIds);
        this.resolution = resolution;
        this.graphicsPreset = graphicsPreset;
        this.storageGb = storageGb;
        this.wantsRgb = wantsRgb;
        this.designStyle = designStyle;
        this.totalPrice = totalPrice;
    }

    public String getPriority() { return priority; }
    public String getLabel() { return label; }
    public List<Parts> getParts() { return parts; }
    public double getBudget() { return budget; }
    public String getPurpose() { return purpose; }
    public String getGame() { return game; }
    public int getRamGb() { return ramGb; }
    public int getRefreshRateHz() { return refreshRateHz; }
    public List<Integer> getGameIds() { return gameIds; }
    public String getResolution() { return resolution; }
    public String getGraphicsPreset() { return graphicsPreset; }
    public int getStorageGb() { return storageGb; }
    public boolean isWantsRgb() { return wantsRgb; }
    public String getDesignStyle() { return designStyle; }
    public double getTotalPrice() { return totalPrice; }
}
