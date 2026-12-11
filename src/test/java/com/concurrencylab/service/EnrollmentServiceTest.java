
package com.concurrencylab.service;

import com.concurrencylab.enums.EnrollmentStatus;
import com.concurrencylab.enums.RequestStatus;
import com.concurrencylab.model.LabGroup;
import com.concurrencylab.model.Module;
import com.concurrencylab.model.Student;
import com.concurrencylab.model.Enrollment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnrollmentServiceTest {

        private EnrollmentService service;
        private Module module;
        private LabGroup labGroup;

        @BeforeEach
        void setUp() {
                service = new EnrollmentService();

                module = new Module("SE101", "Software Engineering", 2, 2);
                labGroup = new LabGroup("LAB01", "SE101", "Monday 9-11", 2);

                service.registerModule(module);
                service.registerLabGroup(labGroup);

                service.registerStudent(new Student("S001", "Student One"));
                service.registerStudent(new Student("S002", "Student Two"));
                service.registerStudent(new Student("S003", "Student Three"));
                service.registerStudent(new Student("S004", "Student Four"));
                service.registerStudent(new Student("S005", "Student Five"));

                service.openEnrollment("SE101");
        }

        // T1: Successful enrollment
        @Test
        void shouldEnrollStudentSuccessfully() {

                RequestStatus result = service.enrollStudent(
                                "S001", "SE101", "LAB01", false);

                assertEquals(RequestStatus.SUCCESS, result);
                assertEquals(1, module.getEnrollments().size());
                assertEquals(1, labGroup.getAllocatedPlaces());
                assertEquals(EnrollmentStatus.ENROLLED,
                                service.getAllEnrollments().get(0).getStatus());
        }

        // T2: Reject enrollment when module enrollment is closed
        @Test
        void shouldRejectEnrollmentWhenModuleIsClosed() {

                service.closeEnrollment("SE101");

                RequestStatus result = service.enrollStudent(
                                "S001", "SE101", "LAB01", false);

                assertEquals(RequestStatus.REJECTED, result);
                assertTrue(module.getEnrollments().isEmpty());
                assertEquals(0, labGroup.getAllocatedPlaces());
        }

        // T3: Prevent duplicate enrollment
        @Test
        void shouldPreventDuplicateEnrollment() {

                service.enrollStudent("S001", "SE101", "LAB01", false);

                RequestStatus secondAttempt = service.enrollStudent(
                                "S001", "SE101", "LAB01", false);

                assertEquals(RequestStatus.REJECTED, secondAttempt);
                assertEquals(1, module.getEnrollments().size());
                assertEquals(1, labGroup.getAllocatedPlaces());
        }

        // T4: Reject enrollment when selected lab is full and do not partially allocate
        // a module seat
        @Test
        void shouldRejectWhenSelectedLabIsFullWithoutPartialAllocation() {

                labGroup.allocatePlace();
                labGroup.allocatePlace();

                RequestStatus result = service.enrollStudent(
                                "S001", "SE101", "LAB01", false);

                assertEquals(RequestStatus.REJECTED, result);
                assertTrue(module.getEnrollments().isEmpty());
                assertEquals(2, labGroup.getAllocatedPlaces());
                assertEquals(2, module.getAvailableSeats());
        }

        // T5: Allow an alternative lab when the student accepts it
        @Test
        void shouldAllocateAlternativeLabWhenAccepted() {

                labGroup.allocatePlace();
                labGroup.allocatePlace();

                LabGroup alternativeLab = new LabGroup(
                                "LAB02", "SE101", "Tuesday 9-11", 2);

                service.registerLabGroup(alternativeLab);

                RequestStatus result = service.enrollStudent(
                                "S001", "SE101", "LAB01", true);

                assertEquals(RequestStatus.SUCCESS, result);
                assertEquals("LAB02",
                                service.getAllEnrollments().get(0).getLabGroupId());
                assertEquals(1, alternativeLab.getAllocatedPlaces());
        }

        // T6: Enforce the bounded waiting list capacity
        @Test
        void shouldEnforceWaitingListLimit() {

                service.enrollStudent("S001", "SE101", "LAB01", false);
                service.enrollStudent("S002", "SE101", "LAB01", false);

                RequestStatus thirdStudent = service.enrollStudent(
                                "S003", "SE101", "LAB01", false);

                RequestStatus fourthStudent = service.enrollStudent(
                                "S004", "SE101", "LAB01", false);

                RequestStatus fifthStudent = service.enrollStudent(
                                "S005", "SE101", "LAB01", false);

                assertEquals(RequestStatus.WAITLISTED, thirdStudent);
                assertEquals(RequestStatus.WAITLISTED, fourthStudent);
                assertEquals(RequestStatus.REJECTED, fifthStudent);

                assertEquals(2, service.getWaitlist("SE101").size());
        }

        // T7: Preserve FIFO order in the waiting list
        @Test
        void shouldPreserveWaitingListFIFOOrder() {

                service.enrollStudent("S001", "SE101", "LAB01", false);
                service.enrollStudent("S002", "SE101", "LAB01", false);
                service.enrollStudent("S003", "SE101", "LAB01", false);
                service.enrollStudent("S004", "SE101", "LAB01", false);

                var waitingStudents = service.getWaitlist("SE101");

                assertEquals(2, waitingStudents.size());

                assertEquals("S003",
                                waitingStudents.get(0).getStudent().getStudentId());

                assertEquals("S004",
                                waitingStudents.get(1).getStudent().getStudentId());
        }

        // T8: Promote the first waiting student after withdrawal
        @Test
        void shouldPromoteFirstWaitingStudentAfterWithdrawal() {

                service.enrollStudent("S001", "SE101", "LAB01", false);
                service.enrollStudent("S002", "SE101", "LAB01", false);

                RequestStatus result = service.dropEnrollment("S001", "SE101");

                assertEquals(RequestStatus.SUCCESS, result);
                assertEquals(1, service.getAllEnrollments().size());
                assertEquals("S002",
                                service.getAllEnrollments().get(0)
                                                .getStudent().getStudentId());
                assertTrue(service.getWaitlist("SE101").isEmpty());
        }

        // T9: Promote a waiting student after module capacity increases
        @Test
        void shouldPromoteWaitingStudentAfterCapacityIncrease() {

                service.enrollStudent("S001", "SE101", "LAB01", false);
                service.enrollStudent("S002", "SE101", "LAB01", false);

                service.increaseModuleCapacity("SE101", 1);

                assertEquals(2, service.getAllEnrollments().size());
                assertTrue(service.getWaitlist("SE101").isEmpty());
        }

        // T10: Do not bypass a blocked waiting list head
        @Test
        void shouldNotBypassBlockedWaitingListHead() {

                // Create a separate module with only one available seat.
                Module secondModule = new Module(
                                "SE102", "Advanced Programming", 1, 2);

                service.registerModule(secondModule);

                LabGroup blockedLab = new LabGroup(
                                "LAB03", "SE102", "Wednesday 9-11", 1);

                LabGroup availableLab = new LabGroup(
                                "LAB04", "SE102", "Thursday 9-11", 1);

                service.registerLabGroup(blockedLab);
                service.registerLabGroup(availableLab);

                service.openEnrollment("SE102");

                blockedLab.allocatePlace();

                assertEquals(
                                RequestStatus.SUCCESS,
                                service.enrollStudent("S001", "SE102", "LAB04", false));

                assertEquals(
                                RequestStatus.WAITLISTED,
                                service.enrollStudent("S002", "SE102", "LAB03", false));

                assertEquals(
                                RequestStatus.WAITLISTED,
                                service.enrollStudent("S003", "SE102", "LAB04", false));

                assertEquals(
                                RequestStatus.SUCCESS,
                                service.dropEnrollment("S001", "SE102"));

                assertTrue(secondModule.getEnrollments().isEmpty());

                assertEquals(2, service.getWaitlist("SE102").size());

                assertEquals(
                                "S002",
                                service.getWaitlist("SE102").get(0)
                                                .getStudent().getStudentId());

                assertEquals(
                                "S003",
                                service.getWaitlist("SE102").get(1)
                                                .getStudent().getStudentId());
        }

        // T11: Roll back lab allocation if module enrollment fails
        @Test
        void shouldRollbackLabAllocationWhenModuleEnrollmentFails() {

                Module failingModule = new Module(
                                "SE103", "Distributed Programming", 2, 2) {

                        @Override
                        public void addEnrollment(Enrollment enrollment) {
                                throw new IllegalStateException(
                                                "Simulated module allocation failure");
                        }
                };

                LabGroup testLab = new LabGroup(
                                "LAB05", "SE103", "Friday 9-11", 2);

                service.registerModule(failingModule);
                service.registerLabGroup(testLab);
                service.openEnrollment("SE103");

                assertThrows(
                                IllegalStateException.class,
                                () -> service.enrollStudent(
                                                "S001", "SE103", "LAB05", false));

                // The lab place must have been released.
                assertEquals(0, testLab.getAllocatedPlaces());

                // No module enrollment should remain.
                assertTrue(failingModule.getEnrollments().isEmpty());

                // No enrollment should be recorded by the service.
                assertTrue(service.getAllEnrollments().isEmpty());
        }

        // T12: Roll back a partially completed module allocation
        @Test
        void shouldRollbackPartiallyCompletedModuleAllocation() {

                Module failingModule = new Module(
                                "SE104", "Concurrent Applications", 2, 2) {

                        @Override
                        public void addEnrollment(Enrollment enrollment) {
                                super.addEnrollment(enrollment);

                                throw new IllegalStateException(
                                                "Simulated failure after module allocation");
                        }
                };

                LabGroup testLab = new LabGroup(
                                "LAB06", "SE104", "Friday 11-1", 2);

                service.registerModule(failingModule);
                service.registerLabGroup(testLab);
                service.openEnrollment("SE104");

                assertThrows(
                                IllegalStateException.class,
                                () -> service.enrollStudent(
                                                "S001", "SE104", "LAB06", false));

                assertTrue(failingModule.getEnrollments().isEmpty());
                assertEquals(0, testLab.getAllocatedPlaces());
                assertTrue(service.getAllEnrollments().isEmpty());
        }
}
