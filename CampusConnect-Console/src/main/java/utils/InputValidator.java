
package utils;

public class InputValidator {

    // Check whether input is empty
    public static boolean isNotEmpty(String input) {
        return input != null && !input.trim().isEmpty();
    }

    // Validate complaint category
    public static boolean isValidCategory(String category) {

        if (!isNotEmpty(category)) {
            return false;
        }

        String[] validCategories = {
            "Infrastructure",
            "Cleanliness",
            "Harassment",
            "Academic",
            "Other"
        };

        for (String validCategory : validCategories) {
            if (validCategory.equalsIgnoreCase(category.trim())) {
                return true;
            }
        }

        return false;
    }

    // Validate complaint description
    public static boolean isValidDescription(String description) {
        return isNotEmpty(description) && description.trim().length() >= 10;
    }

    // Validate complaint location
    public static boolean isValidLocation(String location) {
        return isNotEmpty(location);
    }
}
