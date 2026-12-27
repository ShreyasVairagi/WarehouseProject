package warehouse.model;

public class Employee {
    private int id;
    private String name;
    private String email;
    private String phone;
    private String address;
    private Role role;
    private String passwordHash;

    // Constructor for creating new records (before DB generates an ID)
    public Employee(String name, String email, String phone, String address, Role role){
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.role = role;
    }

    // Constructor for existing records retrieved from DB
    public Employee(int id, String name, String email, String phone, String address, Role role){
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.role = role;
    }

    // Constructor for existing records retrieved from DB (with password hash)
    public Employee(int id, String name, String email, String phone, String address, Role role, String passwordHash) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.role = role;
        this.passwordHash = passwordHash;
    }

    public Employee(String name, String email, String phone, String address, Role role, String passwordHash) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.role = role;
        this.passwordHash = passwordHash;
    }

    public Employee(int id) {
        this.id = id;
    }

    public int getId() {return id;}

    public String getName() {return name;}

    public String getEmail() {return email;}

    public String getPhone() {return phone;}

    public String getAddress() {return address;}

    public Role getRole() {return role;}

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
