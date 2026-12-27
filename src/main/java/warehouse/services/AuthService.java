package warehouse.services;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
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

        Authentication authenticated = authenticationManager.authenticate(authToken);

        UserDetails principal = (UserDetails) authenticated.getPrincipal();
        String token = jwtService.generateToken(principal);

        List<String> roles = authenticated.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return new LoginResponse(
                token,
                "Bearer",
                authenticated.getName(),
                roles
        );
    }
}