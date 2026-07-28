package com.example.bankcards.service;

import com.example.bankcards.dto.response.UserResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.mapper.UserMapper;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.security.CustomUserDetails;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    private User user;
    private UserResponse response;

    @BeforeEach
    void setUp() {

        user = User.builder()
                .id(UUID.randomUUID())
                .username("john")
                .email("john@test.com")
                .build();

        response = UserResponse.builder()
                .id(user.getId())
                .username("john")
                .build();
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAll_shouldReturnUsers() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<User> page = new PageImpl<>(List.of(user));

        when(userRepository.findAll(pageable)).thenReturn(page);
        when(userMapper.toUserResponse(user)).thenReturn(response);

        Page<UserResponse> result = userService.getAll(pageable);

        assertThat(result.getContent()).containsExactly(response);

        verify(userRepository).findAll(pageable);
        verify(userMapper).toUserResponse(user);
    }

    @Test
    void getAll_shouldReturnEmptyPage() {

        Pageable pageable = PageRequest.of(0, 10);

        when(userRepository.findAll(pageable)).thenReturn(Page.empty());

        Page<UserResponse> result = userService.getAll(pageable);

        assertThat(result).isEmpty();

        verify(userMapper, never()).toUserResponse(any());
    }

    @Test
    void getUserById_shouldReturnUser() {

        when(userRepository.findById(user.getId()))
                .thenReturn(Optional.of(user));

        when(userMapper.toUserResponse(user))
                .thenReturn(response);

        UserResponse result = userService.getUserById(user.getId());

        assertThat(result).isEqualTo(response);
    }

    @Test
    void getUserById_shouldThrow_whenNotFound() {

        UUID id = UUID.randomUUID();

        when(userRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(id))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("user not found");
    }

    @Test
    void getCurrentUserId_shouldReturnCurrentUserId() {

        CustomUserDetails details = new CustomUserDetails(user);

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());

        SecurityContextHolder.getContext().setAuthentication(authentication);

        UUID result = userService.getCurrentUserId();

        assertThat(result).isEqualTo(user.getId());
    }

    @Test
    void getCurrentUserId_shouldThrow_whenAuthenticationIsNull() {

        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> userService.getCurrentUserId())
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("User isn't authenticated or token is invalid");
    }

    @Test
    void getCurrentUserId_shouldThrow_whenPrincipalIsInvalid() {

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken("anonymous", null);

        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertThatThrownBy(() -> userService.getCurrentUserId())
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("User isn't authenticated or token is invalid");
    }

    @Test
    void getCurrentUserId_shouldThrow_whenNotAuthenticated() {

        CustomUserDetails details = new CustomUserDetails(user);

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(details, null);

        authentication.setAuthenticated(false);

        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertThatThrownBy(() -> userService.getCurrentUserId())
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("User isn't authenticated or token is invalid");
    }
}