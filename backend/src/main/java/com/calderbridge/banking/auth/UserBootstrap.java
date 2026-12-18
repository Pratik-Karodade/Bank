package com.calderbridge.banking.auth;

import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import java.security.SecureRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the demo logins on an empty user table: <code>admin</code> and <code>user1..user5</code>
 * (customers CUST-00001..00005). Passwords come from the environment; if unset, a random one is generated
 * and logged once. No password is committed to the repository.
 */
@Component
public class UserBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(UserBootstrap.class);
    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final AppUserRepository users;
    private final CustomerRepository customers;
    private final PasswordEncoder encoder;
    private final String adminPassword;
    private final String userPassword;
    private final boolean simpleLogins;

    public UserBootstrap(AppUserRepository users, CustomerRepository customers, PasswordEncoder encoder,
                         @Value("${bank.security.admin-password:}") String adminPassword,
                         @Value("${bank.security.demo-user-password:}") String userPassword,
                         @Value("${bank.security.simple-demo-logins:false}") boolean simpleLogins) {
        this.simpleLogins = simpleLogins;
        this.users = users; this.customers = customers; this.encoder = encoder;
        this.adminPassword = adminPassword; this.userPassword = userPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;
        String adminPw = pick(adminPassword, "admin");
        String userPw = pick(userPassword, simpleLogins ? "user3..user5" : "user1..user5");
        if (simpleLogins) log.warn("simple-demo-logins is ON: user1/user2 have the username as password. Local use only.");
        users.save(new AppUser("admin", encoder.encode(adminPw), Role.ADMIN, null));
        for (int i = 1; i <= 5; i++) {
            customers.findByCustomerRef(String.format("CUST-%05d", i)).ifPresent(c ->
                users.save(new AppUser("user" + c.getId(), encoder.encode(simpleLogins && c.getId() <= 2 ? "user" + c.getId() : userPw), Role.USER, c.getId())));
        }
    }

    private String pick(String configured, String who) {
        if (!configured.isBlank()) return configured;
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) sb.append(ALPHABET.charAt(r.nextInt(ALPHABET.length())));
        log.warn("No password configured for {}; generated one for this run: {}", who, sb);
        return sb.toString();
    }
}
