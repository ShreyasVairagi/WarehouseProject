package warehouse.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import warehouse.dto.LoginRequest;
import warehouse.dto.LoginResponse;
import warehouse.security.EmailNormalizer;
import warehouse.security.JwtService;

import java.util.List;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = EmailNormalizer.normalize(request.getEmail());

        Authentication authToken = UsernamePasswordAuthenticationToken.unauthenticated(
                normalizedEmail,
                request.getPassword()
        );

        Authentication authenticated;
        try {
            authenticated = authenticationManager.authenticate(authToken);
        } catch (AuthenticationException ex) {
            log.warn("Failed login attempt for email '{}'", normalizedEmail);
            throw ex;
        }

        UserDetails principal = (UserDetails) authenticated.getPrincipal();
        String token = jwtService.generateToken(principal);

        List<String> roles = authenticated.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        log.info("Successful login for user '{}' with roles {}", authenticated.getName(), roles);

        return new LoginResponse(
                token,
                "Bearer",
                authenticated.getName(),
                roles
        );
    }
}