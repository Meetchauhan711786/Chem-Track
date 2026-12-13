package com.rpindustries.chemtrack;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChemTrackSecurityAndWorkflowTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private JsonNode signupPlainUser(String suffix) throws Exception {
        String username = "usr_" + suffix;

        String body = """
                {
                  "username": "%s",
                  "fullName": "Test User %s",
                  "email": "%s@rpindustries.com",
                  "password": "StrongPass#2026",
                  "role": "ADMIN"
                }
                """.formatted(username, suffix, username);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.department").value("UNASSIGNED"))
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void adminAssignRole(String adminToken, long userId, String role, String shiftName, Long supervisorId) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("role", role);
        body.put("department", "PRODUCTION");
        body.put("jobTitle", "CHEMICAL_ENGINEER");
        body.put("assignedShiftName", shiftName == null ? "" : shiftName);
        body.put("baseSalaryInr", 30000);
        if (supervisorId != null) {
            body.put("reportingToUserId", supervisorId);
        }
        mockMvc.perform(patch("/api/v1/admin/users/" + userId + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(role));
    }

    @Test
    void signupAlwaysAssignsUser_andOnlySingleAdminCanPromoteRolesWithAudit() throws Exception {
        String adminToken = loginAndGetToken("sysadmin", "TestAdmin#9876");
        JsonNode signedUp = signupPlainUser(UUID.randomUUID().toString().substring(0, 6));

        long userId = signedUp.get("userId").asLong();
        String userToken = signedUp.get("token").asText();

        mockMvc.perform(patch("/api/v1/admin/users/" + userId + "/role")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"MANAGER\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/admin/users/" + userId + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest());

        adminAssignRole(adminToken, userId, "EMPLOYEE", "NIGHT SHIFT", null);

        mockMvc.perform(get("/api/v1/audit")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].action", hasItem("UPDATE_USER_ROLE")));
    }

    @Test
    void accountLockoutAfter5FailedAttempts_andFailedLoginAudit() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        JsonNode user = signupPlainUser("lock_" + suffix);
        String username = user.get("username").asText();

        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + username + "\",\"password\":\"WrongPass\"}"))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"WrongPass\"}"))
                .andExpect(status().isLocked());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StrongPass#2026\"}"))
                .andExpect(status().isLocked());
    }

    @Test
    void mustChangePassword_andRefreshCookieRotation_andLogoutRevocation() throws Exception {
        String adminToken = loginAndGetToken("sysadmin", "TestAdmin#9876");
        String code = "EMP-" + UUID.randomUUID().toString().substring(0, 5);
        String uname = "prov_" + UUID.randomUUID().toString().substring(0, 5);

        String createBody = objectMapper.writeValueAsString(Map.of(
                "employeeCode", code,
                "username", uname,
                "fullName", "Provisioned Chemist",
                "email", uname + "@rpindustries.com",
                "password", "TempPass#123",
                "role", "EMPLOYEE",
                "department", "QUALITY_CONTROL",
                "jobTitle", "QC_CHEMIST"
        ));

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated());

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + uname + "\",\"password\":\"TempPass#123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(true))
                .andReturn();

        Cookie refreshCookie = loginRes.getResponse().getCookie("chemtrack_refresh");
        assertNotNull(refreshCookie);
        assertTrue(refreshCookie.isHttpOnly());

        String accessToken = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"TempPass#123\",\"newPassword\":\"UpdatedPass#999\"}"))
                .andExpect(status().isOk());

        MvcResult reloginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + uname + "\",\"password\":\"UpdatedPass#999\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false))
                .andReturn();

        Cookie freshCookie = reloginRes.getResponse().getCookie("chemtrack_refresh");
        assertNotNull(freshCookie);

        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh").cookie(freshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        Cookie rotatedCookie = refreshRes.getResponse().getCookie("chemtrack_refresh");
        assertNotNull(rotatedCookie);

        mockMvc.perform(post("/api/v1/auth/logout").cookie(rotatedCookie))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(rotatedCookie))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void chemicalDtoMassAssignmentReturns400_andRoleChecksReturn403() throws Exception {
        String adminToken = loginAndGetToken("sysadmin", "TestAdmin#9876");
        JsonNode emp = signupPlainUser("dto_" + UUID.randomUUID().toString().substring(0, 5));
        adminAssignRole(adminToken, emp.get("userId").asLong(), "EMPLOYEE", "MORNING SHIFT", null);
        String empToken = loginAndGetToken(emp.get("username").asText(), "StrongPass#2026");

        mockMvc.perform(post("/api/v1/chemicals")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chemicalId\":\"CHM-888\",\"name\":\"Xylene\",\"casNumber\":\"1330-20-7\",\"hazardClass\":\"FLAMMABLE\",\"price\":55.00,\"unit\":\"L\",\"lowStockThreshold\":100.0}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/chemicals")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chemicalId\":\"CHM-888\",\"name\":\"Xylene\",\"casNumber\":\"1330-20-7\",\"hazardClass\":\"FLAMMABLE\",\"price\":55.00,\"unit\":\"L\",\"lowStockThreshold\":100.0,\"stock\":99999,\"status\":\"APPROVED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void employeeCannotBuyDirectly_butCanRequestAndManagerApproves() throws Exception {
        String adminToken = loginAndGetToken("sysadmin", "TestAdmin#9876");

        JsonNode emp = signupPlainUser("emp_" + UUID.randomUUID().toString().substring(0, 5));
        adminAssignRole(adminToken, emp.get("userId").asLong(), "EMPLOYEE", "MORNING SHIFT", null);
        String empToken = loginAndGetToken(emp.get("username").asText(), "StrongPass#2026");

        JsonNode mgr = signupPlainUser("mgr_" + UUID.randomUUID().toString().substring(0, 5));
        adminAssignRole(adminToken, mgr.get("userId").asLong(), "MANAGER", "MORNING SHIFT", null);
        String mgrToken = loginAndGetToken(mgr.get("username").asText(), "StrongPass#2026");

        mockMvc.perform(post("/api/v1/procurement/buy")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chemicalId\":\"CHM-001\",\"requestedVolume\":50}"))
                .andExpect(status().isForbidden());

        MvcResult reqRes = mockMvc.perform(post("/api/v1/procurement/requests")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chemicalId\":\"CHM-001\",\"requestedVolume\":50,\"reason\":\"Need Acetone\",\"urgency\":\"HIGH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        long reqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/procurement/requests/" + reqId + "/approve")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Approved for campaign\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/procurement/requests/" + reqId + "/approve")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Double approval\"}"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void overWithdrawalRollsBackWith400_andFinalizedBatchBlocksUsage() throws Exception {
        String adminToken = loginAndGetToken("sysadmin", "TestAdmin#9876");

        mockMvc.perform(post("/api/v1/distribution/sell")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chemicalId\":\"CHM-001\",\"requestedVolume\":999999.0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Transaction Rollback"))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/batches/OMP-2026-01/usages")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chemicalId\":\"CHM-001\",\"quantityUsed\":5.0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void qcEsignatureVerification_andAuditChainVerification() throws Exception {
        String adminToken = loginAndGetToken("sysadmin", "TestAdmin#9876");

        JsonNode emp = signupPlainUser("qc_" + UUID.randomUUID().toString().substring(0, 5));
        adminAssignRole(adminToken, emp.get("userId").asLong(), "EMPLOYEE", "EVENING SHIFT", null);
        String empToken = loginAndGetToken(emp.get("username").asText(), "StrongPass#2026");

        JsonNode mgr = signupPlainUser("qcm_" + UUID.randomUUID().toString().substring(0, 5));
        adminAssignRole(adminToken, mgr.get("userId").asLong(), "MANAGER", "EVENING SHIFT", null);
        String mgrToken = loginAndGetToken(mgr.get("username").asText(), "StrongPass#2026");

        mockMvc.perform(post("/api/v1/qc/2/verify")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"PASSED\",\"signaturePassword\":\"StrongPass#2026\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/qc/2/submit")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purityPercent\":97.5,\"moisturePercent\":1.8,\"phLevel\":9.0,\"appearanceResult\":\"White powder\",\"testRemarks\":\"Moisture check\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED_TO_MANAGER"))
                .andExpect(jsonPath("$.outOfSpec").value(true));

        mockMvc.perform(post("/api/v1/qc/2/verify")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"PASSED\",\"signaturePassword\":\"WrongSigPass\",\"outOfSpecJustification\":\"Deviation accepted\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/qc/2/verify")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"PASSED\",\"signaturePassword\":\"StrongPass#2026\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/qc/2/verify")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"FAILED\",\"signaturePassword\":\"StrongPass#2026\",\"signatureMeaning\":\"QC Rejection Sign-off\",\"failureReason\":\"Moisture 1.8% exceeded max 1.0% threshold\",\"managerRemarks\":\"Re-dry batch\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.signedByFullName").isNotEmpty());

        mockMvc.perform(get("/api/v1/audit/verify")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    void paidLeave_workerToEmployeeRouting_andConfidentialAbsenceCoverage() throws Exception {
        String adminToken = loginAndGetToken("sysadmin", "TestAdmin#9876");

        JsonNode emp = signupPlainUser("sup_" + UUID.randomUUID().toString().substring(0, 5));
        long empId = emp.get("userId").asLong();
        adminAssignRole(adminToken, empId, "EMPLOYEE", "NIGHT SHIFT", null);
        String empToken = loginAndGetToken(emp.get("username").asText(), "StrongPass#2026");

        JsonNode worker = signupPlainUser("wrk_" + UUID.randomUUID().toString().substring(0, 5));
        long workerId = worker.get("userId").asLong();
        adminAssignRole(adminToken, workerId, "WORKER", "NIGHT SHIFT", empId);
        String workerToken = loginAndGetToken(worker.get("username").asText(), "StrongPass#2026");

        JsonNode peer = signupPlainUser("peer_" + UUID.randomUUID().toString().substring(0, 5));
        adminAssignRole(adminToken, peer.get("userId").asLong(), "WORKER", "NIGHT SHIFT", null);
        String peerToken = loginAndGetToken(peer.get("username").asText(), "StrongPass#2026");

        mockMvc.perform(get("/api/v1/shifts/roster")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].shiftType", hasItems("MORNING", "EVENING", "NIGHT")));

        mockMvc.perform(get("/api/v1/leaves/balance")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAllocated").value(30))
                .andExpect(jsonPath("$.paidAllocated").value(10))
                .andExpect(jsonPath("$.monthlyExtraAllocated").value(2));

        LocalDate start = LocalDate.now().plusDays(2);
        LocalDate end = start.plusDays(1);
        String leaveBody = objectMapper.writeValueAsString(Map.of(
                "leaveType", "PAID",
                "startDate", start.toString(),
                "endDate", end.toString(),
                "reason", "Family medical emergency"
        ));

        MvcResult leaveRes = mockMvc.perform(post("/api/v1/leaves/requests")
                        .header("Authorization", "Bearer " + workerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(leaveBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.daysCount").value(2))
                .andExpect(jsonPath("$.approverUserId").value(empId))
                .andReturn();

        long leaveId = objectMapper.readTree(leaveRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/leaves/requests/" + leaveId + "/approve")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/leaves/requests/" + leaveId + "/approve")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Covered by team\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/leaves/balance")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paidUsed").value(2))
                .andExpect(jsonPath("$.totalRemaining").value(28));

        MvcResult covListRes = mockMvc.perform(get("/api/v1/shifts/coverage")
                        .header("Authorization", "Bearer " + peerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reasonVisible").value(false))
                .andExpect(jsonPath("$[0].reason").value(containsString("Confidential")))
                .andReturn();

        long covId = objectMapper.readTree(covListRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/shifts/coverage/" + covId + "/cover")
                        .header("Authorization", "Bearer " + peerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COVERED"));
    }
}
