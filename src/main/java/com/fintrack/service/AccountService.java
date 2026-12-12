package com.fintrack.service;

import com.fintrack.dto.*;
import com.fintrack.entity.User;
import com.fintrack.exception.ConflictException;
import com.fintrack.repository.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

@Service
@Validated
public class AccountService {
    private final UserService users;
    private final ClientRepository clients;
    private final PasswordEncoder passwords;
    private final AuditService audit;

    public AccountService(UserService users, ClientRepository clients, PasswordEncoder passwords, AuditService audit) {
        this.users=users; this.clients=clients; this.passwords=passwords; this.audit=audit;
    }

    public User account(String username) { return users.byUsername(username); }

    @Transactional
    public void update(String username, @Valid ProfileRequest request) {
        User user = account(username);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        clients.findByEmail(email).filter(c -> !c.getId().equals(user.getClient().getId()))
                .ifPresent(c -> {throw new ConflictException("Email is already registered");});
        user.getClient().updateProfile(request.firstName().trim(), request.lastName().trim(), email);
        audit.record(user.getClient().getId(),"PROFILE_UPDATED","Client",user.getClient().getId());
    }

    @Transactional
    public void changePassword(String username, @Valid PasswordRequest request) {
        User user = account(username);
        if (!passwords.matches(request.currentPassword(),user.getPasswordHash()))
            throw new IllegalArgumentException("Current password is incorrect");
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Password must be at most 72 UTF-8 bytes");
        user.changePassword(passwords.encode(request.newPassword()));
        audit.record(user.getClient().getId(),"PASSWORD_CHANGED","User",user.getId());
    }
}
