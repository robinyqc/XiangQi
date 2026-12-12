package org.universe912.demo.match.user;

import java.sql.SQLException;

import org.hibernate.JDBCException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.universe912.demo.match.user.exceptions.UserDuplicateException;
import org.universe912.demo.match.user.exceptions.UserException;
import org.universe912.demo.match.user.exceptions.UserNotFoundException;
import org.universe912.demo.match.user.exceptions.UserPasswordWrongException;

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
        return sf.fromTransaction(session -> {
            session.persist(this);
            return this.getId();
        });
    }

    public void update(SessionFactory sf) {
        sf.inTransaction(session -> {
            session.merge(this);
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

    public static User register(SessionFactory sf, String username, String password) throws UserException {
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
            throw new UserDuplicateException("Duplicate User");
        };
        
        // Get enctryped password
        String encryptedPassword = getPassswordHash(password);

        User user = new User(username, encryptedPassword);
        user.persist(sf);

        return user;
    }

    public String getUsername() {
        return username;
    }

    public static User login(SessionFactory sf, String username, String password) throws UserException {
        User user = sf.fromTransaction(session -> {
            var cb = session.getCriteriaBuilder();
            var query = cb.createQuery(User.class);
            var user1 = query.from(User.class);

            query.select(user1)
                 .where(cb.equal(user1.get("username"), username));

            User[] users = session.createSelectionQuery(query).getResultList().toArray(new User[]{});

            if (users.length == 0) {
                return null;
            }

            return users[0];
        });

        // User Not Found
        if (user == null) {
            throw new UserNotFoundException("User Not Found");
        }

        if (
            user.checkPassword(password)
        ) {
            return user;
        } else {
            throw new UserPasswordWrongException("Wrong Password");
        }
    }
}
