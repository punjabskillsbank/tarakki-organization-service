package com.tarakki.organization.controller;

import com.tarakki.organization.dto.OrganizationDTO;
import com.tarakki.organization.dto.UserOrganizationDTO;
import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.organization.exceptionhandling.OwnerIdNotFoundException;
import com.tarakki.organization.service.AdminOrganizationService;
import com.tarakki.organization.service.OrganizationService;
import com.tarakki.organization.test_utils.factory.OrganizationTestDataFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(OrganizationController.class)
public class OrganizationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrganizationService organizationService;

    @MockitoBean
    private AdminOrganizationService adminOrganizationService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private OrganizationDTO input;
    private OrganizationDTO output;
    private Long orgId;
    private UUID ownerId;

    @BeforeEach
    void setUp() {
        orgId = OrganizationTestDataFactory.createOrganizationId();
        ownerId = UUID.randomUUID();
        input = OrganizationTestDataFactory.createOrganizationDTO(orgId, ownerId);
        output = OrganizationTestDataFactory.createOrganizationDTO(orgId, ownerId);
    }

    @Test
    void shouldCreateOrganization() throws Exception {

        when(organizationService.createOrganization(any()))
                .thenReturn(output);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orgId").value(output.getOrgId()))
                .andExpect(jsonPath("$.orgName").value(output.getOrgName()))
                .andExpect(jsonPath("$.orgDesc").value(output.getOrgDesc()))
                .andExpect(jsonPath("$.orgAddress").value(output.getOrgAddress()))
                .andExpect(jsonPath("$.orgCity").value(output.getOrgCity()))
                .andExpect(jsonPath("$.orgState").value(output.getOrgState()))
                .andExpect(jsonPath("$.orgPostalCode").value(output.getOrgPostalCode()))
                .andExpect(jsonPath("$.orgCountry").value(output.getOrgCountry()));

    }

    @Test
    void shouldReturnNotFoundWhenOwnerIdIsNotFound() throws Exception {
        when(organizationService.createOrganization(any()))
                .thenThrow(new OwnerIdNotFoundException(input.getOwnerId()));

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isNotFound())
                .andExpect(MockMvcResultMatchers.content().string(
                        "owner not found at given ownerId: " + input.getOwnerId()));
    }

    @Test
    void shouldReturnBadRequestWhenOrganizationNameIsMissing()
            throws Exception {

        input.setOrgName(null);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.orgName")
                        .value("Organization name must not be empty"));
    }

    @Test
    void shouldReturnBadRequestWhenOwnerIdIsMissing() throws Exception {

        input.setOwnerId(null);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenOrganizationDescIsMissing() throws Exception {

        input.setOrgDesc(null);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenOrganizationAddressIsMissing() throws Exception {

        input.setOrgAddress(null);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenOrganizationCityIsMissing() throws Exception {

        input.setOrgCity(null);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenOrganizationStateIsMissing() throws Exception {

        input.setOrgState(null);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenOrgPostalCodeIsMissing() throws Exception {

        input.setOrgPostalCode(null);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenOrgCountryIsMissing() throws Exception {

        input.setOrgCountry(null);

        mockMvc.perform(post("/api/organizations").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnOrganizationById() throws Exception {
        when(organizationService.getOrganizationById(orgId, ownerId)).thenReturn(output);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/organizations/{organizationId}", orgId)
                        .param("memberId", ownerId.toString())
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orgId").value(output.getOrgId()))
                .andExpect(jsonPath("$.orgName").value(output.getOrgName()));
    }

    @Test
    void shouldReturnNotFoundWhenOrganizationIsNotFound() throws Exception {
        when(organizationService.getOrganizationById(orgId, ownerId))
                .thenThrow(new com.tarakki.organization.exceptionhandling.OrganizationNotFoundException(orgId));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/{organizationId}", orgId)
                        .param("memberId", ownerId.toString())
                        .with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(MockMvcResultMatchers.content().string("Organization with ID " + orgId + " not found"));
    }

    @Test
    void shouldReturnNotFoundWhenMemberIsNotInOrganization() throws Exception {
        when(organizationService.getOrganizationById(orgId, ownerId))
                .thenThrow(new com.tarakki.organization.exceptionhandling.MemberNotInOrganizationException(ownerId, orgId));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/{organizationId}", orgId)
                        .param("memberId", ownerId.toString())
                        .with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(MockMvcResultMatchers.content().string("Member " + ownerId + " does not belong to organization " + orgId));
    }

    @Test
    void shouldUpdateOrganization() throws Exception {
        when(organizationService.updateOrganization(eq(orgId), any())).thenReturn(output);

        mockMvc.perform(patch("/api/organizations/{organizationId}", orgId).with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orgId").value(output.getOrgId()))
                .andExpect(jsonPath("$.orgName").value(output.getOrgName()))
                .andExpect(jsonPath("$.orgCity").value(output.getOrgCity()));
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingOrganizationThatDoesNotExist() throws Exception {
        when(organizationService.updateOrganization(eq(orgId), any()))
                .thenThrow(new com.tarakki.organization.exceptionhandling.OrganizationNotFoundException(orgId));

        mockMvc.perform(patch("/api/organizations/{organizationId}", orgId).with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isNotFound())
                .andExpect(MockMvcResultMatchers.content().string("Organization with ID " + orgId + " not found"));
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingWithInvalidPostalCode() throws Exception {
        input.setOrgPostalCode("abc");

        mockMvc.perform(patch("/api/organizations/{organizationId}", orgId).with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.orgPostalCode").value("Please enter a valid postal code"));
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingWithCityExceedingColumnLength() throws Exception {
        input.setOrgCity("a".repeat(101));

        mockMvc.perform(patch("/api/organizations/{organizationId}", orgId).with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.orgCity").value("City must not exceed 100 characters"));
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingWithEmptyRequestBody() throws Exception {
        mockMvc.perform(patch("/api/organizations/{organizationId}", orgId).with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.orgName").value("Organization name must not be empty"));
    }

    @Test
    void shouldReturnTrueWhenMemberExistsInOrganization() throws Exception {
        when(organizationService.existsMemberInOrganization(orgId, ownerId)).thenReturn(true);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/{organizationId}/members/{memberId}/exists", orgId, ownerId)
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(MockMvcResultMatchers.content().string("true"));
    }

    @Test
    void shouldReturnFalseWhenMemberDoesNotExistInOrganization() throws Exception {
        when(organizationService.existsMemberInOrganization(orgId, ownerId)).thenReturn(false);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/{organizationId}/members/{memberId}/exists", orgId, ownerId)
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(MockMvcResultMatchers.content().string("false"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldReturnMyOrganizationsForAuthenticatedMember() throws Exception {
        UserOrganizationDTO membership = UserOrganizationDTO.builder()
                .orgId(orgId)
                .orgName(output.getOrgName())
                .orgMemberId(101L)
                .orgMemberRole(OrgMemberRole.ORG_OWNER)
                .memberAccountStatus(MemberAccountStatus.ACCEPTED)
                .build();

        when(organizationService.getMyOrganizations(ownerId)).thenReturn(List.of(membership));
        setAuthenticatedMember(ownerId);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/organizations/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orgId").value(orgId))
                .andExpect(jsonPath("$[0].orgName").value(output.getOrgName()))
                .andExpect(jsonPath("$[0].orgMemberId").value(101L))
                .andExpect(jsonPath("$[0].orgMemberRole").value("ORG_OWNER"))
                .andExpect(jsonPath("$[0].memberAccountStatus").value("ACCEPTED"));
    }

    @Test
    void shouldReturnEmptyListWhenMemberHasNoOrganizations() throws Exception {
        when(organizationService.getMyOrganizations(ownerId)).thenReturn(List.of());
        setAuthenticatedMember(ownerId);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/organizations/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    private void setAuthenticatedMember(UUID memberId) {
        Jwt token = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject(memberId.toString())
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(token, List.of(), memberId.toString()));
    }
}
