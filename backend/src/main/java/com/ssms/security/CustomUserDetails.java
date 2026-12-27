package com.ssms.security;

import com.ssms.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

public class CustomUserDetails implements UserDetails {
    private final Long id;
    private final Long institutionId;
    private final String username;
    private final String email;
    private final String password;
    private final String fullName;
    private final boolean active;
    private final Set<String> roleNames;
    private final Set<GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.id = user.getId();
        this.institutionId = user.getInstitution() != null ? user.getInstitution().getId() : null;
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.password = user.getPasswordHash();
        this.fullName = user.getFullName();
        this.active = !user.isDeleted() && "ACTIVE".equalsIgnoreCase(user.getStatus());
        this.roleNames = new HashSet<>();
        this.authorities = new HashSet<>();
        user.getRoles().forEach(role -> {
            this.roleNames.add(role.getName());
            this.authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
            role.getPermissions().forEach(p ->
                    this.authorities.add(new SimpleGrantedAuthority("PERM_" + p.getCode())));
        });
    }

    public Long getId() { return id; }
    public Long getInstitutionId() { return institutionId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public Set<String> getRoleNames() { return roleNames; }
    public boolean hasRole(String role) { return roleNames.contains(role); }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public String getPassword() { return password; }
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return active; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return active; }
}
