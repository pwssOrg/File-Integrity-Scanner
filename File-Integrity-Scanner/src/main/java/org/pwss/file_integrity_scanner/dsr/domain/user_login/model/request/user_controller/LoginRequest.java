package org.pwss.file_integrity_scanner.dsr.domain.user_login.model.request.user_controller;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A data class representing a request to log in a user.
 */
@Schema(description = "Represents a request to authenticate a user.")
public record LoginRequest(

        /**
         * The username for the user attempting to log in.
         */
        @Schema(description = "The Username for the User", example = "john_doe") String username,

        /**
         * The password for the user attempting to log in.
         */
        @Schema(description = "The Password for the User", example = "securePassword123") String password,
        /** licenseKeyString */
        @Schema(description = "The License Key for the File Integrity Scanner", example = "license key string") String licenseKey)

{

    /**
     * Returns the username for the user attempting to log in.
     *
     * @return The username
     */
    public final String getUsername() {
        return this.username;
    }

    /**
     * Returns the password for the user attempting to log in.
     *
     * @return The password
     */
    public final String getPassword() {
        return this.password;
    }

    /**
     * Returns the license key associated with the user.
     *
     * This method is used to retrieve the license key that will be validated during
     * login.
     *
     * @return The license key
     */
    public final String licenseKey() {
        return licenseKey;
    }

    /**
     * Returns a string for logging that never contains the password or the
     * license key.
     *
     * A record's generated {@code toString()} prints every component. Spring MVC
     * logs the deserialized request body at DEBUG level
     * ({@code Read "application/json" to [LoginRequest[...]]}), so the generated
     * version would write the password in clear text to the log whenever debug
     * logging is enabled.
     *
     * @return the username and masked secrets
     */
    @Override
    public String toString() {
        return "LoginRequest[username=" + username
                + ", password=" + mask(password)
                + ", licenseKey=" + mask(licenseKey) + "]";
    }

    private static String mask(String secret) {
        return secret == null ? "null" : "[PROTECTED]";
    }

}