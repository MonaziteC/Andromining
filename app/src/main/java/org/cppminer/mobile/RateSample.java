package org.cppminer.mobile;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Decode the stable RATE512 prefix; allow future space-separated metadata. */
final class RateSample {
    private static final Pattern RATE=Pattern.compile(
        "^\\[RATE512\\] seq=(\\d+) end_us=(\\d+) interval_ms=([0-9]+(?:\\.[0-9]+)?) attempts=(\\d+) hybrid=(\\d+) GMAC/s=([0-9]+(?:\\.[0-9]+)?)(?:[ \\t]+[A-Za-z_][A-Za-z0-9_/.-]*=[^\\s]+)*[ \\t]*$");
    final long seq,endUs;
    final double intervalMs,macPerSecond;
    private RateSample(long seq,long endUs,double intervalMs,double macPerSecond){
        this.seq=seq;this.endUs=endUs;this.intervalMs=intervalMs;this.macPerSecond=macPerSecond;
    }
    static RateSample parse(String message){
        if(message==null)return null;
        Matcher m=RATE.matcher(message);
        if(!m.matches())return null;
        try {
            long seq=Long.parseLong(m.group(1)),endUs=Long.parseLong(m.group(2));
            long attempts=Long.parseLong(m.group(4));
            double interval=Double.parseDouble(m.group(3)),rate=Double.parseDouble(m.group(6))*1e9;
            if(seq<=0||endUs<=0||attempts<=0||!Double.isFinite(rate)||rate<0||
               !Double.isFinite(interval)||interval<490)return null;
            return new RateSample(seq,endUs,interval,rate);
        } catch(NumberFormatException e){return null;}
    }
}
