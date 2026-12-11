package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class DevConnectApiTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;
    private Long javaSkillId;
    private Long springSkillId;
    private Long reactSkillId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        List<Skill> skills = skillRepository.findAll();
        javaSkillId = skills.stream()
                .filter(s -> s.getName().equalsIgnoreCase("Java"))
                .findFirst().orElseThrow().getId();
        springSkillId = skills.stream()
                .filter(s -> s.getName().equalsIgnoreCase("Spring Boot"))
                .findFirst().orElseThrow().getId();
        reactSkillId = skills.stream()
                .filter(s -> s.getName().equalsIgnoreCase("React"))
                .findFirst().orElseThrow().getId();
    }

    @Test
    void developerCrudSearchAndConflictLifecycle() throws Exception {
        String createPayload = """
                {
                  "name": "Test Dev One",
                  "email": "testdev1@example.com",
                  "phoneNumber": "+919111111111",
                  "bio": "Java backend developer",
                  "githubUrl": "https://github.com/testdev1",
                  "linkedInUrl": "https://linkedin.com/in/testdev1",
                  "yearsOfExperience": 3.5,
                  "skillIds": [%d, %d]
                }
                """.formatted(javaSkillId, springSkillId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Test Dev One"))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist())
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andReturn();

        JsonNode createdNode = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long devId = createdNode.get("id").asLong();

        // Duplicate email conflict
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isConflict());

        // Get by ID and List
        mockMvc.perform(get("/api/v1/developers/{id}", devId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("testdev1@example.com"));

        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) devId)));

        // Unknown ID -> 404
        mockMvc.perform(get("/api/v1/developers/{id}", 999999L))
                .andExpect(status().isNotFound());

        // PUT full update (omits linkedInUrl -> resets to null)
        String putPayload = """
                {
                  "name": "Test Dev One Updated",
                  "email": "testdev1@example.com",
                  "phoneNumber": "+919111111111",
                  "bio": "Senior Java developer",
                  "githubUrl": "https://github.com/testdev1-updated",
                  "yearsOfExperience": 4.0,
                  "skillIds": [%d]
                }
                """.formatted(javaSkillId);

        mockMvc.perform(put("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Dev One Updated"))
                .andExpect(jsonPath("$.linkedinUrl").value(nullValue()))
                .andExpect(jsonPath("$.skills", contains("Java")));

        // PATCH partial update (explicit null & omitted fields remain unchanged)
        String patchPayload = """
                {
                  "bio": "Principal Java developer",
                  "githubUrl": null
                }
                """;

        mockMvc.perform(patch("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Principal Java developer"))
                .andExpect(jsonPath("$.name").value("Test Dev One Updated"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/testdev1-updated"))
                .andExpect(jsonPath("$.skills", contains("Java")));

        // Skill search (matching & nonmatching)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) devId)));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "nonexistent-skill"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void projectCrudSearchAndDeveloperRelationshipLifecycle() throws Exception {
        long ownerId = createDeveloper("Owner Dev", "ownerdev@example.com", "+919222222221", List.of(javaSkillId));
        long memberId = createDeveloper("Member Dev", "memberdev@example.com", "+919222222222", List.of(reactSkillId));

        String createProjectPayload = """
                {
                  "projectTitle": "Test Project Alpha",
                  "description": "Integration test project",
                  "ownerId": %d,
                  "githubUrl": "https://github.com/owner/alpha",
                  "techStackIds": [%d, %d],
                  "members": [
                    {"developerId": %d, "role": "OWNER"},
                    {"developerId": %d, "role": "CONTRIBUTOR"}
                  ]
                }
                """.formatted(ownerId, javaSkillId, reactSkillId, ownerId, memberId);

        MvcResult projectResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectTitle").value("Test Project Alpha"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.techStack", containsInAnyOrder("Java", "React")))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andReturn();

        long projectId = objectMapper.readTree(projectResult.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate project title for same owner -> 409
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isConflict());

        // Projects by developer ID (both owner and contributor member see it once, no duplicates)
        mockMvc.perform(get("/api/v1/projects/developers/{id}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        // Unknown developer ID -> 404
        mockMvc.perform(get("/api/v1/projects/developers/{id}", 999999L))
                .andExpect(status().isNotFound());

        // Skill search (matching & nonmatching)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "react"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) projectId)));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "nonexistent-tech"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // PUT full replacement
        String putProjectPayload = """
                {
                  "projectTitle": "Test Project Alpha v2",
                  "description": "Replaced description",
                  "ownerId": %d,
                  "techStackIds": [%d],
                  "members": [
                    {"developerId": %d, "role": "ADMIN"}
                  ]
                }
                """.formatted(ownerId, javaSkillId, memberId);

        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putProjectPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("Test Project Alpha v2"))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.techStack", contains("Java")))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].role").value("ADMIN"));

        // PATCH partial update (omitted & explicit null stay unchanged)
        String patchProjectPayload = """
                {
                  "description": "Patched project description",
                  "projectTitle": null
                }
                """;

        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchProjectPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Patched project description"))
                .andExpect(jsonPath("$.projectTitle").value("Test Project Alpha v2"))
                .andExpect(jsonPath("$.techStack", contains("Java")))
                .andExpect(jsonPath("$.members", hasSize(1)));
    }

    private long createDeveloper(String name, String email, String phone, List<Long> skillIds) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Developer bio",
                  "yearsOfExperience": 3.0,
                  "skillIds": %s
                }
                """.formatted(name, email, phone, objectMapper.writeValueAsString(skillIds));

        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
