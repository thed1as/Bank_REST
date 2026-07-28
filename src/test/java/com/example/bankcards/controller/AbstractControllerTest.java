package com.example.bankcards.controller;

import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.security.JwtFilter;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@WebMvcTest
@AutoConfigureMockMvc
public abstract class AbstractControllerTest {
    @MockitoBean
    protected JwtFilter jwtFilter;

    @MockitoBean
    protected UserRepository userRepository;

    @BeforeEach
    void setupSecurityMock() throws Exception {
        doAnswer(invocation -> {
            var request = invocation.getArgument(0, jakarta.servlet.ServletRequest.class);
            var response = invocation.getArgument(1, jakarta.servlet.ServletResponse.class);
            var chain = invocation.getArgument(2, jakarta.servlet.FilterChain.class);

            chain.doFilter(request, response);
            return null;
        }).when(jwtFilter).doFilter(any(), any(), any());
    }

}
