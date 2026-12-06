package com.my1project.my1projecg.config;

import com.my1project.my1projecg.Repository.UserRepository;
import com.my1project.my1projecg.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationConfigTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApplicationConfig applicationConfig;

    @Test
    void userDetailsService_loadsUserByUsername() {
        User user = new User();
        user.setUsername("filan");
        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));

        UserDetailsService service = applicationConfig.userDetailsService();
        UserDetails details = service.loadUserByUsername("filan");

        assertEquals("filan", details.getUsername());
    }

    @Test
    void userDetailsService_throwsWhenUserMissing() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        UserDetailsService service = applicationConfig.userDetailsService();

        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("ghost"));
    }
}
