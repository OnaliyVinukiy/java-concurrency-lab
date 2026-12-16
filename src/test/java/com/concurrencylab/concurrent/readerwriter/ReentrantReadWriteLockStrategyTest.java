
package com.concurrencylab.concurrent.readerwriter;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ReentrantReadWriteLockStrategyTest {

    private final ReentrantReadWriteLockStrategy strategy = new ReentrantReadWriteLockStrategy();

    @Test
    void shouldAllowMultipleReadersSimultaneously() throws InterruptedException {

        CountDownLatch readersEntered = new CountDownLatch(2);
        CountDownLatch releaseReaders = new CountDownLatch(1);

        Runnable readerTask = () -> strategy.read(() -> {
            readersEntered.countDown();
            awaitLatch(releaseReaders);
            return null;
        });

        Thread reader1 = new Thread(readerTask);
        Thread reader2 = new Thread(readerTask);

        reader1.start();
        reader2.start();

        assertTrue(
                readersEntered.await(2, TimeUnit.SECONDS),
                "Both readers should enter concurrently");

        releaseReaders.countDown();

        reader1.join(2000);
        reader2.join(2000);

        assertFalse(reader1.isAlive());
        assertFalse(reader2.isAlive());
    }

    @Test
    void shouldPreventWriterFromEnteringWhileReaderIsActive()
            throws InterruptedException {

        CountDownLatch readerEntered = new CountDownLatch(1);
        CountDownLatch releaseReader = new CountDownLatch(1);
        CountDownLatch writerEntered = new CountDownLatch(1);

        Thread reader = new Thread(() -> strategy.read(() -> {
            readerEntered.countDown();
            awaitLatch(releaseReader);
            return null;
        }));

        Thread writer = new Thread(() -> strategy.write(() -> {
            writerEntered.countDown();
            return null;
        }));

        reader.start();

        assertTrue(readerEntered.await(2, TimeUnit.SECONDS));

        writer.start();

        assertFalse(
                writerEntered.await(200, TimeUnit.MILLISECONDS),
                "Writer must wait while a reader holds the read lock");

        releaseReader.countDown();

        assertTrue(
                writerEntered.await(2, TimeUnit.SECONDS),
                "Writer should enter after the reader releases its lock");

        reader.join(2000);
        writer.join(2000);

        assertFalse(reader.isAlive());
        assertFalse(writer.isAlive());
    }

    @Test
    void shouldPreventMultipleWritersFromEnteringSimultaneously()
            throws InterruptedException {

        CountDownLatch firstWriterEntered = new CountDownLatch(1);
        CountDownLatch releaseFirstWriter = new CountDownLatch(1);
        CountDownLatch secondWriterEntered = new CountDownLatch(1);

        Thread writer1 = new Thread(() -> strategy.write(() -> {
            firstWriterEntered.countDown();
            awaitLatch(releaseFirstWriter);
            return null;
        }));

        Thread writer2 = new Thread(() -> strategy.write(() -> {
            secondWriterEntered.countDown();
            return null;
        }));

        writer1.start();

        assertTrue(firstWriterEntered.await(2, TimeUnit.SECONDS));

        writer2.start();

        assertFalse(
                secondWriterEntered.await(200, TimeUnit.MILLISECONDS),
                "Second writer must wait for the first writer");

        releaseFirstWriter.countDown();

        assertTrue(
                secondWriterEntered.await(2, TimeUnit.SECONDS));

        writer1.join(2000);
        writer2.join(2000);

        assertFalse(writer1.isAlive());
        assertFalse(writer2.isAlive());
    }

    @Test
    void shouldReleaseReadLockWhenOperationThrowsException() {

        assertThrows(
                IllegalStateException.class,
                () -> strategy.read(() -> {
                    throw new IllegalStateException("Test exception");
                }));

        assertDoesNotThrow(
                () -> strategy.write(() -> "Write successful"));
    }

    @Test
    void shouldReleaseWriteLockWhenOperationThrowsException() {

        assertThrows(
                IllegalStateException.class,
                () -> strategy.write(() -> {
                    throw new IllegalStateException("Test exception");
                }));

        assertDoesNotThrow(
                () -> strategy.read(() -> "Read successful"));
    }

    private static void awaitLatch(CountDownLatch latch) {
        try {
            latch.await();

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Thread was interrupted", exception);
        }
    }
}
