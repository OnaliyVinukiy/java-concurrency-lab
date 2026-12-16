package com.concurrencylab.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnrollmentRequestTest {

        @Test
        void shouldCreateEnrollmentRequestSuccessfully() {
                Student student = new Student("S001", "John");

                EnrollmentRequest request = new EnrollmentRequest(
                                student, "SE101", "LAB01", false);

                assertEquals(student, request.getStudent());
                assertEquals("SE101", request.getModuleCode());
                assertEquals("LAB01", request.getPreferredLabGroupId());
                assertFalse(request.acceptsAlternativeLab());
        }

        @Test
        void shouldAllowAlternativeLabWhenSpecified() {
                Student student = new Student("S001", "John");

                EnrollmentRequest request = new EnrollmentRequest(
                                student, "SE101", "LAB01", true);

                assertTrue(request.acceptsAlternativeLab());
        }

        @Test
        void shouldRejectNullStudent() {
                assertThrows(NullPointerException.class,
                                () -> new EnrollmentRequest(
                                                null, "SE101", "LAB01", false));
        }

        @Test
        void shouldRejectEmptyModuleCode() {
                Student student = new Student("S001", "John");

                assertThrows(IllegalArgumentException.class,
                                () -> new EnrollmentRequest(
                                                student, "", "LAB01", false));
        }

        @Test
        void shouldRejectEmptyLabGroupId() {
                Student student = new Student("S001", "John");

                assertThrows(IllegalArgumentException.class,
                                () -> new EnrollmentRequest(
                                                student, "SE101", "", false));
        }
}