package warehouse.dto;

import warehouse.model.Role;

public class EmployeeResponse {

    private final int id;
    private final String name;
    private final String email;
    private final String phone;
    private final String address;
    private final Role role;

    public EmployeeResponse(
            int id,
            String name,
            String email,
            String phone,
            String address,
            Role role
    ) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.role = role;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public Role getRole() {
        return role;
    }
}