package com.eduflow.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AccountDetailsService implements UserDetailsService {

    private final UserAccountRepository accounts;

    public AccountDetailsService(UserAccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var account = accounts.findByUsernameIgnoreCase(username)
                .or(() -> accounts.findByCustomIdIgnoreCase(username))
                .orElse(null);
        if (account != null) {
            return new AccountPrincipal(account);
        }

        var emailMatches = accounts.findAllByEmailIgnoreCase(username);
        if (emailMatches.size() == 1) {
            return new AccountPrincipal(emailMatches.getFirst());
        }
        if (emailMatches.size() > 1) {
            throw new UsernameNotFoundException("Login email is assigned to multiple accounts.");
        }
        throw new UsernameNotFoundException("Invalid username or password");
    }
}
