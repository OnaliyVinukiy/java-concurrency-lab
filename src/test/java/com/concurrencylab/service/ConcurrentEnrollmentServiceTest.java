
package com.concurrencylab.service;

import com.concurrencylab.enums.RequestStatus;
import com.concurrencylab.model.LabGroup;
import com.concurrencylab.model.Module;
import com.concurrencylab.model.Student;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrentEnrollmentServiceTest {

    @Test
    void shouldPreventOverAllocationDuringConcurrentEnrollments()
            throws Exception {

        EnrollmentService service = new EnrollmentService();

        Module module = new Module(
                "SE201", "Concurrent Systems", 3, 7);

        LabGroup labGroup = new LabGroup(
                "LAB20", "SE201", "Monday 9-11", 3);

        service.registerModule(module);
        service.registerLabGroup(labGroup);

        int studentCount = 10;

        for (int i = 1; i <= studentCount; i++) {
            service.registerStudent(
                    new Student("S" + i, "Student " + i));
        }

        service.openEnrollment("SE201");

        ExecutorService executor = Executors.newFixedThreadPool(studentCount);

        CountDownLatch startSignal = new CountDownLatch(1);

        List<Future<RequestStatus>> futures = new ArrayList<>();

        try {
            for (int i = 1; i <= studentCount; i++) {

                final String studentId = "S" + i;

                Future<RequestStatus> future = executor.submit(() -> {

                    startSignal.await();

                    return service.enrollStudent(
                            studentId,
                            "SE201",
                            "LAB20",
                            false);
                });

                futures.add(future);
            }

            // Release all enrollment requests simultaneously.
            startSignal.countDown();

            int successfulEnrollments = 0;
            int waitlistedStudents = 0;
            int rejectedRequests = 0;

            for (Future<RequestStatus> future : futures) {

                RequestStatus result = future.get(
                        5, TimeUnit.SECONDS);

                if (result == RequestStatus.SUCCESS) {
                    successfulEnrollments++;

                } else if (result == RequestStatus.WAITLISTED) {
                    waitlistedStudents++;

                } else if (result == RequestStatus.REJECTED) {
                    rejectedRequests++;
                }
            }

            assertEquals(3, successfulEnrollments);
            assertEquals(7, waitlistedStudents);
            assertEquals(0, rejectedRequests);

            assertEquals(3, service.getAllEnrollments().size());
            assertEquals(3, module.getEnrollments().size());
            assertEquals(3, labGroup.getAllocatedPlaces());

            assertEquals(7, service.getWaitlist("SE201").size());

        } finally {
            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(5, TimeUnit.SECONDS),
                    "Executor should terminate");
        }
    }

    @Test
    void shouldPreventDuplicateEnrollmentsUnderConcurrency()
            throws Exception {

        EnrollmentService service = new EnrollmentService();

        Module module = new Module(
                "SE202", "Distributed Systems", 5, 5);

        LabGroup labGroup = new LabGroup(
                "LAB21", "SE202", "Tuesday 9-11", 5);

        service.registerModule(module);
        service.registerLabGroup(labGroup);

        service.registerStudent(
                new Student("S100", "Test Student"));

        service.openEnrollment("SE202");

        int requestCount = 10;

        ExecutorService executor = Executors.newFixedThreadPool(requestCount);

        CountDownLatch startSignal = new CountDownLatch(1);

        List<Future<RequestStatus>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < requestCount; i++) {

                Future<RequestStatus> future = executor.submit(() -> {

                    startSignal.await();

                    return service.enrollStudent(
                            "S100",
                            "SE202",
                            "LAB21",
                            false);
                });

                futures.add(future);
            }

            startSignal.countDown();

            int successfulEnrollments = 0;
            int rejectedRequests = 0;

            for (Future<RequestStatus> future : futures) {

                RequestStatus result = future.get(
                        5, TimeUnit.SECONDS);

                if (result == RequestStatus.SUCCESS) {
                    successfulEnrollments++;

                } else if (result == RequestStatus.REJECTED) {
                    rejectedRequests++;
                }
            }

            assertEquals(1, successfulEnrollments);
            assertEquals(9, rejectedRequests);

            assertEquals(1, service.getAllEnrollments().size());
            assertEquals(1, module.getEnrollments().size());
            assertEquals(1, labGroup.getAllocatedPlaces());

        } finally {
            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(5, TimeUnit.SECONDS),
                    "Executor should terminate");
        }
    }
}
