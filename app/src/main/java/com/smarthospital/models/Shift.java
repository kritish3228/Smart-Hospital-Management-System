package com.smarthospital.models;

import java.util.List;

public class Shift {
    public static final String MORNING = "Morning Shift";
    public static final String AFTERNOON = "Afternoon Shift";
    public static final String NIGHT = "Night Shift";

    private String shiftId;
    private String shiftType;
    private String staffId;
    private String staffName;
    private String startTime;
    private String endTime;
    private String date;
    private List<PatientTask> patientTasks;
    private boolean isActive;
    private boolean isLeaveRequested;
    private boolean isLeaveApproved;
    private String leaveReason;

    public Shift() {}

    public static class PatientTask {
        private String patientId;
        private String patientName;
        private String bedNumber;
        private String roomNumber;
        private String scheduledTime;
        private String task;
        private String priorityLevel; // HIGH, MEDIUM, LOW
        private boolean isCompleted;
        private String notes;

        public PatientTask() {}

        public String getPatientId() { return patientId; }
        public void setPatientId(String patientId) { this.patientId = patientId; }
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        public String getBedNumber() { return bedNumber; }
        public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }
        public String getRoomNumber() { return roomNumber; }
        public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
        public String getScheduledTime() { return scheduledTime; }
        public void setScheduledTime(String scheduledTime) { this.scheduledTime = scheduledTime; }
        public String getTask() { return task; }
        public void setTask(String task) { this.task = task; }
        public String getPriorityLevel() { return priorityLevel; }
        public void setPriorityLevel(String priorityLevel) { this.priorityLevel = priorityLevel; }
        public boolean isCompleted() { return isCompleted; }
        public void setCompleted(boolean completed) { isCompleted = completed; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public String getShiftId() { return shiftId; }
    public void setShiftId(String shiftId) { this.shiftId = shiftId; }
    public String getShiftType() { return shiftType; }
    public void setShiftType(String shiftType) { this.shiftType = shiftType; }
    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }
    public String getStaffName() { return staffName; }
    public void setStaffName(String staffName) { this.staffName = staffName; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public List<PatientTask> getPatientTasks() { return patientTasks; }
    public void setPatientTasks(List<PatientTask> patientTasks) { this.patientTasks = patientTasks; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public boolean isLeaveRequested() { return isLeaveRequested; }
    public void setLeaveRequested(boolean leaveRequested) { isLeaveRequested = leaveRequested; }
    public boolean isLeaveApproved() { return isLeaveApproved; }
    public void setLeaveApproved(boolean leaveApproved) { isLeaveApproved = leaveApproved; }
    public String getLeaveReason() { return leaveReason; }
    public void setLeaveReason(String leaveReason) { this.leaveReason = leaveReason; }
}
