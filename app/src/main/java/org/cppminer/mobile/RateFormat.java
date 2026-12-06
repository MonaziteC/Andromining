package org.cppminer.mobile;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Raw MAC/s in, display-only SI scaling out. Never scale stored samples. */
final class RateFormat {
    private RateFormat() {}
    static String perSecond(double raw) { return format(raw, "/s"); }
    static String axis(double raw) { return format(raw, ""); }

    private static String format(double raw, String suffix) {
        if (!Double.isFinite(raw) || raw < 0) return "—";
        final int exponent = raw >= 1e12 ? 12 : raw >= 1e9 ? 9 : 6;
        final String unit = exponent == 12 ? "T" : exponent == 9 ? "G" : "M";
        // Truncate at the boundary rather than round 999.9999 to 1000.
        // M is the lowest allowed unit; keep positive sub-M samples visible.
        BigDecimal scaled = BigDecimal.valueOf(raw).movePointLeft(exponent);
        if (scaled.compareTo(new BigDecimal("1000")) >= 0)
            return ">999.999 " + unit + suffix;
        if (raw > 0 && scaled.compareTo(new BigDecimal("0.001")) < 0)
            return "<0.001 " + unit + suffix;
        String digits = scaled.setScale(3, RoundingMode.DOWN).stripTrailingZeros().toPlainString();
        return digits + " " + unit + suffix;
    }

    /** Auto-range at the magnitude of the actual samples, not a fixed T/s floor. */
    static double chartCeiling(double max) {
        if (!Double.isFinite(max) || max <= 0) return 1e6;
        double padded = max * 1.10;
        if (!Double.isFinite(padded)) return max;
        double power = Math.pow(10, Math.floor(Math.log10(padded)));
        if (power == 0) return max;
        double step = power / 2;
        if (step == 0) return max;
        double top = Math.ceil(padded / step) * step;
        return Double.isFinite(top) && top >= max ? top : max;
    }
}
