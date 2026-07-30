package com.windchill.wcadmin.user;

import jakarta.persistence.*;

@Entity
@Table(name = "role")
public class Role {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true) public String name;

    protected Role() {}

    public Role(String n) {
        name = n;
    }
}
