
package com.concurrencylab.concurrent.worker;

import com.concurrencylab.concurrent.producerconsumer.RequestBuffer;
import com.concurrencylab.model.EnrollmentRequest;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

public class EnrollmentRequestProducer implements Runnable {

    private final RequestBuffer<EnrollmentRequest> requestBuffer;
    private final List<EnrollmentRequest> requests;

    private final AtomicLong producedRequestCount;

    public EnrollmentRequestProducer(
            RequestBuffer<EnrollmentRequest> requestBuffer,
            List<EnrollmentRequest> requests) {

        this.requestBuffer = Objects.requireNonNull(
                requestBuffer, "Request buffer cannot be null");

        this.requests = List.copyOf(
                Objects.requireNonNull(
                        requests, "Requests cannot be null"));

        this.producedRequestCount = new AtomicLong(0);
    }

    @Override
    public void run() {

        for (EnrollmentRequest request : requests) {

            if (Thread.currentThread().isInterrupted()) {
                break;
            }

            try {
                // Submit the enrollment request to the buffer
                requestBuffer.put(request);

                // Count only successfully submitted requests
                producedRequestCount.incrementAndGet();

            } catch (InterruptedException exception) {

                // Restore the interrupted status and stop producing
                Thread.currentThread().interrupt();
                break;

            } catch (IllegalStateException exception) {

                // Stop if the request buffer has been shut down
                break;
            }
        }
    }

    public long getProducedRequestCount() {
        return producedRequestCount.get();
    }
}
