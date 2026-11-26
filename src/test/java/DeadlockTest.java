
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class DeadlockTest {

    private void resetStock() throws SQLException {

        try (Connection connection = Cases.connect();
             Statement statement = connection.createStatement()) {

            assertEquals(
                    "portfolio_test",
                    connection.getCatalog()
            );

            statement.execute("DROP TABLE IF EXISTS stock");

            statement.execute(
                    "CREATE TABLE stock (" +
                            "id INTEGER PRIMARY KEY, " +
                            "qty INTEGER NOT NULL CHECK (qty >= 0))"
            );

            statement.execute(
                    "INSERT INTO stock VALUES " +
                            "(1, 1000), (2, 1000)"
            );
        }
    }

    private int scalar(String sql) throws SQLException {

        try (Connection connection = Cases.connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {

            assertTrue(result.next());

            return result.getInt(1);
        }
    }

    private String executeTransfer(
            int source,
            int target,
            CyclicBarrier barrier) throws Exception {

        try (Connection connection = Cases.connect()) {

            connection.setAutoCommit(false);

            try {

                Cases.update(
                        connection,
                        "SET LOCAL statement_timeout = '15s'"
                );

                assertEquals(
                        1,
                        Cases.update(
                                connection,
                                "UPDATE stock SET qty = qty - ? " +
                                        "WHERE id = ? AND qty >= ?",
                                10, source, 10
                        )
                );

                System.out.printf(
                        "Transfer %d -> %d: Source locked%n",
                        source, target
                );

                // Both transactions must acquire their
                // source locks before attempting credit.

                barrier.await(10, TimeUnit.SECONDS);

                assertEquals(
                        1,
                        Cases.update(
                                connection,
                                "UPDATE stock SET qty = qty + ? " +
                                        "WHERE id = ?",
                                10, target
                        )
                );

                connection.commit();

                System.out.printf(
                        "Transfer %d -> %d: COMMITTED%n",
                        source, target
                );

                return "COMMITTED";

            } catch (SQLException exception) {

                connection.rollback();

                if ("40P01".equals(exception.getSQLState())) {

                    System.out.printf(
                            "Transfer %d -> %d: " +
                                    "DEADLOCK DETECTED, SQLSTATE=%s, " +
                                    "ROLLBACK SUCCESSFUL%n",
                            source,
                            target,
                            exception.getSQLState()
                    );

                    return "DEADLOCK";
                }

                throw exception;

            } catch (Exception | AssertionError exception) {

                connection.rollback();

                throw exception;
            }
        }
    }

    @Test
    void reproduceDeadlockAndVerifyRollback()
            throws Exception {

        resetStock();

        CyclicBarrier barrier = new CyclicBarrier(2);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {

            Callable<String> transferA =
                    () -> executeTransfer(1, 2, barrier);

            Callable<String> transferB =
                    () -> executeTransfer(2, 1, barrier);

            Future<String> resultA =
                    executor.submit(transferA);

            Future<String> resultB =
                    executor.submit(transferB);

            String outcomeA =
                    resultA.get(40, TimeUnit.SECONDS);

            String outcomeB =
                    resultB.get(40, TimeUnit.SECONDS);

            System.out.println(
                    "Transaction A: " + outcomeA
            );

            System.out.println(
                    "Transaction B: " + outcomeB
            );

            // Exactly one transaction must commit.
            // The other must encounter a deadlock.

            assertTrue(
                    ("COMMITTED".equals(outcomeA)
                            && "DEADLOCK".equals(outcomeB))
                            ||
                            ("DEADLOCK".equals(outcomeA)
                                    && "COMMITTED".equals(outcomeB))
            );

            int stockA = scalar(
                    "SELECT qty FROM stock WHERE id = 1"
            );

            int stockB = scalar(
                    "SELECT qty FROM stock WHERE id = 2"
            );

            if ("COMMITTED".equals(outcomeA)) {

                assertEquals(990, stockA);
                assertEquals(1010, stockB);

            } else {

                assertEquals(1010, stockA);
                assertEquals(990, stockB);
            }

            assertEquals(2000, stockA + stockB);

            assertEquals(
                    0,
                    scalar(
                            "SELECT COUNT(*) FROM stock WHERE qty < 0"
                    )
            );

            assertEquals(
                    2,
                    scalar("SELECT COUNT(*) FROM stock")
            );

            System.out.printf(
                    "Final stock: A=%d, B=%d, Total=%d%n",
                    stockA,
                    stockB,
                    stockA + stockB
            );

        } finally {

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            30, TimeUnit.SECONDS
                    )
            );
        }
    }
}
