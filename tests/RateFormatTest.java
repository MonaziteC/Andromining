package org.cppminer.mobile;

/** No Android runtime or external dependencies. Run via scripts/test-rate-format.sh. */
public final class RateFormatTest {
    private static void expect(String wanted, String actual) {
        if (!wanted.equals(actual)) throw new AssertionError(wanted + " != " + actual);
    }
    public static void main(String[] args) {
        expect("0 M/s", RateFormat.perSecond(0));
        expect("<0.001 M/s", RateFormat.perSecond(1));
        expect("0.5 M/s", RateFormat.perSecond(500000));
        expect("32.46 M/s", RateFormat.perSecond(32460000));
        expect("224.93 M/s", RateFormat.perSecond(224930000));
        expect("999.999 M/s", RateFormat.perSecond(999999999));
        expect("1 G/s", RateFormat.perSecond(1e9));
        expect("2.81 G/s", RateFormat.perSecond(2.81e9));
        expect("10 G/s", RateFormat.perSecond(1e10));
        expect("999.999 G/s", RateFormat.perSecond(999999999999d));
        expect("1 T/s", RateFormat.perSecond(1e12));
        expect("10.2 T/s", RateFormat.perSecond(10.2e12));
        expect("999.999 T/s", RateFormat.perSecond(999999999999999d));
        expect(">999.999 T/s", RateFormat.perSecond(1e15));
        expect("—", RateFormat.perSecond(Double.NaN));
        expect("—", RateFormat.perSecond(-1));
        expect("—", RateFormat.perSecond(Double.POSITIVE_INFINITY));
        expect("100 M", RateFormat.axis(100e6));
        for(double max : new double[]{1, 0.5e6, 224.93e6, 2.81e9, 10.2e12}) {
            double top = RateFormat.chartCeiling(max);
            if(top < max || top > max*2) throw new AssertionError("axis scale: "+max+" -> "+top);
        }
        System.out.println("RATE_FORMAT_GATE PASS");
    }
}
