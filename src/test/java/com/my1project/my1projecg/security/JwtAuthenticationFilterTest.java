package com.my1project.my1projecg.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ---------- shouldNotFilter ----------

    @Test
    void shouldNotFilter_skipsLoginAndRegister() {
        MockHttpServletRequest login = new MockHttpServletRequest();
        login.setServletPath("/api/auth/login");
        assertTrue(filter.shouldNotFilter(login));

        MockHttpServletRequest register = new MockHttpServletRequest();
        register.setServletPath("/api/auth/register");
        assertTrue(filter.shouldNotFilter(register));
    }

    @Test
    void shouldNotFilter_filtersOtherPaths() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/api/users/balance");
        assertFalse(filter.shouldNotFilter(request));
    }

    // ---------- doFilterInternal ----------

    @Test
    void doFilter_passesThroughWhenNoCookies() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(200, response.getStatus());
    }

    @Test
    void doFilter_passesThroughWhenJwtCookieBlank() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("jwt", "   "));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void doFilter_setsAuthenticationForValidToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("jwt", "valid.token"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("filan")
                .password("x")
                .authorities("USER")
                .build();

        when(jwtService.extractUsername("valid.token")).thenReturn("filan");
        when(userDetailsService.loadUserByUsername("filan")).thenReturn(userDetails);
        when(jwtService.isTokenValid("valid.token", "filan")).thenReturn(true);

        filter.doFilterInternal(request, response, chain);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("filan",
                ((UserDetails) SecurityContextHolder.getContext()
                        .getAuthentication().getPrincipal()).getUsername());
        verify(chain).doFilter(request, response);
    }

    @Test
    void doFilter_returns401ForExpiredToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("jwt", "expired.token"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        when(jwtService.extractUsername("expired.token"))
                .thenThrow(new ExpiredJwtException(null, null, "skaduar"));

        filter.doFilterInternal(request, response, chain);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("skaduar"));
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void doFilter_returns401ForInvalidToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("jwt", "bad.token"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        when(jwtService.extractUsername("bad.token"))
                .thenThrow(new MalformedJwtException("pavlefshëm"));

        filter.doFilterInternal(request, response, chain);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("pavlefshëm"));
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void doFilter_passesThroughWhenTokenInvalidForUser() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("jwt", "some.token"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("filan")
                .password("x")
                .authorities("USER")
                .build();

        when(jwtService.extractUsername("some.token")).thenReturn("filan");
        when(userDetailsService.loadUserByUsername("filan")).thenReturn(userDetails);
        when(jwtService.isTokenValid("some.token", "filan")).thenReturn(false);

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
    }
}
