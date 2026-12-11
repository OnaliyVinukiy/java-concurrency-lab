
package com.concurrencylab.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModuleTest {

        private Module module;
        private Student student;

        @BeforeEach
        void setUp() {
                module = new Module("SE101", "Concurrent Systems", 2, 3);
                student = new Student("S001", "John");
        }

        @Test
        void shouldCreateModuleWithCorrectDetails() {
                assertEquals("SE101", module.getModuleCode());
                assertEquals("Concurrent Systems", module.getModuleName());
                assertEquals(2, module.getSeatCapacity());
                assertEquals(0, module.getEnrolledCount());
                assertEquals(2, module.getAvailableSeats());
                assertFalse(module.isEnrollmentOpen());
        }

        @Test
        void shouldOpenAndCloseEnrollment() {
                module.openEnrollment();
                assertTrue(module.isEnrollmentOpen());

                module.closeEnrollment();
                assertFalse(module.isEnrollmentOpen());
        }

        @Test
        void shouldIncreaseSeatCapacity() {
                module.increaseSeatCapacity(3);

                assertEquals(5, module.getSeatCapacity());
                assertEquals(5, module.getAvailableSeats());
        }

        @Test
        void shouldRejectInvalidCapacityIncrease() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> module.increaseSeatCapacity(0));
        }

        @Test
        void shouldAddStudentToWaitlist() {
                WaitlistEntry entry = new WaitlistEntry(
                                student, "SE101", null, 1, false);

                module.addToWaitlist(entry);

                assertEquals(1, module.getWaitlistSize());
                assertTrue(module.isStudentWaitlisted("S001"));
        }

        @Test
        void shouldRejectWaitlistWhenLimitReached() {
                for (int i = 1; i <= 3; i++) {
                        Student currentStudent = new Student("S00" + i, "Student " + i);

                        module.addToWaitlist(
                                        new WaitlistEntry(
                                                        currentStudent, "SE101", null, i, false));
                }

                assertFalse(module.hasWaitlistSpace());

                assertThrows(
                                IllegalStateException.class,
                                () -> module.addToWaitlist(
                                                new WaitlistEntry(
                                                                new Student("S004", "Student 4"),
                                                                "SE101", null, 4, false)));
        }

        @Test
        void shouldMaintainFifoWaitlistOrder() {
                Student first = new Student("S001", "First");
                Student second = new Student("S002", "Second");

                module.addToWaitlist(
                                new WaitlistEntry(first, "SE101", null, 1, false));

                module.addToWaitlist(
                                new WaitlistEntry(second, "SE101", null, 2, false));

                assertEquals("S001",
                                module.peekWaitlistHead()
                                                .getStudent().getStudentId());

                module.removeWaitlistHead();

                assertEquals("S002",
                                module.peekWaitlistHead()
                                                .getStudent().getStudentId());
        }

        @Test
        void shouldRejectInvalidModuleCreation() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new Module("SE102", "Test", 0, 5));
        }
}