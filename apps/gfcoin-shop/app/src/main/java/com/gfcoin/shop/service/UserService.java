package com.gfcoin.shop.service;

import com.gfcoin.shop.model.User;
import com.gfcoin.shop.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.regex.Pattern;

@Service
public class UserService implements UserDetailsService {

    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9_.-]{3,30}$");

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final BigDecimal initialBalance;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder,
                       @Value("${app.initial-balance}") BigDecimal initialBalance) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.initialBalance = initialBalance;
    }

    /** Cadastra um usuário novo com o saldo inicial de GFCoin (padrão: 1000). */
    @Transactional
    public User register(String username, String password) {
        String name = username == null ? "" : username.trim();
        if (!USERNAME.matcher(name).matches()) {
            throw new BusinessException("Usuário deve ter de 3 a 30 caracteres (letras, números, _ . -).");
        }
        if (password == null || password.length() < 6) {
            throw new BusinessException("A senha deve ter pelo menos 6 caracteres.");
        }
        if (users.existsByUsernameIgnoreCase(name)) {
            throw new BusinessException("Este nome de usuário já está em uso.");
        }
        return users.save(new User(name, passwordEncoder.encode(password), initialBalance));
    }

    @Transactional(readOnly = true)
    public User getByUsername(String username) {
        return users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User u = users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));
        return org.springframework.security.core.userdetails.User
                .withUsername(u.getUsername())
                .password(u.getPasswordHash())
                .roles("USER")
                .build();
    }
}
