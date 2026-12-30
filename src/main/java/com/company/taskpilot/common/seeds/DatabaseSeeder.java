package com.company.taskpilot.common.seeds;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seeder", name = "enabled", havingValue = "true")
public class DatabaseSeeder implements CommandLineRunner {
  private final ApplicationContext context;

  @Override
  public void run(String @NonNull ... args) {

    log.info("========== DATABASE SEEDER STARTED ==========");

    Map<String, Seeder> seeders = context.getBeansOfType(Seeder.class);

    log.info("Total seeders: {}", seeders.size());

    seeders
        .values()
        .forEach(
            seeder -> {
              log.info("Executing: {}", seeder.getClass().getSimpleName());
              seeder.seed();
            });

    log.info("========== DATABASE SEEDER COMPLETED ==========");
  }
}
