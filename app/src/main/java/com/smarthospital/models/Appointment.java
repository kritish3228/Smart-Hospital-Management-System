package com.smarthospital.models;

public class Appointment {
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_CONFIRMED = "confirmed";
    public static final String STATUS_COMPLETED = "completed";
    public static final String STATUS_CANCELLED = "cancelled";
    public static final String STATUS_RESCHEDULED = "rescheduled";

    private String appointmentId;
    private String patientId;
    private String patientName;
    private String doctorId;
    private String doctorName;
    private String doctorSpecialization;
    private String date;
    private String timeSlot;
    private String status;
    private String reason;
    private String notes;
    private boolean isRescheduleRequested;
    private boolean isLeaveRequested;
    private String rescheduleDate;
    private String rescheduleTime;
    private String rescheduleReason;
    private boolean isApprovedByAdmin;
    private long createdAt;
    private long updatedAt;

    public Appointment() {}

    public String getAppointmentId() { return appointmentId; }
    public void setAppointmentId(String appointmentId) { this.appointmentId = appointmentId; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }
    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    public String getDoctorSpecialization() { return doctorSpecialization; }
    public void setDoctorSpecialization(String doctorSpecialization) { this.doctorSpecialization = doctorSpecialization; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isRescheduleRequested() { return isRescheduleRequested; }
    public void setRescheduleRequested(boolean rescheduleRequested) { isRescheduleRequested = rescheduleRequested; }
    public boolean isLeaveRequested() { return isLeaveRequested; }
    public void setLeaveRequested(boolean leaveRequested) { isLeaveRequested = leaveRequested; }
    public String getRescheduleDate() { return rescheduleDate; }
    public void setRescheduleDate(String rescheduleDate) { this.rescheduleDate = rescheduleDate; }
    public String getRescheduleTime() { return rescheduleTime; }
    public void setRescheduleTime(String rescheduleTime) { this.rescheduleTime = rescheduleTime; }
    public String getRescheduleReason() { return rescheduleReason; }
    public void setRescheduleReason(String rescheduleReason) { this.rescheduleReason = rescheduleReason; }
    public boolean isApprovedByAdmin() { return isApprovedByAdmin; }
    public void setApprovedByAdmin(boolean approvedByAdmin) { isApprovedByAdmin = approvedByAdmin; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
