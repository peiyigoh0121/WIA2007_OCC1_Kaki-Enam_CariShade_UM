package com.um.carishade.model;

public class User {
    private int id;
    private String fullName;
    private String email;
    private String matricNo;
    private String password;
    private String profileUri;
    private boolean prioritizeCovered;
    private boolean includeAcShortcuts;

    public User() {
    }

    public User(int id, String fullName, String email, String matricNo, String password,
                String profileUri, boolean prioritizeCovered, boolean includeAcShortcuts) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.matricNo = matricNo;
        this.password = password;
        this.profileUri = profileUri;
        this.prioritizeCovered = prioritizeCovered;
        this.includeAcShortcuts = includeAcShortcuts;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMatricNo() { return matricNo; }
    public void setMatricNo(String matricNo) { this.matricNo = matricNo; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getProfileUri() { return profileUri; }
    public void setProfileUri(String profileUri) { this.profileUri = profileUri; }

    public boolean isPrioritizeCovered() { return prioritizeCovered; }
    public void setPrioritizeCovered(boolean prioritizeCovered) { this.prioritizeCovered = prioritizeCovered; }

    public boolean isIncludeAcShortcuts() { return includeAcShortcuts; }
    public void setIncludeAcShortcuts(boolean includeAcShortcuts) { this.includeAcShortcuts = includeAcShortcuts; }
}