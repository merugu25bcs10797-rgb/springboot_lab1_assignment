package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Shared helper for resolving Skill IDs via SkillRepository across services.
 */
@Component
public class SkillResolutionHelper {

    private final SkillRepository skillRepository;

    public SkillResolutionHelper(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : skillIds) {
            if (id == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill IDs must not contain null values");
            }
            uniqueIds.add(id);
        }

        List<Skill> resolved = skillRepository.findAllById(uniqueIds);
        if (resolved.size() != uniqueIds.size()) {
            Set<Long> foundIds = resolved.stream()
                    .map(Skill::getId)
                    .collect(Collectors.toSet());
            List<Long> missingIds = uniqueIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .toList();
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Skill(s) not found for IDs: " + missingIds
            );
        }

        return new ArrayList<>(resolved);
    }
}
