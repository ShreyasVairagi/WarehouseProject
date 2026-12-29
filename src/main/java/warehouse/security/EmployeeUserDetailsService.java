package warehouse.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import warehouse.dao.EmployeeDAO;
import warehouse.model.Employee;

@Service
public class EmployeeUserDetailsService implements UserDetailsService {

    private final EmployeeDAO employeeDAO;

    public EmployeeUserDetailsService(EmployeeDAO employeeDAO) {
        this.employeeDAO = employeeDAO;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String normalizedEmail = EmailNormalizer.normalize(username);
        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            throw new UsernameNotFoundException("Employee not found");
        }

        Employee employee = employeeDAO.findByEmail(normalizedEmail);
        if (employee == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }

        String passwordHash = employee.getPasswordHash();
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new UsernameNotFoundException("No password configured for user: " + username);
        }

        return User.builder()
                .username(employee.getEmail())
                .password(passwordHash)
                .roles(employee.getRole().name())
                .build();
    }
}