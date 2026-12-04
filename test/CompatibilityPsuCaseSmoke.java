package khanhnb08894.service;

public class CompatibilityPsuCaseSmoke {
    public static void main(String[] args) {
        CompatibilityService service = new CompatibilityService();
        int pass = 0;
        int total = 0;
        total++; if (service.matchFormFactor("ATX", "ATX")) pass++; else throw new AssertionError("ATX PSU should fit ATX case");
        total++; if (!service.matchFormFactor("SFX", "ATX")) pass++; else throw new AssertionError("SFX PSU must not be accepted by ATX-only case");
        total++; if (service.matchFormFactor("SFX", "ATX, SFX")) pass++; else throw new AssertionError("SFX PSU should fit case supporting ATX and SFX");
        total++; if (!service.matchFormFactor("ATX12V", "ATX, SFX")) pass++; else throw new AssertionError("Unknown form factor must not match by substring");
        total++; if (service.matchFormFactor("ATX", "ATX; M-ATX")) pass++; else throw new AssertionError("Delimiter-separated exact ATX token should match");
        System.out.println("UC55_FORM_FACTOR_SMOKE=" + pass + "/" + total + " PASS");
    }
}