package com.enbuenasmanos.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HU-02 y HU-03: inicio de sesion y permisos por rol.
 * Cada rol solo entra a su seccion; cualquier otra accion se rechaza.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Visitante (sin sesion)
                .requestMatchers("/", "/cuidadores", "/cuidadores/*", "/login", "/registro", "/registro/**",
                                 "/acceso-denegado", "/css/**", "/img/**", "/js/**", "/error").permitAll()
                // Una seccion por rol
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/coordinador/**").hasRole("COORDINADOR")
                .requestMatchers("/cuidador/**").hasRole("CUIDADOR")
                .requestMatchers("/familiar/**").hasRole("FAMILIAR")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("correo")
                .passwordParameter("password")
                .defaultSuccessUrl("/panel", true)
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?salio")
                .permitAll())
            .exceptionHandling(ex -> ex.accessDeniedPage("/acceso-denegado"));
        return http.build();
    }
}
