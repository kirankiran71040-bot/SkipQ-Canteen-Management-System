package com.canteen.web.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http.authorizeHttpRequests(auth -> auth

            .requestMatchers(
                "/login",
                "/register.html",
                "/api/auth/register",
                "/api/auth/csrf",
                "/css/**",
                "/images/**",
                "/js/**",
                "/favicon.ico"
            ).permitAll()

            .requestMatchers(
                "/admin.html",
                "/api/admin/**"
            ).hasRole("ADMIN")

            .requestMatchers(
                "/chef.html",
                "/api/chef/**"
            ).hasRole("CHEF")

            .requestMatchers(
                "/api/orders/**",
                "/api/wallet"
            ).hasRole("STUDENT")

            .requestMatchers(
                "/",
                "/index.html",
                "/api/menu"
            ).hasRole("STUDENT")

            .anyRequest().authenticated()
        );

        http.formLogin(login -> login

            .successHandler((request, response, authentication) -> {

                boolean admin = authentication.getAuthorities()
                    .stream().anyMatch(a ->
                        a.getAuthority().equals("ROLE_ADMIN"));

                boolean chef = authentication.getAuthorities()
                    .stream().anyMatch(a ->
                        a.getAuthority().equals("ROLE_CHEF"));

                if (admin) {
                    response.sendRedirect("/admin.html");
                } else if (chef) {
                    response.sendRedirect("/chef.html");
                } else {
                    response.sendRedirect("/");
                }
            })

            .permitAll()
        );

        http.logout(logout -> logout
            .logoutSuccessUrl("/login?logout")
            .invalidateHttpSession(true)
            .deleteCookies("JSESSIONID")
            .permitAll()
        );

        return http.build();
    }
}


