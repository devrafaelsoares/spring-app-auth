package br.devrafaelsoares.SpringBootAuth.seeders;

import br.devrafaelsoares.SpringBootAuth.domain.user.Role;
import br.devrafaelsoares.SpringBootAuth.domain.user.RoleEnum;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.repositories.RoleRepository;
import br.devrafaelsoares.SpringBootAuth.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
@DependsOn("roleSeeder")
@RequiredArgsConstructor
@Order(2)
public class DataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.name}")
    private String adminName;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(String... args) {
        logger.info("Iniciando o seeder de dados (Usuários)...");
        loadAdminUser();
        logger.info("Seeder de dados finalizado.");
    }

    private void loadAdminUser() {
        userRepository.findByEmail(adminEmail).ifPresent(userRepository::delete);
        logger.info("Criando usuário administrador...");

        Role adminRole = roleRepository.findByName(RoleEnum.SUPER_ADMIN.name())
                .orElseThrow(() -> new RuntimeException("Erro: Role de administrador não encontrada."));

        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);

        User adminUser = new User();
        adminUser.setName(adminName);
        adminUser.setUsername(adminUsername);
        adminUser.setEmail(adminEmail);
        adminUser.setPassword(passwordEncoder.encode(adminPassword));
        adminUser.setRoles(roles);
        adminUser.setEnabled(true);

        userRepository.save(adminUser);
        logger.info("Usuário administrador criado com sucesso.");
    }
}
