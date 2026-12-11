package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectMemberRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SkillResolutionHelper skillResolutionHelper;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            ProjectMemberRepository projectMemberRepository,
            SkillResolutionHelper skillResolutionHelper
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.skillResolutionHelper = skillResolutionHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectResponseDTO> getProjectById(Long id) {
        return projectRepository.findById(id)
                .map(ProjectResponseDTO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill query parameter must not be blank");
        }
        return projectRepository.findBySkillName(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Developer not found with id: " + developerId
            );
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        Developer owner = resolveDeveloper(dto.getOwnerId(), "Owner developer");
        String title = dto.getProjectTitle().trim();

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwner_DeveloperId(title, owner.getDeveloperId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has a project titled: " + title
            );
        }

        Project project = new Project();
        project.setProjectTitle(title);
        project.setDescription(dto.getDescription().trim());
        project.setGithubUrl(ServiceInputHelper.trimToNull(dto.getGithubUrl()));
        project.setOwner(owner);
        project.setTechStack(skillResolutionHelper.resolveSkills(dto.getTechStackIds()));
        project.setMembers(resolveMembers(dto.getMembers(), project));

        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Project existing = projectRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found with id: " + id
                ));

        Developer owner = resolveDeveloper(dto.getOwnerId(), "Owner developer");
        String title = dto.getProjectTitle().trim();

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
                title, owner.getDeveloperId(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has another project titled: " + title
            );
        }

        existing.setProjectTitle(title);
        existing.setDescription(dto.getDescription().trim());
        existing.setGithubUrl(ServiceInputHelper.trimToNull(dto.getGithubUrl()));
        existing.setOwner(owner);
        existing.setTechStack(skillResolutionHelper.resolveSkills(dto.getTechStackIds()));

        clearExistingMembers(existing);
        existing.setMembers(resolveMembers(dto.getMembers(), existing));

        Project saved = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO patchProject(Long id, PatchProjectRequestDTO dto) {
        Project existing = projectRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found with id: " + id
                ));

        Developer effectiveOwner = existing.getOwner();
        if (dto.getOwnerId() != null) {
            effectiveOwner = resolveDeveloper(dto.getOwnerId(), "Owner developer");
        }

        String effectiveTitle = existing.getProjectTitle();
        if (dto.getProjectTitle() != null) {
            effectiveTitle = ServiceInputHelper.requireNonBlank(dto.getProjectTitle(), "projectTitle");
        }

        if ((dto.getProjectTitle() != null || dto.getOwnerId() != null)
                && projectRepository.existsByProjectTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
                        effectiveTitle, effectiveOwner.getDeveloperId(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has another project titled: " + effectiveTitle
            );
        }

        existing.setProjectTitle(effectiveTitle);
        existing.setOwner(effectiveOwner);

        if (dto.getDescription() != null) {
            existing.setDescription(ServiceInputHelper.requireNonBlank(dto.getDescription(), "description"));
        }
        if (dto.getGithubUrl() != null) {
            existing.setGithubUrl(ServiceInputHelper.trimToNull(dto.getGithubUrl()));
        }
        if (dto.getTechStackIds() != null) {
            existing.setTechStack(skillResolutionHelper.resolveSkills(dto.getTechStackIds()));
        }
        if (dto.getMembers() != null) {
            clearExistingMembers(existing);
            existing.setMembers(resolveMembers(dto.getMembers(), existing));
        }

        Project saved = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(saved);
    }

    private Developer resolveDeveloper(Long developerId, String label) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        label + " not found with id: " + developerId
                ));
    }

    private void clearExistingMembers(Project project) {
        if (project.getMembers() != null && !project.getMembers().isEmpty()) {
            List<ProjectMember> oldMembers = new ArrayList<>(project.getMembers());
            project.getMembers().clear();
            projectMemberRepository.deleteAll(oldMembers);
            projectMemberRepository.flush();
        }
    }

    private List<ProjectMember> resolveMembers(List<ProjectMemberRequestDTO> memberRequests, Project project) {
        if (memberRequests == null || memberRequests.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> seenDeveloperIds = new HashSet<>();
        List<ProjectMember> members = new ArrayList<>();
        for (ProjectMemberRequestDTO memberRequest : memberRequests) {
            if (memberRequest == null || memberRequest.getDeveloperId() == null || memberRequest.getRole() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Each project member must specify developerId and role"
                );
            }
            Long memberDevId = memberRequest.getDeveloperId();
            if (!seenDeveloperIds.add(memberDevId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Duplicate member developerId in project members: " + memberDevId
                );
            }
            Developer memberDeveloper = resolveDeveloper(memberDevId, "Member developer");
            members.add(new ProjectMember(memberDeveloper, project, memberRequest.getRole()));
        }
        return members;
    }
}
