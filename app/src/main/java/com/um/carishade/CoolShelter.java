package com.um.carishade.model;

public class CoolShelter {

    public enum BusynessLevel {
        LOW,
        MODERATE,
        CROWDED
    }

    private final String shelterId;
    private final String name;
    private final String buildingZone;      // e.g., "FSKTM", "KK8", "KK10"
    private final String category;          // e.g., "Library", "Faculty Hub", "Discussion Room"
    private final double latitude;
    private final double longitude;
    private final String operatingHours;
    private final String amenities;
    private final int currentOccupancy;
    private final int maxCapacity;
    private final BusynessLevel busynessLevel;

    public CoolShelter(String shelterId,
                       String name,
                       String buildingZone,
                       String category,
                       double latitude,
                       double longitude,
                       String operatingHours,
                       String amenities,
                       int currentOccupancy,
                       int maxCapacity,
                       BusynessLevel busynessLevel) {
        this.shelterId = shelterId;
        this.name = name;
        this.buildingZone = buildingZone;
        this.category = category;
        this.latitude = latitude;
        this.longitude = longitude;
        this.operatingHours = operatingHours;
        this.amenities = amenities;
        this.currentOccupancy = currentOccupancy;
        this.maxCapacity = maxCapacity;
        this.busynessLevel = busynessLevel;
    }

    public String getShelterId() { return shelterId; }
    public String getName() { return name; }
    public String getBuildingZone() { return buildingZone; }
    public String getCategory() { return category; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getOperatingHours() { return operatingHours; }
    public String getAmenities() { return amenities; }
    public int getCurrentOccupancy() { return currentOccupancy; }
    public int getMaxCapacity() { return maxCapacity; }
    public BusynessLevel getBusynessLevel() { return busynessLevel; }

    public String getFormattedCapacity() {
        return currentOccupancy + " / " + maxCapacity + " seats (" + busynessLevel.name() + ")";
    }
}