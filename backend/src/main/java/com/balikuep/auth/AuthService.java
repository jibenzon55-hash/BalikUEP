package com.balikuep.auth;

import com.balikuep.common.ApiException;
import com.balikuep.user.Role;
import com.balikuep.user.User;
import com.balikuep.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final String unusedHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.unusedHash = passwordEncoder.encode("no account uses this password");
    }

    public AuthResponse register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This password is too long. Use at most 72 characters.");
        }
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw emailTaken();
        }
        // The role is always USER, whatever the request contains (FR-1.4)
        User user = new User(request.fullName(), email, request.contactNumber(),
                passwordEncoder.encode(request.password()), Role.USER);
        try {
            return signIn(users.save(user));
        } catch (DataIntegrityViolationException ex) {
            // Two people registered the same email at the same moment
            throw emailTaken();
        }
    }

    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(normalizeEmail(request.email())).orElse(null);
        // Check a password even when the email is unknown. Otherwise the faster
        // reply would reveal which emails have accounts.
        String hash = user == null ? unusedHash : user.getPasswordHash();
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !passwordMatches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "The email or password is incorrect.");
        }
        return signIn(user);
    }

    public UserResponse currentUser(long userId) {
        return users.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Log in to continue."));
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private AuthResponse signIn(User user) {
        return new AuthResponse(tokens.createToken(user), UserResponse.from(user));
    }

    private ApiException emailTaken() {
        return new ApiException(HttpStatus.CONFLICT, "This email already has an account. Log in instead.");
    }
}
