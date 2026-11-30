package com.um.carishade.model;

public class HeatHazardReport {
    private int id;
    private String title;
    private String category;
    private String locationName;
    private String description;
    private double latitude;
    private double longitude;
    private String imagePath;
    private String status;
    private String timestamp;

    public HeatHazardReport(int id, String title, String category, String locationName,
                            String description, double latitude, double longitude,
                            String imagePath, String status, String timestamp) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.locationName = locationName;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
        this.imagePath = imagePath;
        this.status = status;
        this.timestamp = timestamp;
    }

    public HeatHazardReport(String title, String category, String locationName,
                            String description, double latitude, double longitude,
                            String imagePath, String status, String timestamp) {
        this(-1, title, category, locationName, description, latitude, longitude, imagePath, status, timestamp);
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getLocationName() { return locationName; }
    public String getDescription() { return description; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getImagePath() { return imagePath; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTimestamp() { return timestamp; }
}