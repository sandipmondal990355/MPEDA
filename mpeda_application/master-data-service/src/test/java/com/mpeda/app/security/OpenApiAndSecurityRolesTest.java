package com.mpeda.app.security;

import com.mpeda.app.config.OpenApiConfig;
import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.StakeholderType;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.enums.WebRole;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OpenApiAndSecurityRolesTest {

    @Test
    void openApiRegistersMobileWebRoleAndUserStatusSchemas() {
        OpenAPI openAPI = new OpenApiConfig().masterDataOpenAPI();
        assertNotNull(openAPI.getComponents());
        var schemas = openAPI.getComponents().getSchemas();
        assertNotNull(schemas);

        assertEquals(
                Arrays.stream(MobileRole.values()).map(Enum::name).toList(),
                schemas.get("MobileRole").getEnum()
        );
        assertEquals(
                Arrays.stream(WebRole.values()).map(Enum::name).toList(),
                schemas.get("WebRole").getEnum()
        );
        assertEquals(
                Arrays.stream(UserStatus.values()).map(Enum::name).toList(),
                schemas.get("UserStatus").getEnum()
        );
        assertEquals(
                Arrays.stream(StakeholderType.values()).map(Enum::name).toList(),
                schemas.get("StakeholderType").getEnum()
        );

        String description = openAPI.getInfo().getDescription();
        assertTrue(description.contains("MobileRole"));
        assertTrue(description.contains("WebRole"));
        assertTrue(description.contains("UserStatus"));
    }

    @Test
    void securityRolesCoversAllMobileAndWebRoles() {
        List<String> allRoleNames = Arrays.stream(StakeholderType.values()).map(Enum::name).toList();
        for (MobileRole role : MobileRole.values()) {
            assertTrue(allRoleNames.contains(role.name()), "Missing MobileRole in StakeholderType: " + role);
            assertTrue(SecurityRoles.HAS_ANY_STAKEHOLDER.contains("'" + role.name() + "'"),
                    "HAS_ANY_STAKEHOLDER missing MobileRole: " + role);
            assertTrue(SecurityRoles.HAS_ANY_MOBILE_ROLE.contains("'" + role.name() + "'"),
                    "HAS_ANY_MOBILE_ROLE missing MobileRole: " + role);
        }
        for (WebRole role : WebRole.values()) {
            assertTrue(allRoleNames.contains(role.name()), "Missing WebRole in StakeholderType: " + role);
            assertTrue(SecurityRoles.HAS_ANY_STAKEHOLDER.contains("'" + role.name() + "'"),
                    "HAS_ANY_STAKEHOLDER missing WebRole: " + role);
            assertTrue(SecurityRoles.HAS_ANY_WEB_ROLE.contains("'" + role.name() + "'"),
                    "HAS_ANY_WEB_ROLE missing WebRole: " + role);
        }
    }

    @Test
    void listHarboursOpenApiOperationClearsGlobalSecurity() throws Exception {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.masterDataOpenAPI();
        Operation getHarbours = new Operation().operationId("listHarbours");
        openAPI.setPaths(new Paths().addPathItem("/api/v1/harbours", new PathItem().get(getHarbours)));

        config.publicEndpointsSecurityCustomizer().customise(openAPI);

        assertNotNull(getHarbours.getSecurity());
        assertTrue(getHarbours.getSecurity().isEmpty());

        String serialized = Json.mapper().writeValueAsString(openAPI);
        assertTrue(serialized.contains("\"security\":[]"),
                "Serialized OpenAPI must emit explicit empty security array to override global BearerAuth");
    }

    @Test
    void openApiServersPrioritizeGatewayInDevAndDirectInLocal() {
        OpenApiConfig devConfig = new OpenApiConfig();
        OpenAPI devOpenApi = devConfig.masterDataOpenAPI();
        assertNotNull(devOpenApi.getServers());
        assertEquals("/master-data", devOpenApi.getServers().get(0).getUrl());
        assertEquals("/", devOpenApi.getServers().get(1).getUrl());

        OpenApiConfig localConfig = new OpenApiConfig();
        ReflectionTestUtils.setField(localConfig, "primaryServerUrl", "/");
        OpenAPI localOpenApi = localConfig.masterDataOpenAPI();
        assertNotNull(localOpenApi.getServers());
        assertEquals("/", localOpenApi.getServers().get(0).getUrl());
        assertEquals("/master-data", localOpenApi.getServers().get(1).getUrl());
    }
}
