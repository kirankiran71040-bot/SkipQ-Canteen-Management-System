package com.canteen.web.security;

import com.canteen.web.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.core.userdetails.*;
import java.sql.SQLException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;

@Service
public class AccountDetailsService
        implements UserDetailsService {

    private final UserRepository users;

    public AccountDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        try {

            var account = users.findByEmail(email);

            if (account == null ||
                "LOGIN_DISABLED".equals(
                    account.passwordHash())) {

                throw new UsernameNotFoundException(
                    "Invalid credentials."
                );
            }

            return User.withUsername(account.email())
                .password(account.passwordHash())
                .roles(account.role())
                .build();

        } catch (SQLException e) {

            throw new InternalAuthenticationServiceException(
                "Authentication unavailable.", e
            );
        }
    }
}

