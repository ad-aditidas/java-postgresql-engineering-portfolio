import java.math.*;
import java.sql.*;
import java.time.*;
import java.util.*;

public class Cases {
    static class Timeout extends RuntimeException {}
    static class FakeErp {
        final Map<String,String> created = new HashMap<>();
        int calls;
        String create(String key, String order) {
            calls++;
            String result = created.computeIfAbsent(key, k -> "R" + (created.size()+1));
            if (calls == 1) throw new Timeout();
            return result;
        }
    }
    static String submit(FakeErp erp, String key, String order) {
        try { return erp.create(key, order); }
        catch (Timeout e) { return erp.create(key, order); }
    }
    static BigDecimal total(BigDecimal price, int qty, BigDecimal taxRate) {
        if (qty < 0 || price.signum()<0 || taxRate.signum()<0)
            throw new IllegalArgumentException("Negative input");
        return price.multiply(BigDecimal.valueOf(qty))
            .multiply(BigDecimal.ONE.add(taxRate)).setScale(2,RoundingMode.HALF_UP);
    }
    static Connection connect() throws SQLException {
        String url = System.getenv("TEST_DB_URL");
        String user = System.getenv("TEST_DB_USER");
        if (!"jdbc:postgresql://127.0.0.1:55432/portfolio_test".equals(url)
                || !"portfolio_test".equals(user)) {
            throw new SQLException("Only the dedicated local portfolio database is allowed");
        }
        Connection connection = DriverManager.getConnection(url, user,
                System.getenv("TEST_DB_PASSWORD"));
        try {
            if (!"portfolio_test".equals(connection.getCatalog())) {
                throw new SQLException("Unexpected database catalog");
            }
            return connection;
        } catch (SQLException | RuntimeException exception) {
            try { connection.close(); }
            catch (SQLException close) { exception.addSuppressed(close); }
            throw exception;
        }
    }
    static int update(Connection c,String sql,Object... args) throws SQLException {
        try (PreparedStatement p=c.prepareStatement(sql)) {
            for(int i=0;i<args.length;i++) p.setObject(i+1,args[i]);
            return p.executeUpdate();
        }
    }
    static int insertOpen(String serial) throws SQLException {
        try(Connection c=connect()) { return update(c,"INSERT INTO claim(serial,status) VALUES (?, 'OPEN') ON CONFLICT (serial) WHERE status='OPEN' DO NOTHING",serial); }
    }
    static List<Long> idsForUtcDay(Connection c, String date) throws SQLException {
        LocalDate d=LocalDate.parse(date);
        try(PreparedStatement p=c.prepareStatement("SELECT id FROM orders WHERE created_at >= ? AND created_at < ? ORDER BY id")) {
            p.setObject(1,d.atStartOfDay().atOffset(ZoneOffset.UTC));
            p.setObject(2,d.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC));
            try(ResultSet r=p.executeQuery()) { List<Long> ids=new ArrayList<>(); while(r.next()) ids.add(r.getLong(1)); return ids; }
        }
    }


    private static boolean lockStockRow(
            Connection connection,
            int warehouseId) throws SQLException {

        String sql =
                "SELECT id FROM stock WHERE id = ? FOR UPDATE";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, warehouseId);

            try (ResultSet result = statement.executeQuery()) {

                return result.next();
            }
        }
    }

    static void transfer(
            int source,
            int target,
            int qty) throws SQLException {

        if (qty <= 0 || source == target) {

            throw new IllegalArgumentException(
                    "Invalid transfer request"
            );
        }

        try (Connection connection = connect()) {

            connection.setAutoCommit(false);

            try {

                // Always determine a consistent locking order.

                int firstId = Math.min(source, target);
                int secondId = Math.max(source, target);

                // Acquire locks in ascending warehouse ID order.

                boolean firstExists =
                        lockStockRow(connection, firstId);

                boolean secondExists =
                        lockStockRow(connection, secondId);

                boolean sourceExists =
                        source == firstId
                                ? firstExists
                                : secondExists;

                boolean targetExists =
                        target == firstId
                                ? firstExists
                                : secondExists;

                if (!sourceExists) {

                    throw new SQLException("Debit failed");
                }

                if (!targetExists) {

                    throw new SQLException("Credit failed");
                }

                // Debit source inventory.

                if (update(
                        connection,
                        "UPDATE stock SET qty = qty - ? " +
                                "WHERE id = ? AND qty >= ?",
                        qty, source, qty) != 1) {

                    throw new SQLException("Debit failed");
                }

                // Credit destination inventory.

                if (update(
                        connection,
                        "UPDATE stock SET qty = qty + ? " +
                                "WHERE id = ?",
                        qty, target) != 1) {

                    throw new SQLException("Credit failed");
                }

                connection.commit();

            } catch (SQLException | RuntimeException exception) {

                try {

                    connection.rollback();

                } catch (SQLException rollbackException) {

                    exception.addSuppressed(
                            rollbackException
                    );
                }

                throw exception;
            }
        }
    }

}
