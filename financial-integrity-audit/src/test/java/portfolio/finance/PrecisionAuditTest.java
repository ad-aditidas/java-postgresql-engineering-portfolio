package portfolio.finance;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.math.RoundingMode;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PrecisionAuditTest {
    @Test void positiveBoundary() {
        assertEquals(1.00, PrecisionAudit.legacy(1.005));
        assertEquals(new BigDecimal("1.01"), PrecisionAudit.exact("1.005"));
    }
    @Test void matchingExample() {
        assertEquals(2.68, PrecisionAudit.legacy(2.675));
        assertEquals(new BigDecimal("2.68"), PrecisionAudit.exact("2.675"));
    }
    @Test void boundaryAbove() {
        assertEquals(100.01, PrecisionAudit.legacy(100.005));
        assertEquals(new BigDecimal("100.01"), PrecisionAudit.exact("100.005"));
    }
    @Test void boundaryBelow() {
        assertEquals(100.00, PrecisionAudit.legacy(100.00499999999998));
        assertEquals(new BigDecimal("100.00"), PrecisionAudit.exact("100.00499999999998"));
    }
    @Test void negativeTie() {
        assertEquals(-1.12, PrecisionAudit.legacy(-1.125));
        assertEquals(new BigDecimal("-1.13"), PrecisionAudit.exact("-1.125"));
    }
    @Test void zero() {
        assertEquals(0.00, PrecisionAudit.legacy(0.00));
        assertEquals(new BigDecimal("0.00"), PrecisionAudit.exact("0.00"));
    }
    @Test void doubleRounding() {
        BigDecimal input = new BigDecimal("100.0049");
        assertEquals(new BigDecimal("100.01"), input.setScale(3,RoundingMode.HALF_UP).setScale(2,RoundingMode.HALF_UP));
        assertEquals(new BigDecimal("100.00"), input.setScale(2,RoundingMode.HALF_UP));
    }
    @Test void roundingLevel() {
        BigDecimal input = new BigDecimal("100.005");
        BigDecimal count = BigDecimal.valueOf(3);
        assertEquals(new BigDecimal("300.03"), input.setScale(2,RoundingMode.HALF_UP).multiply(count));
        assertEquals(new BigDecimal("300.02"), input.multiply(count).setScale(2,RoundingMode.HALF_UP));
    }
}
