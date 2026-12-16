package com.concurrencylab.concurrent.worker;

import com.concurrencylab.model.EnrollmentRequest;

@FunctionalInterface
public interface EnrollmentRequestProcessor {

    void process(EnrollmentRequest request);
}