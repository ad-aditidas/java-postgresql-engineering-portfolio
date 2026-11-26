
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.ArrayList;
import java.util.List;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class InventoryConcurrencyTest {

    private void resetStock(int sourceQty, int targetQty)
            throws SQLException {

        try (Connection connection = Cases.connect();
             Statement statement = connection.createStatement()) {

            // Only use the dedicated disposable test database.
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

            Cases.update(
                    connection,
                    "INSERT INTO stock VALUES (?, ?), (?, ?)",
                    1, sourceQty, 2, targetQty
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

    private void verifyStock(
            int expectedSource,
            int expectedTarget,
            int expectedTotal) throws SQLException {

        assertEquals(
                expectedSource,
                scalar("SELECT qty FROM stock WHERE id = 1")
        );

        assertEquals(
                expectedTarget,
                scalar("SELECT qty FROM stock WHERE id = 2")
        );

        assertEquals(
                expectedTotal,
                scalar("SELECT SUM(qty) FROM stock")
        );

        assertEquals(
                0,
                scalar("SELECT COUNT(*) FROM stock WHERE qty < 0")
        );

        assertEquals(
                2,
                scalar("SELECT COUNT(*) FROM stock")
        );
    }

    private int executeConcurrentTransfers(
            int requestCount,
            Callable<Boolean> transferTask) throws Exception {

        int threadCount = Math.min(requestCount, 20);

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch ready =
                new CountDownLatch(threadCount);

        CountDownLatch start =
                new CountDownLatch(1);

        List<Future<Boolean>> results = new ArrayList<>();

        try {

            for (int i = 0; i < requestCount; i++) {

                results.add(executor.submit(() -> {

                    ready.countDown();

                    if (!start.await(30, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Start signal timed out"
                        );
                    }

                    return transferTask.call();
                }));
            }

            assertTrue(
                    ready.await(30, TimeUnit.SECONDS),
                    "Worker threads were not ready"
            );

            long startTime = System.nanoTime();

            start.countDown();

            int successful = 0;

            for (Future<Boolean> result : results) {

                if (result.get(60, TimeUnit.SECONDS)) {
                    successful++;
                }
            }

            double elapsedMs =
                    (System.nanoTime() - startTime) / 1_000_000.0;

            System.out.printf(
                    "Transfers: %d, Workers: %d, " +
                            "Successful: %d, Rejected: %d, " +
                            "Time: %.3f ms%n",
                    requestCount,
                    threadCount,
                    successful,
                    requestCount - successful,
                    elapsedMs
            );

            return successful;

        } finally {

            start.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(30, TimeUnit.SECONDS),
                    "Executor did not terminate"
            );
        }
    }

    @Test
    void concurrentTransfersWithoutLostUpdates()
            throws Exception {

        resetStock(1000, 0);

        int successful = executeConcurrentTransfers(
                100,
                () -> {
                    Cases.transfer(1, 2, 5);
                    return true;
                }
        );

        assertEquals(100, successful);

        verifyStock(500, 500, 1000);
    }

    @Test
    void concurrentTransfersWithInsufficientStock()
            throws Exception {

        resetStock(100, 0);

        int successful = executeConcurrentTransfers(
                100,
                () -> {

                    try {

                        Cases.transfer(1, 2, 5);

                        return true;

                    } catch (SQLException exception) {

                        if ("Debit failed".equals(
                                exception.getMessage())
                                && exception.getSQLState() == null
                                && exception.getSuppressed().length == 0) {

                            return false;
                        }

                        throw exception;
                    }
                }
        );

        assertEquals(20, successful);

        verifyStock(0, 100, 100);
    }

    @Test
    void concurrentTransfersToMissingDestination()
            throws Exception {

        resetStock(1000, 0);

        int successful = executeConcurrentTransfers(
                50,
                () -> {

                    try {

                        Cases.transfer(1, 99, 5);

                        return true;

                    } catch (SQLException exception) {

                        if ("Credit failed".equals(
                                exception.getMessage())
                                && exception.getSQLState() == null
                                && exception.getSuppressed().length == 0) {

                            return false;
                        }

                        throw exception;
                    }
                }
        );

        assertEquals(0, successful);

        verifyStock(1000, 0, 1000);
    }

    @Test
    void concurrentValidAndInvalidTransfers()
            throws Exception {

        resetStock(1000, 0);

        java.util.concurrent.atomic.AtomicInteger counter =
                new java.util.concurrent.atomic.AtomicInteger();

        int successful = executeConcurrentTransfers(
                100,
                () -> {

                    int request = counter.getAndIncrement();

                    if (request % 2 == 0) {

                        Cases.transfer(1, 2, 5);

                        return true;
                    }

                    try {

                        Cases.transfer(1, 99, 5);

                        return true;

                    } catch (SQLException exception) {

                        if ("Credit failed".equals(
                                exception.getMessage())
                                && exception.getSQLState() == null
                                && exception.getSuppressed().length == 0) {

                            return false;
                        }

                        throw exception;
                    }
                }
        );

        assertEquals(50, successful);

        verifyStock(750, 250, 1000);
    }

    @Test
    void invalidTransferQuantityIsRejected()
            throws Exception {

        resetStock(100, 0);

        assertThrows(
                IllegalArgumentException.class,
                () -> Cases.transfer(1, 2, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> Cases.transfer(1, 2, -5)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> Cases.transfer(1, 1, 5)
        );

        verifyStock(100, 0, 100);
    }
}
