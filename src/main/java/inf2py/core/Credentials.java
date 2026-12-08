package inf2py.core;

import java.util.regex.Pattern;

/** The withheld rule (AD-7): a value is withheld when its name looks like a credential. */
public final class Credentials {

    private static final Pattern NAME = Pattern.compile(
            "password|passwd|pwd|secret|token|credential|apikey|api key", Pattern.CASE_INSENSITIVE);

    private Credentials() {
    }

    private static final Pattern CIPHER = Pattern.compile("[A-Za-z0-9+/=_-]{16,}");

    /**
     * True when a value looks like cipher text (AD-7): at least 16 characters with no space, only base64 or hex
     * characters, and upper-case letters, lower-case letters and digits all present. A withheld value is flagged,
     * so a value wrongly taken for cipher text is visible and a person can check it (build decision D46).
     */
    public static boolean looksLikeCipher(String value) {
        if (value == null || !CIPHER.matcher(value).matches()) {
            return false;
        }
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        for (char c : value.toCharArray()) {
            upper |= Character.isUpperCase(c);
            lower |= Character.isLowerCase(c);
            digit |= Character.isDigit(c);
        }
        return upper && lower && digit;
    }

    /** True when the name contains password, passwd, pwd, secret, token, credential, apikey or "api key", in any case. */
    public static boolean isCredentialName(String name) {
        return NAME.matcher(name).find();
    }
}
