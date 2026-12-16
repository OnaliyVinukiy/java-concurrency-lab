
package com.concurrencylab.concurrent.worker;

import com.concurrencylab.concurrent.producerconsumer.MonitorRequestBuffer;
import com.concurrencylab.model.EnrollmentRequest;
import com.concurrencylab.model.Student;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ProducerConsumerIntegrationTest {

    @Test
    void shouldProcessAllProducedRequests() throws InterruptedException {

        MonitorRequestBuffer<EnrollmentRequest> buffer = new MonitorRequestBuffer<>(2);

        List<EnrollmentRequest> requests = List.of(
                new EnrollmentRequest(
                        new Student("S001", "Alice"),
                        "SE101", "LAB01", false),

                new EnrollmentRequest(
                        new Student("S002", "Bob"),
                        "SE101", "LAB01", false),

                new EnrollmentRequest(
                        new Student("S003", "Charlie"),
                        "SE101", "LAB01", false),

                new EnrollmentRequest(
                        new Student("S004", "David"),
                        "SE101", "LAB01", false));

        AtomicInteger processedRequests = new AtomicInteger(0);

        EnrollmentRequestProducer producer = new EnrollmentRequestProducer(buffer, requests);

        EnrollmentRequestConsumer consumer = new EnrollmentRequestConsumer(
                buffer,
                request -> processedRequests.incrementAndGet());

        Thread consumerThread = new Thread(consumer);
        Thread producerThread = new Thread(producer);

        consumerThread.start();
        producerThread.start();

        // Wait for the producer to submit all requests
        producerThread.join(5000);

        assertFalse(
                producerThread.isAlive(),
                "Producer should finish submitting requests");

        assertEquals(4, producer.getProducedRequestCount());

        // Shut down the buffer so the consumer exits after draining it
        buffer.shutdown();

        consumerThread.join(5000);

        assertFalse(
                consumerThread.isAlive(),
                "Consumer should terminate after processing all requests");

        assertEquals(4, processedRequests.get());
        assertEquals(4, consumer.getProcessedRequestCount());
        assertEquals(0, consumer.getFailedRequestCount());
        assertEquals(0, buffer.size());
    }
}
