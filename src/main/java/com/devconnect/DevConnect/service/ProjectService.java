package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;

import java.util.List;
import java.util.Optional;

public interface ProjectService {

    List<ProjectResponseDTO> getAllProjects();

    Optional<ProjectResponseDTO> getProjectById(Long id);

    List<ProjectResponseDTO> getProjectsBySkill(String skill);

    List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId);

    ProjectResponseDTO createProject(CreateProjectRequestDTO createProjectRequestDTO);

    ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO updateProjectRequestDTO);

    ProjectResponseDTO patchProject(Long id, PatchProjectRequestDTO patchProjectRequestDTO);
}
