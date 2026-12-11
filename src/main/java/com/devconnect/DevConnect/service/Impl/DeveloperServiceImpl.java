package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolutionHelper skillResolutionHelper;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            SkillResolutionHelper skillResolutionHelper
    ) {
        this.developerRepository = developerRepository;
        this.skillResolutionHelper = skillResolutionHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponseDTO> getDeveloperById(Long developerId) {
        return developerRepository.findById(developerId)
                .map(DeveloperResponseDTO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, int count) {
        if (skill == null || skill.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill query parameter must not be blank");
        }

        Stream<Developer> stream = developerRepository.getDeveloperBySkill(skill.trim()).stream();

        if (name != null && !name.isBlank()) {
            String normalizedName = name.trim().toLowerCase();
            stream = stream.filter(dev -> dev.getName() != null
                    && dev.getName().toLowerCase().contains(normalizedName));
        }

        if (count > 0) {
            stream = stream.limit(count);
        }

        return stream.map(DeveloperResponseDTO::from).toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO dto) {
        String email = dto.getEmail().trim();
        String phone = dto.getPhoneNumber().trim();

        if (developerRepository.existsByEmailOrPhoneNumber(email, phone)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A developer with this email or phone number already exists"
            );
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(dto.getName().trim());
        newDeveloper.setEmail(email);
        newDeveloper.setPhoneNumber(phone);
        newDeveloper.setBio(dto.getBio().trim());
        newDeveloper.setGitHubURL(ServiceInputHelper.trimToNull(dto.getGithubUrl()));
        newDeveloper.setLinkedInURL(ServiceInputHelper.trimToNull(dto.getLinkedInUrl()));
        newDeveloper.setYearsOfExperience(dto.getYearsOfExperience());
        newDeveloper.setSkills(skillResolutionHelper.resolveSkills(dto.getSkillIds()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO dto) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Developer not found with id: " + developerId
                ));

        String email = dto.getEmail().trim();
        String phone = dto.getPhoneNumber().trim();
        validateUniqueEmailAndPhone(email, phone, developerId);

        existing.setName(dto.getName().trim());
        existing.setEmail(email);
        existing.setPhoneNumber(phone);
        existing.setBio(dto.getBio().trim());
        existing.setGitHubURL(ServiceInputHelper.trimToNull(dto.getGithubUrl()));
        existing.setLinkedInURL(ServiceInputHelper.trimToNull(dto.getLinkedInUrl()));
        existing.setYearsOfExperience(dto.getYearsOfExperience());
        existing.setSkills(skillResolutionHelper.resolveSkills(dto.getSkillIds()));
        existing.setUpdatedAt(LocalDateTime.now());

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO patchDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Developer not found with id: " + developerId
                ));

        if (dto.getName() != null) {
            existing.setName(ServiceInputHelper.requireNonBlank(dto.getName(), "name"));
        }
        if (dto.getEmail() != null) {
            String email = ServiceInputHelper.requireNonBlank(dto.getEmail(), "email");
            if (developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another developer already uses email: " + email
                );
            }
            existing.setEmail(email);
        }
        if (dto.getPhoneNumber() != null) {
            String phone = ServiceInputHelper.requireNonBlank(dto.getPhoneNumber(), "phoneNumber");
            if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phone, developerId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another developer already uses phone number: " + phone
                );
            }
            existing.setPhoneNumber(phone);
        }
        if (dto.getBio() != null) {
            existing.setBio(ServiceInputHelper.requireNonBlank(dto.getBio(), "bio"));
        }
        if (dto.getGithubUrl() != null) {
            existing.setGitHubURL(ServiceInputHelper.trimToNull(dto.getGithubUrl()));
        }
        if (dto.getLinkedInUrl() != null) {
            existing.setLinkedInURL(ServiceInputHelper.trimToNull(dto.getLinkedInUrl()));
        }
        if (dto.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(dto.getYearsOfExperience());
        }
        if (dto.getSkillIds() != null) {
            existing.setSkills(skillResolutionHelper.resolveSkills(dto.getSkillIds()));
        }

        existing.setUpdatedAt(LocalDateTime.now());
        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private void validateUniqueEmailAndPhone(String email, String phone, Long developerId) {
        if (developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another developer already uses email: " + email
            );
        }
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phone, developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another developer already uses phone number: " + phone
            );
        }
    }
}
