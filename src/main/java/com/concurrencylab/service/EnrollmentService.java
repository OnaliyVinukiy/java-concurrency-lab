
package com.concurrencylab.service;

import com.concurrencylab.enums.EnrollmentStatus;
import com.concurrencylab.enums.RequestStatus;
import com.concurrencylab.model.Enrollment;
import com.concurrencylab.model.LabGroup;
import com.concurrencylab.model.Module;
import com.concurrencylab.model.Student;
import com.concurrencylab.model.WaitlistEntry;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class EnrollmentService {

    private final Map<String, Module> modules;
    private final Map<String, Student> students;
    private final Map<String, LabGroup> labGroups;
    private final Map<String, Enrollment> enrollments;

    private final AtomicLong enrollmentIdGenerator = new AtomicLong(1);
    private final AtomicLong waitlistSequenceGenerator = new AtomicLong(1);

    public EnrollmentService() {
        this.modules = new LinkedHashMap<>();
        this.students = new LinkedHashMap<>();
        this.labGroups = new LinkedHashMap<>();
        this.enrollments = new LinkedHashMap<>();
    }

    // Registrar Operations

    public void registerStudent(Student student) {
        Objects.requireNonNull(student, "Student cannot be null");

        if (students.containsKey(student.getStudentId())) {
            throw new IllegalArgumentException("Student already registered");
        }

        students.put(student.getStudentId(), student);
    }

    public void registerModule(Module module) {
        Objects.requireNonNull(module, "Module cannot be null");

        if (modules.containsKey(module.getModuleCode())) {
            throw new IllegalArgumentException("Module already registered");
        }

        modules.put(module.getModuleCode(), module);
    }

    public void registerLabGroup(LabGroup labGroup) {
        Objects.requireNonNull(labGroup, "Lab group cannot be null");

        if (labGroups.containsKey(labGroup.getGroupId())) {
            throw new IllegalArgumentException("Lab group already registered");
        }

        labGroups.put(labGroup.getGroupId(), labGroup);
    }

    public void openEnrollment(String moduleCode) {
        getModule(moduleCode).openEnrollment();
    }

    public void closeEnrollment(String moduleCode) {
        getModule(moduleCode).closeEnrollment();
    }

    // Student Enrollment Operations

    public synchronized RequestStatus enrollStudent(
            String studentId,
            String moduleCode,
            String preferredLabGroupId,
            boolean acceptsAlternativeLab) {
        Student student = getStudent(studentId);
        Module module = getModule(moduleCode);

        if (!module.isEnrollmentOpen()) {
            return RequestStatus.REJECTED;
        }

        if (module.isStudentEnrolled(studentId)
                || module.isStudentWaitlisted(studentId)) {
            return RequestStatus.REJECTED;
        }

        // Existing waitlist entries must not be bypassed.
        if (!module.getWaitlist().isEmpty()) {
            return addToWaitlist(
                    module, student, preferredLabGroupId, acceptsAlternativeLab);
        }

        if (!module.hasAvailableSeat()) {
            return addToWaitlist(
                    module, student, preferredLabGroupId, acceptsAlternativeLab);
        }

        LabGroup selectedLab = findSuitableLab(
                moduleCode,
                preferredLabGroupId,
                acceptsAlternativeLab);

        if (selectedLab == null) {
            return RequestStatus.REJECTED;
        }

        allocateEnrollment(student, module, selectedLab);
        return RequestStatus.SUCCESS;
    }

    // Waitlist Management Operations

    private RequestStatus addToWaitlist(
            Module module,
            Student student,
            String preferredLabGroupId,
            boolean acceptsAlternativeLab) {
        if (!module.hasWaitlistSpace()) {
            return RequestStatus.REJECTED;
        }

        WaitlistEntry entry = new WaitlistEntry(
                student,
                module.getModuleCode(),
                preferredLabGroupId,
                waitlistSequenceGenerator.getAndIncrement(),
                acceptsAlternativeLab);

        module.addToWaitlist(entry);

        return RequestStatus.WAITLISTED;
    }

    private void promoteWaitlistedStudents(Module module) {

        while (module.hasAvailableSeat() && !module.getWaitlist().isEmpty()) {

            WaitlistEntry first = module.peekWaitlistHead();

            LabGroup suitableLab = findSuitableLab(
                    module.getModuleCode(),
                    first.getPreferredLabGroupId(),
                    first.acceptsAlternativeLab());

            // Do not bypass a student whose lab cannot be allocated.
            if (suitableLab == null) {
                break;
            }

            module.removeWaitlistHead();

            allocateEnrollment(
                    first.getStudent(),
                    module,
                    suitableLab);
        }
    }

    // Lab Allocation Operations

    private LabGroup findSuitableLab(
            String moduleCode,
            String preferredLabGroupId,
            boolean acceptsAlternative) {
        if (preferredLabGroupId != null) {

            LabGroup preferred = labGroups.get(preferredLabGroupId);

            if (preferred != null
                    && preferred.getModuleCode().equals(moduleCode)
                    && preferred.hasAvailablePlace()) {
                return preferred;
            }

            if (!acceptsAlternative) {
                return null;
            }
        }

        for (LabGroup group : labGroups.values()) {
            if (group.getModuleCode().equals(moduleCode)
                    && group.hasAvailablePlace()) {
                return group;
            }
        }

        return null;
    }

    private void allocateEnrollment(
            Student student,
            Module module,
            LabGroup labGroup) {

        // Validate both resources before making any changes.
        if (!module.hasAvailableSeat()) {
            throw new IllegalStateException(
                    "Module has no available seats");
        }

        if (!labGroup.getModuleCode().equals(module.getModuleCode())) {
            throw new IllegalArgumentException(
                    "Lab group does not belong to this module");
        }

        if (!labGroup.hasAvailablePlace()) {
            throw new IllegalStateException(
                    "Lab group is full");
        }

        Enrollment enrollment = new Enrollment(
                "ENR-" + enrollmentIdGenerator.getAndIncrement(),
                student,
                module.getModuleCode(),
                labGroup.getGroupId());

        String enrollmentKey = student.getStudentId() + "-" + module.getModuleCode();

        boolean labPlaceAllocated = false;
        boolean moduleEnrollmentAttempted = false;
        boolean serviceRecordAttempted = false;

        try {
            // Allocate the lab place first.
            labGroup.allocatePlace();
            labPlaceAllocated = true;

            // Allocate the module seat.
            moduleEnrollmentAttempted = true;
            module.addEnrollment(enrollment);

            // Record the enrollment in the service.
            serviceRecordAttempted = true;
            enrollments.put(enrollmentKey, enrollment);

        } catch (RuntimeException exception) {

            // Remove the service record if its insertion was attempted.
            if (serviceRecordAttempted) {
                enrollments.remove(enrollmentKey);
            }

            // Remove any module enrollment including a partially completed one.
            if (moduleEnrollmentAttempted) {
                module.removeEnrollment(student.getStudentId());
            }

            // Release the lab place if it was allocated.
            if (labPlaceAllocated) {
                labGroup.releasePlace();
            }

            throw exception;
        }
    }

    // Drop Enrollment Operations

    public synchronized RequestStatus dropEnrollment(
            String studentId,
            String moduleCode) {
        Module module = getModule(moduleCode);

        Enrollment enrollment = enrollments.get(
                studentId + "-" + moduleCode);

        if (enrollment == null
                || enrollment.getStatus() != EnrollmentStatus.ENROLLED) {
            return RequestStatus.REJECTED;
        }

        LabGroup labGroup = labGroups.get(enrollment.getLabGroupId());

        module.removeEnrollment(studentId);
        labGroup.releasePlace();

        enrollment.setStatus(EnrollmentStatus.DROPPED);
        enrollments.remove(studentId + "-" + moduleCode);

        promoteWaitlistedStudents(module);

        return RequestStatus.SUCCESS;
    }

    // Capacity Management Operations

    public synchronized void increaseModuleCapacity(
            String moduleCode,
            int additionalSeats) {
        Module module = getModule(moduleCode);

        module.increaseSeatCapacity(additionalSeats);

        promoteWaitlistedStudents(module);
    }

    // Lookup Operations

    public synchronized Module getModule(String moduleCode) {
        Module module = modules.get(moduleCode);

        if (module == null) {
            throw new IllegalArgumentException("Module not found: " + moduleCode);
        }

        return module;
    }

    public synchronized Student getStudent(String studentId) {
        Student student = students.get(studentId);

        if (student == null) {
            throw new IllegalArgumentException("Student not found: " + studentId);
        }

        return student;
    }

    public synchronized List<Enrollment> getAllEnrollments() {
        return new ArrayList<>(enrollments.values());
    }

    public synchronized List<WaitlistEntry> getWaitlist(String moduleCode) {
        return getModule(moduleCode).getWaitlist();
    }
}
