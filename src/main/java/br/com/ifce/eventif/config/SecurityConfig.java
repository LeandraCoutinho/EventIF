package br.com.ifce.eventif.config;

import java.time.Clock;
import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import br.com.ifce.eventif.repository.UsuarioRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/eventos/**", "/cadastro", "/login", "/css/**", "/js/**", "/images/**", "/error").permitAll()
                        .requestMatchers("/minhas-inscricoes/**", "/inscricoes/**", "/certificados/**").hasRole("PARTICIPANTE")
                        .requestMatchers("/organizador/**").hasRole("ORGANIZADOR")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", false)
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/acesso-negado"));

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarioRepository) {
        return email -> {
            String normalizado = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
            return usuarioRepository.findByEmailWithPerfis(normalizado)
                    .map(usuario -> User.withUsername(usuario.getEmail())
                            .password(usuario.getSenha())
                            .disabled(!usuario.isAtivo())
                            .authorities(usuario.getPerfis().stream()
                                    .map(p -> new SimpleGrantedAuthority(p.getNome()))
                                    .toList())
                            .build())
                    .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));
        };
    }
}
