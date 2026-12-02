package com.tarakki.organization.enums;

/**
 * Seeded organization and organization-member permissions from the permissions table.
 */
public enum OrgPermission {
    CAN_CREATE_ORGANIZATION,
    CAN_READ_ORGANIZATION,
    CAN_UPDATE_ORGANIZATION,
    CAN_DELETE_ORGANIZATION,
    CAN_LIST_ORGANIZATION_MEMBER,
    CAN_READ_ORGANIZATION_MEMBER,
    CAN_INVITE_ORGANIZATION_MEMBER,
    CAN_UPDATE_ORGANIZATION_MEMBER,
    CAN_REMOVE_ORGANIZATION_MEMBER,
    CAN_ASSIGN_ORGANIZATION_ROLE,
    CAN_OVERVIEW_ORGANIZATION_ADMIN;

    public static final class Names {
        public static final String CAN_CREATE_ORGANIZATION = "CAN_CREATE_ORGANIZATION";
        public static final String CAN_READ_ORGANIZATION = "CAN_READ_ORGANIZATION";
        public static final String CAN_UPDATE_ORGANIZATION = "CAN_UPDATE_ORGANIZATION";
        public static final String CAN_DELETE_ORGANIZATION = "CAN_DELETE_ORGANIZATION";
        public static final String CAN_LIST_ORGANIZATION_MEMBER = "CAN_LIST_ORGANIZATION_MEMBER";
        public static final String CAN_READ_ORGANIZATION_MEMBER = "CAN_READ_ORGANIZATION_MEMBER";
        public static final String CAN_INVITE_ORGANIZATION_MEMBER = "CAN_INVITE_ORGANIZATION_MEMBER";
        public static final String CAN_UPDATE_ORGANIZATION_MEMBER = "CAN_UPDATE_ORGANIZATION_MEMBER";
        public static final String CAN_REMOVE_ORGANIZATION_MEMBER = "CAN_REMOVE_ORGANIZATION_MEMBER";
        public static final String CAN_ASSIGN_ORGANIZATION_ROLE = "CAN_ASSIGN_ORGANIZATION_ROLE";
        public static final String CAN_OVERVIEW_ORGANIZATION_ADMIN = "CAN_OVERVIEW_ORGANIZATION_ADMIN";

        private Names() {
        }
    }
}
