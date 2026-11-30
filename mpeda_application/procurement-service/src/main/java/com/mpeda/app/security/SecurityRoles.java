package com.mpeda.app.security;

/**
 * Role constants and common authorization SpEL expressions for Spring Security annotations.
 */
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

    // Procurement service specific SpEL expressions
    public static final String HAS_PROCUREMENT_WRITE = "hasAnyRole('MPEDA_OFFICER', 'EXPORTER', 'PROCESSING_UNIT', 'AGENT')";
    public static final String HAS_ALLOCATION_WRITE = "hasAnyRole('MPEDA_OFFICER', 'EXPORTER', 'PROCESSING_UNIT', 'AGENT')";
    public static final String HAS_BALANCE_WRITE = "hasAnyRole('MPEDA_OFFICER', 'VESSEL_OPERATOR', 'AGENT', 'PROCESSING_UNIT')";
}
