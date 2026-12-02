package com.citafy.citafy.config;

import com.citafy.citafy.repository.UsuarioRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;

import java.util.Locale;

@Configuration
public class SeguridadConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    @Bean
    UserDetailsService cuentas(UsuarioRepository usuarios) {
        return correo -> {
            var cuenta = usuarios.findByCorreo(correo.strip().toLowerCase(Locale.ROOT))
                    .orElseThrow(() -> new UsernameNotFoundException("Cuenta desconocida"));

            return User.withUsername(cuenta.getCorreo())
                    .password(cuenta.getClaveHash())
                    .roles(cuenta.isRecepcion() ? "RECEPCION" : "USUARIO")
                    .build();
        };
    }

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(reglas -> reglas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/negocios/{id}").permitAll()
                        .requestMatchers("/", "/registro", "/ingresar", "/error",
                                "/negocios", "/css/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers("/citas/**", "/clientes/**", "/profesionales/**",
                                "/servicios/**", "/negocio/seleccionar").hasRole("RECEPCION")
                        .anyRequest().authenticated())
                .formLogin(login -> login
                        .loginPage("/ingresar")
                        .loginProcessingUrl("/ingresar")
                        .usernameParameter("correo")
                        .passwordParameter("clave")
                        .defaultSuccessUrl("/mi-cuenta", false)
                        .failureUrl("/ingresar?error")
                        .permitAll())
                .logout(salir -> salir
                        .logoutUrl("/salir")
                        .logoutSuccessUrl("/ingresar?salida")
                        .permitAll())
                .build();
    }
}