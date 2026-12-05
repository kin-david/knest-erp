package ke.knest.erp.util;

import java.security.SecureRandom;

public final class OtpGenerator {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private OtpGenerator() {
    }

    /**
     * Generates a cryptographically strong 6-digit numeric OTP code.
     * Values range from 100000 to 999999.
     */
    public static String generate6DigitOtp() {
        int code = 100000 + SECURE_RANDOM.nextInt(900000);
        return String.valueOf(code);
    }
}

