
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

class ConcurrencyTest {

    private void resetClaimTable() throws SQLException {

        try (Connection connection = Cases.connect();
             Statement statement = connection.createStatement()) {

            statement.execute("DROP TABLE IF EXISTS claim");

            statement.execute(
                    "CREATE TABLE claim (" +
                            "id BIGSERIAL PRIMARY KEY, " +
                            "serial TEXT NOT NULL, " +
                            "status TEXT NOT NULL)"
            );

            statement.execute(
                    "CREATE UNIQUE INDEX uq_open_claim " +
                            "ON claim(serial) WHERE status = 'OPEN'"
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

    private int executeConcurrentRequests(
            int requestCount,
            boolean sameSerial) throws Exception {

        int threadCount = Math.min(requestCount, 20);

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch ready =
                new CountDownLatch(threadCount);

        CountDownLatch start =
                new CountDownLatch(1);

        List<Future<Integer>> results = new ArrayList<>();

        try {

            for (int i = 0; i < requestCount; i++) {

                final String serial = sameSerial
                        ? "DEVICE-001"
                        : "DEVICE-" + i;

                Callable<Integer> task = () -> {

                    ready.countDown();

                    if (!start.await(30, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Start signal timed out"
                        );
                    }

                    return Cases.insertOpen(serial);
                };

                results.add(executor.submit(task));
            }

            assertTrue(
                    ready.await(30, TimeUnit.SECONDS),
                    "Worker threads were not ready"
            );

            long startTime = System.nanoTime();

            start.countDown();

            int successfulRequests = 0;

            for (Future<Integer> result : results) {
                successfulRequests +=
                        result.get(60, TimeUnit.SECONDS);
            }

            double elapsedMs =
                    (System.nanoTime() - startTime) / 1_000_000.0;

            System.out.printf(
                    "Requests: %d, Workers: %d, Created: %d, " +
                            "Duplicates prevented: %d, Time: %.3f ms%n",
                    requestCount,
                    threadCount,
                    successfulRequests,
                    requestCount - successfulRequests,
                    elapsedMs
            );

            return successfulRequests;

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
    void tenRequestsSameSerial() throws Exception {

        resetClaimTable();

        assertEquals(1, executeConcurrentRequests(10, true));

        assertEquals(
                1,
                scalar("SELECT COUNT(*) FROM claim")
        );
    }

    @Test
    void fiftyRequestsSameSerial() throws Exception {

        resetClaimTable();

        assertEquals(1, executeConcurrentRequests(50, true));

        assertEquals(
                1,
                scalar("SELECT COUNT(*) FROM claim")
        );
    }

    @Test
    void hundredRequestsSameSerial() throws Exception {

        resetClaimTable();

        assertEquals(1, executeConcurrentRequests(100, true));

        assertEquals(
                1,
                scalar("SELECT COUNT(*) FROM claim")
        );
    }

    @Test
    void hundredRequestsDifferentSerials() throws Exception {

        resetClaimTable();

        assertEquals(100, executeConcurrentRequests(100, false));

        assertEquals(
                100,
                scalar("SELECT COUNT(*) FROM claim")
        );

        assertEquals(
                100,
                scalar("SELECT COUNT(DISTINCT serial) FROM claim")
        );
    }

    @Test
    void newClaimAfterClosingExistingClaim() throws Exception {

        resetClaimTable();

        assertEquals(1, executeConcurrentRequests(50, true));

        try (Connection connection = Cases.connect()) {

            assertEquals(
                    1,
                    Cases.update(
                            connection,
                            "UPDATE claim SET status = 'CLOSED' " +
                                    "WHERE serial = ? AND status = 'OPEN'",
                            "DEVICE-001"
                    )
            );
        }

        assertEquals(1, executeConcurrentRequests(50, true));

        assertEquals(
                1,
                scalar("SELECT COUNT(*) FROM claim " +
                        "WHERE status = 'OPEN'")
        );

        assertEquals(
                1,
                scalar("SELECT COUNT(*) FROM claim " +
                        "WHERE status = 'CLOSED'")
        );

        assertEquals(
                2,
                scalar("SELECT COUNT(*) FROM claim")
        );
    }
}
