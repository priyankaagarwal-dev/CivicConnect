package com.civicconnect.entity;

public enum ComplaintCategory {
    ROAD_POTHOLE("Road & Pothole", "roads"),
    GARBAGE("Garbage", "garbage"),
    WATER_SUPPLY("Water Supply", "water"),
    DRAINAGE("Drainage", "drainage"),
    STREETLIGHTS("Streetlights", "lighting"),
    SANITATION("Sanitation", "sanitation"),
    OTHER("Other", "general");

    private final String label;
    private final String departmentSlug;

    ComplaintCategory(String label, String departmentSlug) {
        this.label = label;
        this.departmentSlug = departmentSlug;
    }

    public String getLabel() {
        return label;
    }

    public String getDepartmentSlug() {
        return departmentSlug;
    }
}
