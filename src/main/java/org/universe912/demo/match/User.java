package org.universe912.demo.match;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity 
@Table(name = "users")
public class User {
    @Column(name = "username", unique = true)
    private String username;

    @Column(name = "password_hash", unique = true)
    private String passwordHash;

    @Id 
    private long id;
}
