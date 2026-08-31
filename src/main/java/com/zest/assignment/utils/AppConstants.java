package com.zest.assignment.utils;

public class AppConstants {
    public static final String SUPER_ADMIN = "super_admin";
    public static final String CUSTOMER_ADMIN = "customer_admin";
    public static final String OBSERVER = "observer";
    public static final String USER = "user";

    // Security Annotation Constants
    public static final String HAS_ANY_ADMIN_ROLE = "hasRole('SUPER_ADMIN') or hasRole('CUSTOMER_ADMIN')";

    // Standard HTTP response messages
    public static final String ACCESS_DENIED = "Access Denied - You don't have permission to access this resource";
    public static final String UNAUTHORIZED = "Unauthorized - Please log in to access this resource";
}
