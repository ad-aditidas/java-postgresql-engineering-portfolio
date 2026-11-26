
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class TransactionRollbackTest {

    private void resetStock() throws SQLException {

        try (Connection connection = Cases.connect();
             Statement statement =
                     connection.createStatement()) {

            assertEquals(
                    "portfolio_test",
                    connection.getCatalog()
            );

            statement.execute(
                    "DROP TABLE IF EXISTS stock"
            );

            statement.execute(
                    "CREATE TABLE stock (" +
                            "id INTEGER PRIMARY KEY, " +
                            "qty INTEGER NOT NULL, " +
                            "capacity INTEGER NOT NULL, " +
                            "CONSTRAINT valid_stock " +
                            "CHECK (qty >= 0 AND qty <= capacity))"
            );

            statement.execute(
                    "INSERT INTO stock " +
                            "(id, qty, capacity) VALUES " +
                            "(1, 100, 100), (2, 95, 100)"
            );
        }
    }

    private int scalar(String sql) throws SQLException {

        try (Connection connection = Cases.connect();
             Statement statement =
                     connection.createStatement();
             ResultSet result =
                     statement.executeQuery(sql)) {

            assertTrue(result.next());

            return result.getInt(1);
        }
    }

    @Test
    void creditConstraintViolationRollsBackDebit()
            throws Exception {

        resetStock();

        // Verify initial inventory.

        assertEquals(
                100,
                scalar("SELECT qty FROM stock WHERE id = 1")
        );

        assertEquals(
                95,
                scalar("SELECT qty FROM stock WHERE id = 2")
        );

        // Debit succeeds, but credit exceeds capacity.

        SQLException exception = assertThrows(
                SQLException.class,
                () -> Cases.transfer(1, 2, 10)
        );

        assertEquals(
                "23514",
                exception.getSQLState()
        );

        assertEquals(
                0,
                exception.getSuppressed().length,
                "Unexpected rollback or resource-close failure"
        );

        System.out.println(
                "Credit operation rejected: SQLSTATE="
                        + exception.getSQLState()
        );

        // Verify original balances after rollback.

        assertEquals(
                100,
                scalar("SELECT qty FROM stock WHERE id = 1")
        );

        assertEquals(
                95,
                scalar("SELECT qty FROM stock WHERE id = 2")
        );

        assertEquals(
                195,
                scalar("SELECT SUM(qty) FROM stock")
        );

        System.out.println(
                "Rollback verified: A=100, B=95, Total=195"
        );

        // Verify a subsequent valid transfer succeeds.

        Cases.transfer(1, 2, 5);

        assertEquals(
                95,
                scalar("SELECT qty FROM stock WHERE id = 1")
        );

        assertEquals(
                100,
                scalar("SELECT qty FROM stock WHERE id = 2")
        );

        assertEquals(
                195,
                scalar("SELECT SUM(qty) FROM stock")
        );

        System.out.println(
                "Subsequent transfer successful: " +
                        "A=95, B=100, Total=195"
        );
    }
}
