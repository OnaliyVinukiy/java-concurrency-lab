
package com.concurrencylab.concurrent.worker;

import com.concurrencylab.concurrent.producerconsumer.RequestBuffer;
import com.concurrencylab.model.EnrollmentRequest;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

public class EnrollmentRequestConsumer implements Runnable {

    private final RequestBuffer<EnrollmentRequest> requestBuffer;
    private final EnrollmentRequestProcessor requestProcessor;

    private final AtomicLong processedRequestCount;
    private final AtomicLong failedRequestCount;

    public EnrollmentRequestConsumer(
            RequestBuffer<EnrollmentRequest> requestBuffer,
            EnrollmentRequestProcessor requestProcessor) {

        this.requestBuffer = Objects.requireNonNull(
                requestBuffer, "Request buffer cannot be null");

        this.requestProcessor = Objects.requireNonNull(
                requestProcessor, "Request processor cannot be null");

        this.processedRequestCount = new AtomicLong(0);
        this.failedRequestCount = new AtomicLong(0);
    }

    @Override
    public void run() {

        while (!Thread.currentThread().isInterrupted()) {

            try {
                EnrollmentRequest request = requestBuffer.take();

                // Stop when the buffer is shut down and empty.
                if (request == null) {
                    break;
                }

                try {
                    // Process the enrollment request.
                    requestProcessor.process(request);

                    processedRequestCount.incrementAndGet();

                } catch (RuntimeException exception) {

                    // Record the failed request without terminating the consumer thread
                    failedRequestCount.incrementAndGet();

                    System.err.println(
                            "Failed to process enrollment request for student "
                                    + request.getStudent().getStudentId()
                                    + ": " + exception.getMessage());
                }

            } catch (InterruptedException exception) {

                // Restore the interrupted status and stop the consumer
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public long getProcessedRequestCount() {
        return processedRequestCount.get();
    }

    public long getFailedRequestCount() {
        return failedRequestCount.get();
    }
}
