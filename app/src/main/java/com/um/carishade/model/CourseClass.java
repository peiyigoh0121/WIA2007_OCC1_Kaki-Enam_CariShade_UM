package com.um.carishade.model;

public class CourseClass {
    private int id;
    private String subjectCode;
    private String subjectName;
    private int dayOfWeek; // 1 = Monday, 5 = Friday
    private String startTime; // "09:00"
    private String endTime; // "11:00"
    private String location; // "FSKTM Block B"

    public CourseClass(int id, String subjectCode, String subjectName, int dayOfWeek, String startTime, String endTime, String location) {
        this.id = id;
        this.subjectCode = subjectCode;
        this.subjectName = subjectName;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
    }

    public int getId() { return id; }
    public String getSubjectCode() { return subjectCode; }
    public String getSubjectName() { return subjectName; }
    public int getDayOfWeek() { return dayOfWeek; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getLocation() { return location; }
}