import java.math.*;
public class Smoke {
    static void eq(Object expected,Object actual) { if(!expected.equals(actual)) throw new AssertionError(expected+" != "+actual); }
    public static void main(String[] args) {
        Cases.FakeErp e=new Cases.FakeErp();
        eq("R1",Cases.submit(e,"key-O1","O1")); eq(2,e.calls); eq(1,e.created.size()); eq("R1",e.created.get("key-O1"));
        System.out.println("PASS 02: stable key, timeout after commit, one order");
        eq(new BigDecimal("0.33"),Cases.total(new BigDecimal("0.10"),3,new BigDecimal("0.10")));
        eq(new BigDecimal("1.01"),Cases.total(new BigDecimal("1.005"),1,BigDecimal.ZERO));
        eq(new BigDecimal("0.00"),Cases.total(BigDecimal.TEN,0,BigDecimal.ZERO));
        try { Cases.total(BigDecimal.ONE,-1,BigDecimal.ZERO); throw new AssertionError("Expected rejection"); } catch(IllegalArgumentException expected) {}
        System.out.println("PASS 04: decimal arithmetic, rounding, zero and negative quantity");
    }
}
