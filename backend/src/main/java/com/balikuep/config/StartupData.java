package com.balikuep.config;

import com.balikuep.auth.AuthService;
import com.balikuep.category.Category;
import com.balikuep.category.CategoryRepository;
import com.balikuep.user.Role;
import com.balikuep.user.User;
import com.balikuep.user.UserRepository;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Adds the first categories and the administrator to a new database. */
@Component
public class StartupData implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupData.class);

    private static final List<String> FIRST_CATEGORIES = List.of(
            "Bags", "Books and notes", "Clothing", "Electronics", "IDs and cards",
            "Keys", "Umbrellas and tumblers", "Wallets and purses", "Other");

    private final CategoryRepository categories;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties.Admin admin;

    public StartupData(CategoryRepository categories, UserRepository users,
                       PasswordEncoder passwordEncoder, AppProperties properties) {
        this.categories = categories;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.admin = properties.admin();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (categories.count() == 0) {
            categories.saveAll(FIRST_CATEGORIES.stream().map(Category::new).toList());
        }
        createAdmin();
    }

    private void createAdmin() {
        if (!Stream.of(admin.email(), admin.password()).allMatch(StringUtils::hasText)) {
            log.warn("ADMIN_EMAIL or ADMIN_PASSWORD is empty, so no administrator was created");
            return;
        }
        String email = AuthService.normalizeEmail(admin.email());
        users.findByEmail(email).ifPresentOrElse(
                existing -> {
                    if (existing.getRole() != Role.ADMIN) {
                        log.warn("ADMIN_EMAIL belongs to a normal account. It was not made an administrator");
                    }
                },
                () -> users.save(new User("BalikUEP Admin", email, "Not provided",
                        passwordEncoder.encode(admin.password()), Role.ADMIN)));
    }
}
