package com.teachus.backend.security;

import com.teachus.backend.entity.Role;
import com.teachus.backend.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Getter
public class TeachUsUserDetails implements UserDetails {

    private final Long userId;
    private final String publicId;
    private final Long collegeId;
    private final String username;
    private final String email;
    private final String passwordHash;
    private final Role.RoleName role;
    private final boolean active;
    private final boolean collegeActive;
    private final boolean accountLocked;
    private final Instant lockedUntil;
    private final Collection<? extends GrantedAuthority> authorities;

    public TeachUsUserDetails(User user) {
        this.userId = user.getId();
        this.publicId = user.getPublicId();
        this.collegeId = user.getCollege().getId();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole().getName();
        this.active = user.isActive();
        this.collegeActive = user.getCollege().isActive();
        this.accountLocked = user.isAccountLocked();
        this.lockedUntil = user.getLockedUntil();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + this.role.name()));
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !accountLocked || (lockedUntil != null && Instant.now().isAfter(lockedUntil));
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active && collegeActive;
    }
}