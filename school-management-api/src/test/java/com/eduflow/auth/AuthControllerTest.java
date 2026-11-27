package com.eduflow.auth;

import com.eduflow.school.School;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthControllerTest {
    @Test
    void rejectsSchoolAccountWhenLoginSubdomainDoesNotMatchItsSchool() {
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        JwtTokenService tokens = mock(JwtTokenService.class);
        School school = new School("Riverdale Academy", "DEMO101", "riverdale-academy", "Hyderabad");
        UserAccount account = new UserAccount(
                "admin@example.test", "DEMO101-ADM-0001", "admin@example.test", "hash",
                UserAccount.Role.ADMIN, "School Admin", school, null, null);
        AccountPrincipal principal = new AccountPrincipal(account);
        when(authenticationManager.authenticate(any())).thenReturn(
                UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, principal.getAuthorities()));

        AuthController controller = new AuthController(authenticationManager, tokens);

        assertThrows(BadCredentialsException.class, () -> controller.login(
                new AuthController.LoginRequest("admin@example.test", "password", "DEMO102")));
        verify(tokens, never()).issue(account);
    }
}
