package com.mpeda.app.security;

public final class SecurityRoles {

    private SecurityRoles() {
        // Utility class
    }

    // Role names without ROLE_ prefix (used with hasRole())
    public static final String VESSEL_OPERATOR = "VESSEL_OPERATOR";
    public static final String AGENT = "AGENT";
    public static final String EXPORTER = "EXPORTER";
    public static final String PROCESSING_UNIT = "PROCESSING_UNIT";
    public static final String MPEDA_OFFICER = "MPEDA_OFFICER";

    // Authority names with ROLE_ prefix (used with hasAuthority())
    public static final String ROLE_VESSEL_OPERATOR = "ROLE_VESSEL_OPERATOR";
    public static final String ROLE_AGENT = "ROLE_AGENT";
    public static final String ROLE_EXPORTER = "ROLE_EXPORTER";
    public static final String ROLE_PROCESSING_UNIT = "ROLE_PROCESSING_UNIT";
    public static final String ROLE_MPEDA_OFFICER = "ROLE_MPEDA_OFFICER";

    // SpEL permission expressions
    public static final String HAS_MPEDA_OFFICER = "hasRole('MPEDA_OFFICER')";
    public static final String HAS_VESSEL_WRITE = "hasAnyRole('MPEDA_OFFICER', 'VESSEL_OPERATOR')";
    public static final String HAS_VEHICLE_WRITE = "hasAnyRole('MPEDA_OFFICER', 'AGENT', 'PROCESSING_UNIT', 'EXPORTER', 'VESSEL_OPERATOR')";
    public static final String HAS_PLANT_WRITE = "hasAnyRole('MPEDA_OFFICER', 'PROCESSING_UNIT')";
    public static final String HAS_EXPORTER_WRITE = "hasAnyRole('MPEDA_OFFICER', 'EXPORTER')";
    public static final String HAS_ANY_STAKEHOLDER = "hasAnyRole('MPEDA_OFFICER', 'VESSEL_OPERATOR', 'AGENT', 'EXPORTER', 'PROCESSING_UNIT')";

    // Swagger / OpenAPI role description snippet (aligned with SecurityConfig /api/** authenticated)
    public static final String SWAGGER_ANY_STAKEHOLDER =
            "**Required Roles:** Any authenticated Mobile role (SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT) " +
            "or Web role (SUPER_ADMIN, MPEDA_OFFICER, OPERATOR) — requires a valid JWT Bearer token (`/api/**` authenticated; no `@PreAuthorize` restriction enforced).\n\n";
}