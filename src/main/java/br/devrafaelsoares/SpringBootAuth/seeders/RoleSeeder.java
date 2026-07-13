package br.devrafaelsoares.SpringBootAuth.seeders;

import br.devrafaelsoares.SpringBootAuth.domain.user.Privilege;
import br.devrafaelsoares.SpringBootAuth.domain.user.PrivilegeEnum;
import br.devrafaelsoares.SpringBootAuth.domain.user.Role;
import br.devrafaelsoares.SpringBootAuth.domain.user.RoleEnum;
import br.devrafaelsoares.SpringBootAuth.repositories.PrivilegeRepository;
import br.devrafaelsoares.SpringBootAuth.repositories.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
@Order(1)
public class RoleSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final PrivilegeRepository privilegeRepository;

    @Override
    public void run(String... args) {
        log.info("Iniciando o seeder de Roles e Privileges...");

        for (PrivilegeEnum privilegeEnum : PrivilegeEnum.values()) {
            privilegeRepository.findByName(privilegeEnum.getValue()).orElseGet(() -> {
                Privilege privilege = Privilege.builder()
                        .name(privilegeEnum.getValue())
                        .description(privilegeEnum.getDescription())
                        .build();
                return privilegeRepository.save(privilege);
            });
        }
        log.info("Privilégios criados/verificados com sucesso.");

        createRoleIfNotFound(RoleEnum.USER, List.of(
                PrivilegeEnum.USER_READ
        ));

        createRoleIfNotFound(RoleEnum.SUPPORT, List.of(
                PrivilegeEnum.USER_READ,
                PrivilegeEnum.BILLING_READ,
                PrivilegeEnum.AUDIT_LOG_READ
        ));

        createRoleIfNotFound(RoleEnum.MANAGER, List.of(
                PrivilegeEnum.USER_READ,
                PrivilegeEnum.USER_CREATE,
                PrivilegeEnum.USER_UPDATE,
                PrivilegeEnum.BILLING_READ
        ));

        createRoleIfNotFound(RoleEnum.ADMIN, List.of(
                PrivilegeEnum.USER_READ,
                PrivilegeEnum.USER_CREATE,
                PrivilegeEnum.USER_UPDATE,
                PrivilegeEnum.BILLING_READ,
                PrivilegeEnum.BILLING_WRITE
        ));

        createRoleIfNotFound(RoleEnum.SUPER_ADMIN, Arrays.asList(PrivilegeEnum.values()));

        log.info("Seeder de Roles e Privileges finalizado.");
    }

    private void createRoleIfNotFound(RoleEnum roleEnum, List<PrivilegeEnum> privileges) {
        String roleName = roleEnum.name();
        if (!roleRepository.existsByName(roleName)) {
            Set<Privilege> rolePrivileges = new HashSet<>();
            for (PrivilegeEnum p : privileges) {
                privilegeRepository.findByName(p.getValue()).ifPresent(rolePrivileges::add);
            }

            Role newRole = Role.builder()
                    .name(roleName)
                    .description(roleEnum.getDescription())
                    .privileges(rolePrivileges)
                    .build();
            roleRepository.save(newRole);
            log.info("Role '{}' criada com sucesso.", roleName);
        }
    }
}
