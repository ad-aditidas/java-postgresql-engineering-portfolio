import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.math.*;
class CasesTest {
    void reset(String table,String ddl) throws SQLException {
        // Only run against a dedicated disposable database.
        try(Connection c=Cases.connect(); Statement s=c.createStatement()) { s.execute("DROP TABLE IF EXISTS "+table); s.execute(ddl); }
    }
    int scalar(String sql) throws SQLException {
        try(Connection c=Cases.connect(); Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) { r.next(); return r.getInt(1); }
    }
    @Test void concurrentRequests() throws Exception {
        reset("claim","CREATE TABLE claim(id bigserial primary key,serial text not null,status text not null)");
        try(Connection c=Cases.connect()) { Cases.update(c,"CREATE UNIQUE INDEX uq_open_claim ON claim(serial) WHERE status='OPEN'"); }
        ExecutorService pool=Executors.newFixedThreadPool(2); CyclicBarrier start=new CyclicBarrier(2);
        Callable<Integer> request=()->{start.await(5,TimeUnit.SECONDS);return Cases.insertOpen("D1");};
        try { Future<Integer> a=pool.submit(request),b=pool.submit(request); assertEquals(1,a.get(10,TimeUnit.SECONDS)+b.get(10,TimeUnit.SECONDS)); assertEquals(1,scalar("SELECT count(*) FROM claim WHERE serial='D1' AND status='OPEN'"));
            try(Connection c=Cases.connect()) { Cases.update(c,"UPDATE claim SET status='CLOSED' WHERE serial='D1'"); } assertEquals(1,Cases.insertOpen("D1"));
        } finally {pool.shutdownNow();}
    }
    @Test void timeoutAfterCommitDoesNotDuplicate() {
        Cases.FakeErp e=new Cases.FakeErp(); assertEquals("R1",Cases.submit(e,"key-O1","O1")); assertEquals(2,e.calls); assertEquals(1,e.created.size()); assertEquals("R1",e.created.get("key-O1"));
    }
    @Test void utcDayBoundaries() throws Exception {
        reset("orders","CREATE TABLE orders(id bigint primary key,created_at timestamptz not null)");
        try(Connection c=Cases.connect()) {
            Cases.update(c,"CREATE INDEX ix_orders_created ON orders(created_at)");
            String[] ts={"2026-01-09T23:59:59Z","2026-01-10T00:00:00Z","2026-01-10T23:59:59.999999Z","2026-01-11T00:00:00Z"};
            for(int i=0;i<ts.length;i++) Cases.update(c,"INSERT INTO orders VALUES (?,?)",i+1,OffsetDateTime.parse(ts[i]));
            Cases.update(c,"SET TIME ZONE 'UTC'"); assertEquals(Arrays.asList(2L,3L),Cases.idsForUtcDay(c,"2026-01-10"));
            Cases.update(c,"SET TIME ZONE 'Asia/Kolkata'"); assertEquals(Arrays.asList(2L,3L),Cases.idsForUtcDay(c,"2026-01-10"));
        }
    }
    @Test void exactDecimalAndRounding() {
        assertEquals(new BigDecimal("0.33"),Cases.total(new BigDecimal("0.10"),3,new BigDecimal("0.10")));
        assertEquals(new BigDecimal("1.01"),Cases.total(new BigDecimal("1.005"),1,BigDecimal.ZERO));
        assertEquals(new BigDecimal("0.00"),Cases.total(BigDecimal.TEN,0,BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,()->Cases.total(BigDecimal.ONE,-1,BigDecimal.ZERO));
    }
    @Test void missingDestinationRejectedAndValidTransferSucceeds() throws Exception {
        reset("stock","CREATE TABLE stock(id integer primary key,qty integer not null check(qty>=0))");
        try(Connection c=Cases.connect()) { Cases.update(c,"INSERT INTO stock VALUES (1,10),(2,3)"); }
        assertThrows(SQLException.class,()->Cases.transfer(1,99,4)); assertEquals(10,scalar("SELECT qty FROM stock WHERE id=1"));
        Cases.transfer(1,2,4); assertEquals(6,scalar("SELECT qty FROM stock WHERE id=1")); assertEquals(7,scalar("SELECT qty FROM stock WHERE id=2"));
        assertThrows(SQLException.class,()->Cases.transfer(1,2,7)); assertEquals(6,scalar("SELECT qty FROM stock WHERE id=1")); assertEquals(7,scalar("SELECT qty FROM stock WHERE id=2"));
    }
}
