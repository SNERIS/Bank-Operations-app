package com.my1project.my1projecg.config;

import com.my1project.my1projecg.Repository.RoleRepository;
import com.my1project.my1projecg.entity.Role;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.CommandLineRunner;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DataInitializerTest {

    private final DataInitializer dataInitializer = new DataInitializer();

    @Test
    void initDatabase_createsUserAndAdminRolesWhenMissing() throws Exception {
        RoleRepository roleRepository = mock(RoleRepository.class);
        when(roleRepository.findByName(anyString())).thenReturn(Optional.empty());

        CommandLineRunner runner = dataInitializer.initDatabase(roleRepository);
        runner.run();

        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository, times(2)).save(captor.capture());

        List<String> names = captor.getAllValues().stream().map(Role::getName).toList();
        assertTrue(names.contains("USER"));
        assertTrue(names.contains("ADMIN"));
    }

    @Test
    void initDatabase_doesNotSaveWhenRolesExist() throws Exception {
        RoleRepository roleRepository = mock(RoleRepository.class);
        Role existing = new Role();
        existing.setName("USER");
        when(roleRepository.findByName(anyString())).thenReturn(Optional.of(existing));

        dataInitializer.initDatabase(roleRepository).run();

        verify(roleRepository, never()).save(any());
    }
}
