package org.universe912.demo.match;

import java.sql.SQLException;

import org.hibernate.JDBCException;
import org.hibernate.SessionFactory;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity 
@Table(name = "users")
public class User {
    @Column(name = "username", unique = true, nullable = false)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    public long getId() {
        return this.id;
    }

    protected User() {}

    public User(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public long persist(SessionFactory sf) {
        // TODO: Implement Duplicate Username Check
        return sf.fromTransaction(session -> {
            session.persist(this);
            return this.getId();
        });
    }

    public static String getPassswordHash(String rawPassword) {
        Argon2PasswordEncoder ae = new Argon2PasswordEncoder(16, 32, 1, 6000, 32);

        return ae.encode(rawPassword);
    }

    public boolean checkPassword(String inputPassword) {
        Argon2PasswordEncoder ae = new Argon2PasswordEncoder(16, 32, 1, 6000, 32);

        return ae.matches(inputPassword, passwordHash);
    }

    public User register(SessionFactory sf, String username, String password) {
        // Check username duplication
        if (
            sf.fromTransaction(session -> {
                var cb = session.getCriteriaBuilder();
                var query = cb.createQuery(User.class);
                var user = query.from(User.class);

                query.select(user)
                    .where(cb.equal(user.get("username"), username));

                return (session.createSelectionQuery(query).getResultCount() > 0);
            })
        ) {
            // TODO: username duplicate, throw exception
            return null;
        };
        
        // Get enctryped password
        String encryptedPassword = getPassswordHash(password);

        User user = new User(username, encryptedPassword);
        user.persist(sf);

        return user;
    }
}
