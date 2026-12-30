package com.company.ecommerce.modules.role.seeder;

import com.company.ecommerce.common.seeds.Seeder;
import com.company.ecommerce.modules.role.entity.Permission;
import com.company.ecommerce.modules.role.enums.SystemPermission;
import com.company.ecommerce.modules.role.repository.PermissionRepository;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Synchronizes {@link SystemPermission} definitions into the {@code permissions} table. */
@Component
@RequiredArgsConstructor
@Order(2)
public class PermissionSeeder implements Seeder {

  private final PermissionRepository permissionRepository;

  @Override
  @Transactional
  public void seed() {
    Map<String, Permission> existingByKey =
        permissionRepository.findAll().stream()
            .collect(
                Collectors.toMap(
                    p -> key(p.getResource(), p.getAction()), Function.identity(), (a, b) -> a));

    List<Permission> toSave = new ArrayList<>();
    for (SystemPermission definition : SystemPermission.values()) {
      String lookupKey = key(definition.getResource(), definition.getAction());
      Permission existing = existingByKey.get(lookupKey);
      if (existing == null) {
        Permission permission = new Permission();
        permission.setResource(definition.getResource());
        permission.setAction(definition.getAction());
        toSave.add(permission);
      } else if (!existing.getResource().equals(definition.getResource())
          || !existing.getAction().equals(definition.getAction())) {
        existing.setResource(definition.getResource());
        existing.setAction(definition.getAction());
        toSave.add(existing);
      }
    }

    if (!toSave.isEmpty()) {
      permissionRepository.saveAll(toSave);
    }
  }

  private static String key(String resource, String action) {
    return resource.trim().toLowerCase() + "::" + action.trim().toLowerCase();
  }
}
