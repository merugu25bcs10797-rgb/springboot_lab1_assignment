package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectMemberRole;
import jakarta.validation.constraints.NotNull;

/**
 * Bounded summary input for assigning a Developer to a Project with a role.
 */
public class ProjectMemberRequestDTO {

    @NotNull(message = "Member developerId is required")
    private Long developerId;

    @NotNull(message = "Member role is required")
    private ProjectMemberRole role;

    public ProjectMemberRequestDTO() {}

    public ProjectMemberRequestDTO(Long developerId, ProjectMemberRole role) {
        this.developerId = developerId;
        this.role = role;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public ProjectMemberRole getRole() {
        return role;
    }

    public void setRole(ProjectMemberRole role) {
        this.role = role;
    }
}
