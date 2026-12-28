package portfolio.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PrecisionAudit {
    static double legacy(double x) { return Math.round(x * 100.0) / 100.0; }
    static BigDecimal exact(String x) {
        return new BigDecimal(x).setScale(2, RoundingMode.HALF_UP);
    }
    static void check(String id, String input, String expectedLegacy, String expectedExact) {
        double raw = Double.parseDouble(input);
        String a = BigDecimal.valueOf(legacy(raw)).setScale(2).toPlainString();
        String b = exact(input).toPlainString();
        if (!a.equals(expectedLegacy) || !b.equals(expectedExact))
            throw new AssertionError(id + ": " + a + " / " + b);
        System.out.printf("%s | %s | %s | %s | %s%n", id, input, a, b,
            a.equals(b) ? "MATCH" : "DIFFERENCE");
    }
    public static void main(String[] args) {
        System.out.println("Java " + System.getProperty("java.version"));
        System.out.println("ID | Decimal input | Math.round | Decimal HALF_UP | Comparison");
        check("T01","1.005","1.00","1.01");
        check("T02","2.675","2.68","2.68");
        check("T03","100.005","100.01","100.01");
        check("T04","100.00499999999998","100.00","100.00");
        check("T05","-1.125","-1.12","-1.13");
        check("T06","0.00","0.00","0.00");
        BigDecimal x = new BigDecimal("100.0049");
        BigDecimal twice = x.setScale(3,RoundingMode.HALF_UP).setScale(2,RoundingMode.HALF_UP);
        BigDecimal once = x.setScale(2,RoundingMode.HALF_UP);
        if (!twice.toPlainString().equals("100.01") || !once.toPlainString().equals("100.00")) throw new AssertionError("T07");
        System.out.println("T07 | 100.0049 | staged="+twice+" | direct="+once+" | DIFFERENCE");
        BigDecimal y = new BigDecimal("100.005");
        BigDecimal line = y.setScale(2,RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(3));
        BigDecimal total = y.multiply(BigDecimal.valueOf(3)).setScale(2,RoundingMode.HALF_UP);
        if (!line.toPlainString().equals("300.03") || !total.toPlainString().equals("300.02")) throw new AssertionError("T08");
        System.out.println("T08 | 3 x 100.005 | per-line="+line+" | aggregate="+total+" | DIFFERENCE");
        System.out.println("8/8 assertions passed. Synthetic standalone Java only; no database connection.");
    }
}
