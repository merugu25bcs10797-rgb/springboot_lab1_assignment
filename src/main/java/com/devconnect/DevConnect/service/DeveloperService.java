package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;

import java.util.List;
import java.util.Optional;

public interface DeveloperService {

    List<DeveloperResponseDTO> getAllDevelopers();

    Optional<DeveloperResponseDTO> getDeveloperById(Long developerId);

    List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, int count);

    DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO createDeveloperRequestDTO);

    DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO updateDeveloperRequestDTO);

    DeveloperResponseDTO patchDeveloper(Long developerId, PatchDeveloperRequestDTO patchDeveloperRequestDTO);
}
