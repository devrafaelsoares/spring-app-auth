package br.devrafaelsoares.SpringBootAuth.seeders;

import br.devrafaelsoares.SpringBootAuth.domain.user.Privilege;
import br.devrafaelsoares.SpringBootAuth.domain.user.Role;
import br.devrafaelsoares.SpringBootAuth.domain.user.RoleEnum;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.repositories.PrivilegeRepository;
import br.devrafaelsoares.SpringBootAuth.repositories.RoleRepository;
import br.devrafaelsoares.SpringBootAuth.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PrivilegeRepository privilegeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        logger.info("Iniciando o seeder de dados...");
        loadPrivileges();
        loadRolesAndAssignPrivileges();
        loadAdminUser();
        logger.info("Seeder de dados finalizado.");
    }

    private void loadPrivileges() {
        createPrivilegeIfNotFound("USER_READ");
        createPrivilegeIfNotFound("USER_CREATE");
        createPrivilegeIfNotFound("USER_UPDATE");
        createPrivilegeIfNotFound("USER_DELETE");
        createPrivilegeIfNotFound("PROFILE_READ");
    }

    private void createPrivilegeIfNotFound(String name) {
        if (privilegeRepository.findByName(name).isEmpty()) {
            privilegeRepository.save(Privilege.builder().name(name).build());
            logger.info("Privilégio '{}' criado com sucesso.", name);
        }
    }

    private void loadRolesAndAssignPrivileges() {
        Privilege userRead = privilegeRepository.findByName("USER_READ").orElseThrow();
        Privilege userCreate = privilegeRepository.findByName("USER_CREATE").orElseThrow();
        Privilege userUpdate = privilegeRepository.findByName("USER_UPDATE").orElseThrow();
        Privilege userDelete = privilegeRepository.findByName("USER_DELETE").orElseThrow();
        Privilege profileRead = privilegeRepository.findByName("PROFILE_READ").orElseThrow();

        List<Privilege> adminPrivileges = new ArrayList<>(Arrays.asList(userRead, userCreate, userUpdate, userDelete, profileRead));
        createRoleIfNotFound(RoleEnum.ADMIN, adminPrivileges);

        List<Privilege> userPrivileges = new ArrayList<>(Arrays.asList(userRead, profileRead));
        createRoleIfNotFound(RoleEnum.USER, userPrivileges);
    }

    private void createRoleIfNotFound(
            RoleEnum roleEnum,
            Collection<Privilege> privileges
    ) {
        String roleName = roleEnum.name();
        Optional<Role> roleOptional = roleRepository.findByName(roleName);

        if (roleOptional.isEmpty()) {
            Role role = Role.builder()
                    .name(roleName)
                    .privileges(privileges)
                    .build();
            roleRepository.save(role);
            logger.info("Role '{}' criada com sucesso.", roleName);
        } else {
            Role role = roleOptional.get();
            role.setPrivileges(privileges);
            roleRepository.save(role);
            logger.info("Role '{}' atualizada com novos privilégios.", roleName);
        }
    }

    private void loadAdminUser() {
        String adminEmail = "admin@email.com";

        userRepository.findByEmail(adminEmail).ifPresent(userRepository::delete);
        logger.info("Criando usuário administrador...");

        Role adminRole = roleRepository.findByName(RoleEnum.ADMIN.name())
                .orElseThrow(() -> new RuntimeException("Erro: Role de administrador não encontrada."));

        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);

        User adminUser = new User();
        adminUser.setName("Administrador");
        adminUser.setUsername("admin");
        adminUser.setEmail(adminEmail);
        adminUser.setPassword(passwordEncoder.encode("admin123"));
        adminUser.setRoles(roles);
        adminUser.setEnabled(true);

        userRepository.save(adminUser);
        logger.info("Usuário administrador criado com sucesso.");
    }
}
