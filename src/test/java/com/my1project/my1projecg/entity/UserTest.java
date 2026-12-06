package com.my1project.my1projecg.entity;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void getAuthorities_mapsRolesToGrantedAuthorities() {
        Role userRole = new Role();
        userRole.setName("USER");
        Role adminRole = new Role();
        adminRole.setName("ADMIN");

        User user = new User();
        user.getRoles().add(userRole);
        user.getRoles().add(adminRole);

        assertTrue(user.getAuthorities().contains(new SimpleGrantedAuthority("USER")));
        assertTrue(user.getAuthorities().contains(new SimpleGrantedAuthority("ADMIN")));
        assertEquals(2, user.getAuthorities().size());
    }

    @Test
    void accountFlags_areAllTrue() {
        User user = new User();

        assertTrue(user.isAccountNonExpired());
        assertTrue(user.isAccountNonLocked());
        assertTrue(user.isCredentialsNonExpired());
        assertTrue(user.isEnabled());
    }

    @Test
    void balance_defaultsToZero() {
        assertEquals(0.0, new User().getBalance());
    }
}
