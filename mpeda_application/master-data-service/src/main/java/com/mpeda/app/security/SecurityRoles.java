package com.mpeda.app.security;

/**
 * Role constants, Spring Security SpEL expressions, and OpenAPI role descriptions
 * aligned with {@link com.mpeda.app.enums.MobileRole}, {@link com.mpeda.app.enums.WebRole},
 * and {@link com.mpeda.app.enums.StakeholderType}.
 */
public final class SecurityRoles {

    private SecurityRoles() {
        // Utility class
    }

    // Role names without ROLE_ prefix (used with hasRole() / hasAnyRole())
    public static final String SUPER_ADMIN = "SUPER_ADMIN";
    public static final String ADMIN = "ADMIN";
    public static final String VESSEL_OPERATOR = "VESSEL_OPERATOR";
    public static final String CAPTAIN = "CAPTAIN";
    public static final String AGENT = "AGENT";
    public static final String EXPORTER = "EXPORTER";
    public static final String PROCESSING_UNIT = "PROCESSING_UNIT";
    public static final String MPEDA_OFFICER = "MPEDA_OFFICER";
    public static final String OPERATOR = "OPERATOR";

    // Authority names with ROLE_ prefix (used with hasAuthority())
    public static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";
    public static final String ROLE_VESSEL_OPERATOR = "ROLE_VESSEL_OPERATOR";
    public static final String ROLE_CAPTAIN = "ROLE_CAPTAIN";
    public static final String ROLE_AGENT = "ROLE_AGENT";
    public static final String ROLE_EXPORTER = "ROLE_EXPORTER";
    public static final String ROLE_PROCESSING_UNIT = "ROLE_PROCESSING_UNIT";
    public static final String ROLE_MPEDA_OFFICER = "ROLE_MPEDA_OFFICER";
    public static final String ROLE_OPERATOR = "ROLE_OPERATOR";

    // SpEL permission expressions
    public static final String HAS_SUPER_ADMIN = "hasRole('SUPER_ADMIN')";
    public static final String HAS_MPEDA_OFFICER = "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MPEDA_OFFICER')";
    public static final String HAS_VESSEL_WRITE = "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MPEDA_OFFICER', 'OPERATOR', 'VESSEL_OPERATOR')";
    public static final String HAS_VEHICLE_WRITE = "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MPEDA_OFFICER', 'OPERATOR', 'AGENT', 'PROCESSING_UNIT', 'EXPORTER', 'VESSEL_OPERATOR')";
    public static final String HAS_PLANT_WRITE = "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MPEDA_OFFICER', 'OPERATOR', 'PROCESSING_UNIT')";
    public static final String HAS_EXPORTER_WRITE = "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MPEDA_OFFICER', 'OPERATOR', 'EXPORTER')";
    public static final String HAS_CAPTAIN = "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'CAPTAIN')";
    public static final String HAS_ANY_MOBILE_ROLE = "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'VESSEL_OPERATOR', 'CAPTAIN', 'AGENT', 'EXPORTER', 'PROCESSING_UNIT')";
    public static final String HAS_ANY_WEB_ROLE = "hasAnyRole('SUPER_ADMIN', 'MPEDA_OFFICER', 'OPERATOR')";
    public static final String HAS_ANY_STAKEHOLDER = "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MPEDA_OFFICER', 'OPERATOR', 'VESSEL_OPERATOR', 'AGENT', 'EXPORTER', 'PROCESSING_UNIT', 'CAPTAIN')";

    // Swagger / OpenAPI role description snippets (keep @Operation docs aligned with @PreAuthorize)
    public static final String SWAGGER_ANY_STAKEHOLDER =
            "**Required Roles:** Any authenticated Mobile role (SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT) " +
            "or Web role (SUPER_ADMIN, MPEDA_OFFICER, OPERATOR)\n\n";
    public static final String SWAGGER_MPEDA_OFFICER =
            "**Required Roles:** SUPER_ADMIN, ADMIN, or MPEDA_OFFICER\n\n";
    public static final String SWAGGER_VESSEL_WRITE =
            "**Required Roles:** SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or VESSEL_OPERATOR\n\n";
    public static final String SWAGGER_VEHICLE_WRITE =
            "**Required Roles:** SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, AGENT, PROCESSING_UNIT, EXPORTER, or VESSEL_OPERATOR\n\n";
    public static final String SWAGGER_PLANT_WRITE =
            "**Required Roles:** SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or PROCESSING_UNIT\n\n";
    public static final String SWAGGER_EXPORTER_WRITE =
            "**Required Roles:** SUPER_ADMIN, ADMIN, MPEDA_OFFICER, OPERATOR, or EXPORTER\n\n";
    public static final String SWAGGER_CAPTAIN =
            "**Required Roles:** SUPER_ADMIN, ADMIN, or CAPTAIN\n\n";
}
