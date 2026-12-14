package ke.boxofart.erp.util;

public final class EmailMasker {

    private EmailMasker() {
    }

    /**
     * Masks an email address to protect privacy.
     * Example: "peter.kamau@boxofart.ac.ke" -> "p***u@boxofart.ac.ke"
     * Example: "ict@boxofart.ac.ke" -> "i*t@boxofart.ac.ke"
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

