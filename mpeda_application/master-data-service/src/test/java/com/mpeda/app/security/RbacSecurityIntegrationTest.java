//package com.mpeda.app.security;
//
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.http.MediaType;
//import org.springframework.security.test.context.support.WithMockUser;
//import org.springframework.test.web.servlet.MockMvc;
//import org.springframework.test.web.servlet.setup.MockMvcBuilders;
//import org.springframework.web.context.WebApplicationContext;
//
//import static org.junit.jupiter.api.Assertions.assertNotEquals;
//import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
//
//@SpringBootTest
//class RbacSecurityIntegrationTest {
//
//    @Autowired
//    private WebApplicationContext context;
//
//    private MockMvc mockMvc;
//
//    @BeforeEach
//    void setUp() {
//        mockMvc = MockMvcBuilders
//                .webAppContextSetup(context)
//                .apply(springSecurity())
//                .build();
//    }
//
//    @Test
//    void unauthenticatedRequest_ReturnsUnauthorized() throws Exception {
//        mockMvc.perform(get("/api/v1/species"))
//                .andExpect(status().isUnauthorized());
//    }
//
//    @Test
//    @WithMockUser(username = "operator", roles = {"VESSEL_OPERATOR"})
//    void vesselOperator_CanReadSpecies() throws Exception {
//        mockMvc.perform(get("/api/v1/species"))
//                .andExpect(status().isOk());
//    }
//
//    @Test
//    @WithMockUser(username = "operator", roles = {"VESSEL_OPERATOR"})
//    void vesselOperator_CannotCreateSpecies_ReturnsForbidden() throws Exception {
//        mockMvc.perform(post("/api/v1/species")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content("{\"faocode\":\"YFT\",\"commonName\":\"Yellowfin Tuna\",\"scientificName\":\"Thunnus albacares\",\"active\":true}"))
//                .andExpect(status().isForbidden());
//    }
//
//    @Test
//    @WithMockUser(username = "officer", roles = {"MPEDA_OFFICER"})
//    void mpedaOfficer_CanCreateSpecies_NotForbidden() throws Exception {
//        mockMvc.perform(post("/api/v1/species")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content("{\"faocode\":\"RBAC_TEST_1\",\"commonName\":\"Test Fish\",\"scientificName\":\"Test fish species\"}"))
//                .andExpect(result -> {
//                    int status = result.getResponse().getStatus();
//                    assertNotEquals(403, status, "MPEDA_OFFICER must not be forbidden");
//                    assertNotEquals(401, status, "MPEDA_OFFICER must not be unauthorized");
//                });
//    }
//
//    @Test
//    @WithMockUser(username = "operator", roles = {"VESSEL_OPERATOR"})
//    void vesselOperator_CanCreateVessel_NotForbidden() throws Exception {
//        mockMvc.perform(post("/api/v1/vessels")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content("{\"registrationNo\":\"IND-KL-07-RBAC-01\",\"name\":\"Boat 1\"}"))
//                .andExpect(result -> {
//                    int status = result.getResponse().getStatus();
//                    assertNotEquals(403, status, "VESSEL_OPERATOR must not be forbidden on vessels endpoint");
//                    assertNotEquals(401, status, "VESSEL_OPERATOR must not be unauthorized");
//                });
//    }
//}
package com.mpeda.app.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
// Needs a reachable PostgreSQL: runs only when SPRING_DATASOURCE_URL is set
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL", matches = ".+")
class RbacSecurityIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void unauthenticatedRequest_ReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/species"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "operator", roles = {"VESSEL_OPERATOR"})
    void vesselOperator_CanReadSpecies() throws Exception {
        mockMvc.perform(get("/api/v1/species"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "operator", roles = {"VESSEL_OPERATOR"})
    void vesselOperator_CannotCreateSpecies_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/v1/species")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"faocode\":\"YFT\",\"commonName\":\"Yellowfin Tuna\",\"scientificName\":\"Thunnus albacares\",\"active\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "officer", roles = {"MPEDA_OFFICER"})
    void mpedaOfficer_CanCreateSpecies_NotForbidden() throws Exception {
        mockMvc.perform(post("/api/v1/species")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"faocode\":\"RBAC_TEST_1\",\"commonName\":\"Test Fish\",\"scientificName\":\"Test fish species\"}"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertNotEquals(403, status, "MPEDA_OFFICER must not be forbidden");
                    assertNotEquals(401, status, "MPEDA_OFFICER must not be unauthorized");
                });
    }

    @Test
    @WithMockUser(username = "operator", roles = {"VESSEL_OPERATOR"})
    void vesselOperator_CanCreateVessel_NotForbidden() throws Exception {
        mockMvc.perform(post("/api/v1/vessels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"registrationNo\":\"IND-KL-07-RBAC-01\",\"name\":\"Boat 1\"}"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertNotEquals(403, status, "VESSEL_OPERATOR must not be forbidden on vessels endpoint");
                    assertNotEquals(401, status, "VESSEL_OPERATOR must not be unauthorized");
                });
    }

    @Test
    @WithMockUser(username = "superadmin", roles = {"SUPER_ADMIN"})
    void superAdmin_CanCreateSpecies_NotForbidden() throws Exception {
        mockMvc.perform(post("/api/v1/species")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"faocode\":\"RBAC_TEST_2\",\"commonName\":\"Super Admin Fish\",\"scientificName\":\"Test fish species\"}"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertNotEquals(403, status, "SUPER_ADMIN must not be forbidden");
                    assertNotEquals(401, status, "SUPER_ADMIN must not be unauthorized");
                });
    }

    @Test
    @WithMockUser(username = "web_operator", roles = {"OPERATOR"})
    void webOperator_CanReadSpeciesAndCreateVessel_NotForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/species"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/vessels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"registrationNo\":\"IND-KL-07-RBAC-02\",\"name\":\"Boat 2\"}"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertNotEquals(403, status, "OPERATOR must not be forbidden on vessels endpoint");
                    assertNotEquals(401, status, "OPERATOR must not be unauthorized");
                });
    }
}