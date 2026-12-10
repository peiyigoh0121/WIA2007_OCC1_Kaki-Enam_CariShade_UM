
package com.um.carishade.logic;

public class UvRiskCalculator {

    public static String getRiskLevel(double uvIndex) {

        if (uvIndex < 3) {
            return "Low";
        } else if (uvIndex < 6) {
            return "Moderate";
        } else if (uvIndex < 8) {
            return "High";
        } else if (uvIndex < 11) {
            return "Very High";
        } else {
            return "Extreme";
        }
    }
}