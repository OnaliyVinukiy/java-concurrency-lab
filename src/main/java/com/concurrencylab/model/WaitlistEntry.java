
package com.concurrencylab.model;

public class WaitlistEntry {

    private final Student student;
    private final String moduleCode;
    private final String preferredLabGroupId;
    private final long sequenceNumber;
    private final boolean acceptsAlternativeLab;

    public WaitlistEntry(
            Student student,
            String moduleCode,
            String preferredLabGroupId,
            long sequenceNumber,
            boolean acceptsAlternativeLab) {
        if (student == null) {
            throw new IllegalArgumentException("Student cannot be null");
        }

        if (moduleCode == null || moduleCode.isBlank()) {
            throw new IllegalArgumentException("Module code cannot be empty");
        }

        if (sequenceNumber <= 0) {
            throw new IllegalArgumentException("Sequence number must be positive");
        }

        this.student = student;
        this.moduleCode = moduleCode;
        this.preferredLabGroupId = preferredLabGroupId;
        this.sequenceNumber = sequenceNumber;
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

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    public boolean acceptsAlternativeLab() {
        return acceptsAlternativeLab;
    }
}
