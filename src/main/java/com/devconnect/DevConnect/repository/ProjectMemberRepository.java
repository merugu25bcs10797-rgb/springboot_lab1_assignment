package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    void deleteByProject_ProjectId(Long projectId);

    boolean existsByProject_ProjectIdAndDeveloper_DeveloperId(Long projectId, Long developerId);
}
