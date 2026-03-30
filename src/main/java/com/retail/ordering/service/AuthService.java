package com.retail.ordering.service;

import com.retail.ordering.dto.AuthResponse;
import com.retail.ordering.dto.LoginRequest;
import com.retail.ordering.dto.RegisterRequest;
import com.retail.ordering.exception.CustomException;
import com.retail.ordering.model.User;
import com.retail.ordering.repository.UserRepository;
import com.retail.ordering.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Business logic for user authentication and registration.
 *
 * <p>Delegates credential verification to Spring Security's
 * {@link AuthenticationManager} and issues a signed JWT on success.
 * Passwords are BCrypt-hashed before persistence.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    // ------------------------------------------------------------------ //
    //  Register
    // ------------------------------------------------------------------ //

    /**
     * Registers a new user with the ROLE_USER role.
     *
     * @param request validated registration payload
     * @return {@link AuthResponse} containing a JWT and user metadata
     * @throws CustomException if the email is already in use
     */
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw CustomException.conflict("Email address is already registered: " + request.getEmail());
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .roles(Set.of("ROLE_USER"))
                .enabled(true)
                .build();

        User savedUser = userRepository.save(user);
        log.info("New user registered: {}", savedUser.getEmail());

        return buildAuthResponse(savedUser);
    }

    // ------------------------------------------------------------------ //
    //  Login
    // ------------------------------------------------------------------ //

    /**
     * Authenticates an existing user and returns a JWT.
     *
     * @param request validated login payload
     * @return {@link AuthResponse} containing a JWT and user metadata
     * @throws org.springframework.security.authentication.BadCredentialsException if credentials are wrong
     */
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> CustomException.notFound("User", userDetails.getUsername()));

        log.info("User logged in: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private AuthResponse buildAuthResponse(User user) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("roles", user.getRoles());
        extraClaims.put("userId", user.getId());

        org.springframework.security.core.userdetails.User userDetails =
                new org.springframework.security.core.userdetails.User(
                        user.getEmail(), user.getPassword(),
                        user.getRoles().stream()
                                .map(org.springframework.security.core.authority.SimpleGrantedAuthority::new)
                                .toList()
                );

        String token = jwtUtil.generateToken(extraClaims, userDetails);

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRoles().iterator().next())
                .expiresIn(jwtUtil.getJwtExpirationMs())
                .build();
    }
}
