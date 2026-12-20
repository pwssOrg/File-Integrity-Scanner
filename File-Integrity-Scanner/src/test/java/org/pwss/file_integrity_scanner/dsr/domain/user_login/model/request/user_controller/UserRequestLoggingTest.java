package org.pwss.file_integrity_scanner.dsr.domain.user_login.model.request.user_controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.core.log.LogFormatUtils;

/**
 * Makes sure the login and create-user requests never print their secrets
 * when they are logged, for example by Spring MVC at DEBUG level.
 */
class UserRequestLoggingTest {

    private static final String PASSWORD = "S3cretPassw0rd!";
    private static final String LICENSE_KEY = "LICENSE-KEY-12345";

    @Test
    void loginRequestToStringHidesPasswordAndLicenseKey() {
        LoginRequest request = new LoginRequest("john_doe", PASSWORD, LICENSE_KEY);

        String text = request.toString();

        assertTrue(text.contains("john_doe"));
        assertFalse(text.contains(PASSWORD));
        assertFalse(text.contains(LICENSE_KEY));
        assertEquals("LoginRequest[username=john_doe, password=[PROTECTED], licenseKey=[PROTECTED]]", text);
    }

    @Test
    void loginRequestAsLoggedBySpringMvcHidesPassword() {
        LoginRequest request = new LoginRequest("john_doe", PASSWORD, LICENSE_KEY);

        // Same call RequestResponseBodyMethodProcessor uses for its
        // "Read \"application/json\" to [...]" debug and trace messages.
        assertFalse(LogFormatUtils.formatValue(request, true).contains(PASSWORD));
        assertFalse(LogFormatUtils.formatValue(request, false).contains(PASSWORD));
    }

    @Test
    void loginRequestKeepsRealValuesForTheService() {
        LoginRequest request = new LoginRequest("john_doe", PASSWORD, LICENSE_KEY);

        assertEquals(PASSWORD, request.password());
        assertEquals(PASSWORD, request.getPassword());
        assertEquals(LICENSE_KEY, request.licenseKey());
    }

    @Test
    void nullSecretsArePrintedAsNull() {
        assertEquals("LoginRequest[username=null, password=null, licenseKey=null]",
                new LoginRequest(null, null, null).toString());
    }

    @Test
    void createUserRequestToStringHidesPasswordAndLicenseKey() {
        CreateUserRequest request = new CreateUserRequest("john_doe", PASSWORD, LICENSE_KEY);

        String text = request.toString();

        assertTrue(text.contains("john_doe"));
        assertFalse(text.contains(PASSWORD));
        assertFalse(text.contains(LICENSE_KEY));
    }
}
