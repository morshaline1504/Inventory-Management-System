
package com.system.model;

public class Employee {
    private int id;
    private String name;
    private String phone;
    private String address;
    private String status;

    public Employee(int id, String name, String phone, String address, String status) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.status = status;
    }


    public int getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getStatus() { return status; }
}
