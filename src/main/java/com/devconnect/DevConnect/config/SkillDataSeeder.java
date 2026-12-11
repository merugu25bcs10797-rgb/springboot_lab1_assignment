package com.devconnect.DevConnect.config;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds default Skill records once on startup when the skills table is empty,
 * so Developer and Project endpoints can reference existing skill IDs immediately.
 */
@Component
public class SkillDataSeeder implements CommandLineRunner {

    private final SkillRepository skillRepository;

    public SkillDataSeeder(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public void run(String... args) {
        if (skillRepository.count() > 0) {
            return;
        }

        skillRepository.saveAll(List.of(
                new Skill("Java", "Backend"),
                new Skill("Spring Boot", "Backend"),
                new Skill("PostgreSQL", "Database"),
                new Skill("React", "Frontend"),
                new Skill("TypeScript", "Frontend"),
                new Skill("Python", "Backend"),
                new Skill("Docker", "DevOps"),
                new Skill("Kubernetes", "DevOps"),
                new Skill("Node.js", "Backend"),
                new Skill("GraphQL", "API")
        ));
    }
}
