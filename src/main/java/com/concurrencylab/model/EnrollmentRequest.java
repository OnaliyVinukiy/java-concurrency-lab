package com.concurrencylab.model;

import java.util.Objects;

public class EnrollmentRequest {

    private final Student student;
    private final String moduleCode;
    private final String preferredLabGroupId;
    private final boolean acceptsAlternativeLab;

    public EnrollmentRequest(
            Student student,
            String moduleCode,
            String preferredLabGroupId,
            boolean acceptsAlternativeLab) {

        this.student = Objects.requireNonNull(
                student, "Student cannot be null");

        if (moduleCode == null || moduleCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Module code cannot be empty");
        }

        if (preferredLabGroupId == null
                || preferredLabGroupId.isBlank()) {
            throw new IllegalArgumentException(
                    "Preferred lab group ID cannot be empty");
        }

        this.moduleCode = moduleCode;
        this.preferredLabGroupId = preferredLabGroupId;
        this.acceptsAlternativeLab = acceptsAlternativeLab;
    }

    public Student getStudent() {
        return student;
    }

    public String getModuleCode() {
        return moduleCode;
    }

    public String getPreferredLabGroupId() {
        return preferredLabGroupId;
    }

    public boolean acceptsAlternativeLab() {
        return acceptsAlternativeLab;
    }
}