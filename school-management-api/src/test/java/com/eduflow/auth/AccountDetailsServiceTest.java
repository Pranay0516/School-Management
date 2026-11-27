package com.eduflow.auth;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountDetailsServiceTest {
    @Test
    void loadsExistingSchoolAccountsByTheirEmailAlias() {
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        AccountDetailsService service = new AccountDetailsService(accounts);
        UserAccount account = new UserAccount(
                "DEMO101-TCH-1001", "DEMO101-TCH-1001", "teacher@example.test", "hash",
                UserAccount.Role.TEACHER, "Demo Teacher", null, null, null);
        when(accounts.findByUsernameIgnoreCase("teacher@example.test")).thenReturn(Optional.empty());
        when(accounts.findByCustomIdIgnoreCase("teacher@example.test")).thenReturn(Optional.empty());
        when(accounts.findAllByEmailIgnoreCase("teacher@example.test")).thenReturn(List.of(account));

        AccountPrincipal principal = (AccountPrincipal) service.loadUserByUsername("teacher@example.test");

        assertEquals("DEMO101-TCH-1001", principal.account().getCustomId());
        verify(accounts).findAllByEmailIgnoreCase("teacher@example.test");
    }

    @Test
    void rejectsAmbiguousEmailAliases() {
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        AccountDetailsService service = new AccountDetailsService(accounts);
        UserAccount first = new UserAccount(
                "DEMO101-TCH-1001", "DEMO101-TCH-1001", "shared@example.test", "hash",
                UserAccount.Role.TEACHER, "Teacher One", null, null, null);
        UserAccount second = new UserAccount(
                "DEMO102-TCH-1001", "DEMO102-TCH-1001", "shared@example.test", "hash",
                UserAccount.Role.TEACHER, "Teacher Two", null, null, null);
        when(accounts.findByUsernameIgnoreCase("shared@example.test")).thenReturn(Optional.empty());
        when(accounts.findByCustomIdIgnoreCase("shared@example.test")).thenReturn(Optional.empty());
        when(accounts.findAllByEmailIgnoreCase("shared@example.test")).thenReturn(List.of(first, second));

        org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.security.core.userdetails.UsernameNotFoundException.class,
                () -> service.loadUserByUsername("shared@example.test"));
    }
}
