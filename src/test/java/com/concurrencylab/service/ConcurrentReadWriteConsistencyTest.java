
package com.concurrencylab.service;

import com.concurrencylab.enums.RequestStatus;
import com.concurrencylab.model.Enrollment;
import com.concurrencylab.model.LabGroup;
import com.concurrencylab.model.Module;
import com.concurrencylab.model.Student;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrentReadWriteConsistencyTest {

    @Test
    void shouldMaintainConsistentSnapshotsDuringConcurrentReadsAndWrites()
            throws Exception {

        EnrollmentService service = new EnrollmentService();

        Module module = new Module(
                "SE301", "Concurrent Programming", 20, 0);

        LabGroup labGroup = new LabGroup(
                "LAB30", "SE301", "Monday 9-11", 20);

        service.registerModule(module);
        service.registerLabGroup(labGroup);
        service.openEnrollment("SE301");

        // Register 20 students
        for (int i = 1; i <= 20; i++) {
            service.registerStudent(
                    new Student("S" + i, "Student " + i));
        }

        int numberOfReaders = 4;
        int numberOfWriters = 4;
        int operationsPerStudent = 100;

        ExecutorService executor = Executors.newFixedThreadPool(
                numberOfReaders + numberOfWriters);

        CountDownLatch startSignal = new CountDownLatch(1);
        AtomicBoolean writersFinished = new AtomicBoolean(false);
        AtomicLong snapshotsRead = new AtomicLong(0);

        try {
            List<Future<?>> readerTasks = new java.util.ArrayList<>();

            for (int i = 0; i < numberOfReaders; i++) {

                readerTasks.add(executor.submit(() -> {
                    startSignal.await();

                    while (!writersFinished.get()) {

                        List<Enrollment> snapshot = service.getAllEnrollments();

                        validateSnapshot(snapshot);

                        snapshotsRead.incrementAndGet();
                    }

                    validateSnapshot(service.getAllEnrollments());

                    return null;
                }));
            }

            List<Future<?>> writerTasks = new java.util.ArrayList<>();

            for (int writer = 0; writer < numberOfWriters; writer++) {

                final int firstStudent = writer * 5 + 1;

                writerTasks.add(executor.submit(() -> {
                    startSignal.await();

                    for (int i = 0; i < 5; i++) {

                        String studentId = "S" + (firstStudent + i);

                        for (int operation = 0; operation < operationsPerStudent; operation++) {

                            RequestStatus enrollmentResult = service.enrollStudent(
                                    studentId,
                                    "SE301",
                                    "LAB30",
                                    false);

                            assertEquals(
                                    RequestStatus.SUCCESS,
                                    enrollmentResult);

                            RequestStatus withdrawalResult = service.dropEnrollment(
                                    studentId,
                                    "SE301");

                            assertEquals(
                                    RequestStatus.SUCCESS,
                                    withdrawalResult);
                        }
                    }

                    return null;
                }));
            }

            startSignal.countDown();

            for (Future<?> task : writerTasks) {
                task.get(30, TimeUnit.SECONDS);
            }

            writersFinished.set(true);

            for (Future<?> task : readerTasks) {
                task.get(30, TimeUnit.SECONDS);
            }

            assertTrue(
                    snapshotsRead.get() > 0,
                    "Readers should have retrieved enrollment snapshots");

            assertEquals(0, service.getAllEnrollments().size());

            assertEquals(0, module.getEnrolledCount());
            assertEquals(0, labGroup.getAllocatedPlaces());

        } finally {
            writersFinished.set(true);
            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(10, TimeUnit.SECONDS),
                    "Executor should terminate successfully");
        }
    }

    private void validateSnapshot(List<Enrollment> snapshot) {

        assertNotNull(snapshot);

        Set<String> enrollmentIds = new HashSet<>();
        Set<String> studentModuleKeys = new HashSet<>();

        for (Enrollment enrollment : snapshot) {

            assertNotNull(enrollment);
            assertNotNull(enrollment.getEnrollmentId());
            assertNotNull(enrollment.getStudent());
            assertNotNull(enrollment.getModuleCode());
            assertNotNull(enrollment.getLabGroupId());
            assertTrue(
                    enrollmentIds.add(enrollment.getEnrollmentId()),
                    "Duplicate enrollment ID detected");

            String key = enrollment.getStudent().getStudentId()
                    + "-" + enrollment.getModuleCode();

            assertTrue(
                    studentModuleKeys.add(key),
                    "Duplicate student-module enrollment detected");
        }
    }
}
