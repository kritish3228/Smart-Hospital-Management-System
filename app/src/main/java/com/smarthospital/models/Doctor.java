package com.smarthospital.models;

import java.util.List;

public class Doctor {
    private String doctorId;
    private String uid;
    private String name;
    private String email;
    private String phone;
    private String specialization;
    private String department;
    private String qualification;
    private String licenseNumber;
    private String employeeId;
    private String profileImageUrl;
    private List<String> availableDays;
    private String morningShiftStart;
    private String morningShiftEnd;
    private String afternoonShiftStart;
    private String afternoonShiftEnd;
    private boolean isAvailable;
    private int yearsOfExperience;
    private String bio;
    private double consultationFee;
    private boolean isApproved;
    private long createdAt;

    public Doctor() {}

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }
    public List<String> getAvailableDays() { return availableDays; }
    public void setAvailableDays(List<String> availableDays) { this.availableDays = availableDays; }
    public String getMorningShiftStart() { return morningShiftStart; }
    public void setMorningShiftStart(String morningShiftStart) { this.morningShiftStart = morningShiftStart; }
    public String getMorningShiftEnd() { return morningShiftEnd; }
    public void setMorningShiftEnd(String morningShiftEnd) { this.morningShiftEnd = morningShiftEnd; }
    public String getAfternoonShiftStart() { return afternoonShiftStart; }
    public void setAfternoonShiftStart(String afternoonShiftStart) { this.afternoonShiftStart = afternoonShiftStart; }
    public String getAfternoonShiftEnd() { return afternoonShiftEnd; }
    public void setAfternoonShiftEnd(String afternoonShiftEnd) { this.afternoonShiftEnd = afternoonShiftEnd; }
    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { isAvailable = available; }
    public int getYearsOfExperience() { return yearsOfExperience; }
    public void setYearsOfExperience(int yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public double getConsultationFee() { return consultationFee; }
    public void setConsultationFee(double consultationFee) { this.consultationFee = consultationFee; }
    public boolean isApproved() { return isApproved; }
    public void setApproved(boolean approved) { isApproved = approved; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
