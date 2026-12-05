package ke.knest.erp.util;

public final class EmailMasker {

    private EmailMasker() {
    }

    /**
     * Masks an email address to protect privacy.
     * Example: "peter.kamau@knest.ac.ke" -> "p***u@knest.ac.ke"
     * Example: "ict@knest.ac.ke" -> "i*t@knest.ac.ke"
     */
    public static String mask(String email) {
        if (email == null || !email.contains("@")) {
            return "******";
        }

        String[] parts = email.split("@", 2);
        String name = parts[0];
        String domain = parts[1];

        if (name.length() <= 2) {
            return name.charAt(0) + "***@" + domain;
        }

        char first = name.charAt(0);
        char last = name.charAt(name.length() - 1);
        return first + "***" + last + "@" + domain;
    }
}

