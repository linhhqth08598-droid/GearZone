package khanhnb08894.service;

import fourSome.model.CompatibilityResult;
import java.util.HashMap;
import java.util.Map;

public class CompatibilityPsuCaseIntegrationSmoke {
    public static void main(String[] args) {
        CompatibilityService service = new CompatibilityService();
        int pass = 0;
        int total = 0;
        int[] caseIds = {61, 62, 63, 64, 65, 66, 68, 69, 70};
        for (int caseId : caseIds) {
            Map<String, Integer> parts = new HashMap<>();
            parts.put("psu", 51); // MSI MAG A550BN, ATX
            parts.put("case", caseId);
            CompatibilityResult result = service.checkBuild(parts);
            total++;
            if (result.isCompatible()
                    && result.getWarnings().stream().noneMatch(w -> w.contains("Chưa đủ dữ liệu chuẩn PSU"))) {
                pass++;
            } else {
                throw new AssertionError("ATX PSU vs case " + caseId + " failed: " + result.getErrors() + " / " + result.getWarnings());
            }
        }
        total++;
        if (!service.matchFormFactor("SFX", "ATX")) pass++;
        else throw new AssertionError("SFX must be rejected by ATX-only case");
        total++;
        if (service.matchFormFactor("ATX", "ATX, SFX")) pass++;
        else throw new AssertionError("ATX should match ATX/SFX case");
        Map<String, Integer> unknown = new HashMap<>();
        unknown.put("psu", 51);
        unknown.put("case", 67); // ASUS GT301: no explicit manufacturer PSU type recorded yet
        CompatibilityResult unknownResult = service.checkBuild(unknown);
        total++;
        if (unknownResult.getWarnings().stream().anyMatch(w -> w.contains("Chưa đủ dữ liệu chuẩn PSU"))) pass++;
        else throw new AssertionError("Missing case PSU data must not be silently accepted");
        System.out.println("UC55_INTEGRATION=" + pass + "/" + total + " PASS");
    }
}