
package com.concurrencylab.concurrent.worker;

import com.concurrencylab.concurrent.producerconsumer.MonitorRequestBuffer;
import com.concurrencylab.model.EnrollmentRequest;
import com.concurrencylab.model.Student;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnrollmentRequestProducerTest {

    @Test
    void shouldProduceEnrollmentRequests() throws InterruptedException {

        MonitorRequestBuffer<EnrollmentRequest> buffer = new MonitorRequestBuffer<>(5);

        Student student1 = new Student("S001", "Alice");
        Student student2 = new Student("S002", "Bob");

        EnrollmentRequest request1 = new EnrollmentRequest(
                student1, "SE101", "LAB01", false);

        EnrollmentRequest request2 = new EnrollmentRequest(
                student2, "SE101", "LAB01", false);

        EnrollmentRequestProducer producer = new EnrollmentRequestProducer(
                buffer, List.of(request1, request2));

        Thread producerThread = new Thread(producer);

        producerThread.start();
        producerThread.join(2000);

        assertFalse(producerThread.isAlive());
        assertEquals(2, producer.getProducedRequestCount());
        assertEquals(2, buffer.size());
    }

    @Test
    void shouldStopWhenBufferIsShutdown() {

        MonitorRequestBuffer<EnrollmentRequest> buffer = new MonitorRequestBuffer<>(5);

        buffer.shutdown();

        EnrollmentRequest request = new EnrollmentRequest(
                new Student("S003", "Charlie"),
                "SE101",
                "LAB01",
                false);

        EnrollmentRequestProducer producer = new EnrollmentRequestProducer(
                buffer, List.of(request));

        assertDoesNotThrow(producer::run);

        assertEquals(0, producer.getProducedRequestCount());
        assertEquals(0, buffer.size());
    }

    @Test
    void shouldStopWhenInterrupted() throws InterruptedException {

        MonitorRequestBuffer<EnrollmentRequest> buffer = new MonitorRequestBuffer<>(1);

        EnrollmentRequest request1 = new EnrollmentRequest(
                new Student("S004", "David"),
                "SE101",
                "LAB01",
                false);

        EnrollmentRequest request2 = new EnrollmentRequest(
                new Student("S005", "Emma"),
                "SE101",
                "LAB01",
                false);

        EnrollmentRequestProducer producer = new EnrollmentRequestProducer(
                buffer, List.of(request1, request2));

        Thread producerThread = new Thread(producer);

        buffer.put(request1);

        producerThread.start();

        long deadline = System.currentTimeMillis() + 2000;

        while (producerThread.getState() != Thread.State.WAITING
                && System.currentTimeMillis() < deadline) {
            Thread.yield();
        }

        producerThread.interrupt();
        producerThread.join(2000);

        assertFalse(producerThread.isAlive());
        assertEquals(0, producer.getProducedRequestCount());
        assertEquals(1, buffer.size());
    }
}
