package lld.cache.fifo;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class FIFOCacheTest {

    public static void main(String[] args) throws Exception {

        testStoreAndRetrieve();
        testUpdateExistingKey();
        testFifoEviction();
        testReadDoesNotChangeFifoOrder();
        testRemove();
        testInsertAfterRemove();
        testInvalidCapacity();
        testConcurrentAccess();

        System.out.println("\nAll tests completed!");
    }

    private static void testStoreAndRetrieve() {
        FIFOCache<Integer, String> cache = new FIFOCache<>(3);

        cache.put(1, "A");

        assertEquals("A", cache.get(1), "Store and retrieve");

        System.out.println("PASS: Store and retrieve");
    }

    private static void testUpdateExistingKey() {
        FIFOCache<Integer, String> cache = new FIFOCache<>(3);

        cache.put(1, "A");
        cache.put(2, "B");
        cache.put(3, "C");

        cache.put(1, "Updated A");

        assertEquals("Updated A", cache.get(1), "Update existing key");

        cache.put(4, "D");

        assertNull(cache.get(1), "Updated key should retain original FIFO position");

        System.out.println("PASS: Update existing key");
    }

    private static void testFifoEviction() {
        FIFOCache<Integer, String> cache = new FIFOCache<>(3);

        cache.put(1, "A");
        cache.put(2, "B");
        cache.put(3, "C");

        cache.put(4, "D");

        assertNull(cache.get(1), "Oldest key should be evicted");
        assertEquals("B", cache.get(2), "Key 2 should remain");
        assertEquals("C", cache.get(3), "Key 3 should remain");
        assertEquals("D", cache.get(4), "New key should be inserted");

        System.out.println("PASS: FIFO eviction");
    }

    private static void testReadDoesNotChangeFifoOrder() {
        FIFOCache<Integer, String> cache = new FIFOCache<>(3);

        cache.put(1, "A");
        cache.put(2, "B");
        cache.put(3, "C");

        cache.get(1);
        cache.get(2);

        cache.put(4, "D");

        assertNull(cache.get(1), "Read should not change FIFO order");

        System.out.println("PASS: Read does not change FIFO order");
    }

    private static void testRemove() {
        FIFOCache<Integer, String> cache = new FIFOCache<>(3);

        cache.put(1, "A");
        cache.put(2, "B");

        cache.remove(1);

        assertNull(cache.get(1), "Removed key should not exist");
        assertEquals("B", cache.get(2), "Other key should remain");

        System.out.println("PASS: Remove");
    }

    private static void testInsertAfterRemove() {
        FIFOCache<Integer, String> cache = new FIFOCache<>(2);

        cache.put(1, "A");
        cache.put(2, "B");

        cache.remove(1);
        cache.put(3, "C");

        assertEquals("B", cache.get(2), "Key 2 should remain");
        assertEquals("C", cache.get(3), "Key 3 should be inserted");

        System.out.println("PASS: Insert after remove");
    }

    private static void testInvalidCapacity() {
        boolean exceptionThrown = false;

        try {
            new FIFOCache<Integer, String>(0);
        } catch (IllegalArgumentException e) {
            exceptionThrown = true;
        }

        assertTrue(exceptionThrown, "Zero capacity must throw exception");

        System.out.println("PASS: Invalid capacity");
    }

    private static void testConcurrentAccess() throws Exception {

        FIFOCache<Integer, String> cache = new FIFOCache<>(100);

        int threadCount = 20;
        int operationsPerThread = 1000;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger completedOperations = new AtomicInteger();

        try {
            for (int thread = 0; thread < threadCount; thread++) {

                final int threadId = thread;

                executor.submit(() -> {
                    try {
                        startLatch.await();

                        for (int i = 0; i < operationsPerThread; i++) {

                            int key = threadId * operationsPerThread + i;

                            cache.put(key, "Value-" + key);
                            cache.get(key);

                            if (i % 3 == 0) {
                                cache.remove(key);
                            }

                            completedOperations.incrementAndGet();
                        }

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                });
            }

            startLatch.countDown();

            executor.shutdown();

            boolean terminated =
                    executor.awaitTermination(30, TimeUnit.SECONDS);

            assertTrue(terminated, "Threads should complete within timeout");

            assertEquals(
                    threadCount * operationsPerThread,
                    completedOperations.get(),
                    "All operations should complete"
            );

            assertTrue(cache.size() <= 100, "Cache must respect capacity");

            System.out.println("PASS: Concurrent access");
            System.out.println("Completed operations: " +
                    completedOperations.get());
            System.out.println("Final cache size: " + cache.size());

        } finally {
            executor.shutdownNow();
        }
    }

    // Simple assertion helpers

    private static void assertEquals(
            Object expected, Object actual, String message) {

        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(
                    message + " | Expected: " + expected +
                            ", Actual: " + actual
            );
        }
    }

    private static void assertNull(Object actual, String message) {
        if (actual != null) {
            throw new AssertionError(
                    message + " | Expected null, Actual: " + actual
            );
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}

