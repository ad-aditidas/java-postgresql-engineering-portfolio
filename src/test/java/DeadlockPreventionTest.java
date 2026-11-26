
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.ArrayList;
import java.util.List;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class DeadlockPreventionTest {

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
             Statement statement =
                     connection.createStatement();
             ResultSet result =
                     statement.executeQuery(sql)) {

            assertTrue(result.next());

            return result.getInt(1);
        }
    }

    @Test
    void bidirectionalTransfersWithoutDeadlock()
            throws Exception {

        resetStock();

        int requestCount = 100;
        int workerCount = 20;
        int transferQty = 5;

        ExecutorService executor =
                Executors.newFixedThreadPool(workerCount);

        CountDownLatch ready =
                new CountDownLatch(workerCount);

        CountDownLatch start =
                new CountDownLatch(1);

        List<Future<Boolean>> results =
                new ArrayList<>();

        try {

            for (int i = 0; i < requestCount; i++) {

                final int source =
                        i % 2 == 0 ? 1 : 2;

                final int target =
                        i % 2 == 0 ? 2 : 1;

                results.add(executor.submit(() -> {

                    ready.countDown();

                    if (!start.await(
                            30, TimeUnit.SECONDS)) {

                        throw new IllegalStateException(
                                "Start signal timed out"
                        );
                    }

                    // Any SQLException, including a
                    // deadlock, must fail this test.

                    Cases.transfer(
                            source,
                            target,
                            transferQty
                    );

                    return true;
                }));
            }

            assertTrue(
                    ready.await(30, TimeUnit.SECONDS),
                    "Workers were not ready"
            );

            long startTime = System.nanoTime();

            start.countDown();

            int successful = 0;

            for (Future<Boolean> result : results) {

                if (result.get(
                        60, TimeUnit.SECONDS)) {

                    successful++;
                }
            }

            double elapsedMs =
                    (System.nanoTime() - startTime)
                            / 1_000_000.0;

            assertEquals(100, successful);

            int stockA = scalar(
                    "SELECT qty FROM stock WHERE id = 1"
            );

            int stockB = scalar(
                    "SELECT qty FROM stock WHERE id = 2"
            );

            assertEquals(1000, stockA);
            assertEquals(1000, stockB);

            assertEquals(
                    2000,
                    scalar("SELECT SUM(qty) FROM stock")
            );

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
                    "Bidirectional transfers: %d%n" +
                            "Workers: %d%n" +
                            "Successful transfers: %d%n" +
                            "Deadlocks: 0%n" +
                            "Final warehouse 1 stock: %d%n" +
                            "Final warehouse 2 stock: %d%n" +
                            "Total inventory: %d%n" +
                            "Execution time: %.3f ms%n",
                    requestCount,
                    workerCount,
                    successful,
                    stockA,
                    stockB,
                    stockA + stockB,
                    elapsedMs
            );

        } finally {

            start.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            30, TimeUnit.SECONDS
                    ),
                    "Executor did not terminate"
            );
        }
    }
}
