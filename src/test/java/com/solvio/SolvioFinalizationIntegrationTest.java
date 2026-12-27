package com.solvio;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.solvio.config.JwtService;
import com.solvio.entity.PasswordResetToken;
import com.solvio.entity.User;
import com.solvio.repository.PasswordResetTokenRepository;
import com.solvio.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Transactional
class SolvioFinalizationIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository resetTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private record TestAccount(long userId, String email, String token) {}

    private TestAccount registerAndLogin(String fullName, String email, String role) throws Exception {
        String regPayload = objectMapper.writeValueAsString(Map.of(
                "fullName", fullName,
                "email", email,
                "password", "TestPass123!",
                "role", role,
                "city", "Hyderabad"
        ));

        MvcResult regRes = mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regPayload))
                .andExpect(status().isCreated())
                .andReturn();

        long userId = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("userId").asLong();

        String loginPayload = objectMapper.writeValueAsString(Map.of(
                "email", email,
                "password", "TestPass123!"
        ));

        MvcResult loginRes = mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();
        return new TestAccount(userId, email.toLowerCase(), token);
    }

    private TestAccount createAdmin(String email) {
        User admin = new User();
        admin.setFullName("Test Admin");
        admin.setEmail(email.toLowerCase());
        admin.setPassword(passwordEncoder.encode("AdminPass123!"));
        admin.setRole("ADMIN");
        admin.setIsActive(true);
        admin.setCreatedAt(LocalDateTime.now());
        User saved = userRepository.save(admin);
        return new TestAccount(saved.getUserId(), saved.getEmail(), jwtService.generateToken(saved.getEmail()));
    }

    @Test
    void adminManagementSecurityAndUserDetailsFlow() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        TestAccount customer = registerAndLogin("Customer Audit", "cust.audit." + suffix + "@solvio.local", "CUSTOMER");
        TestAccount provider = registerAndLogin("Provider Audit", "prov.audit." + suffix + "@solvio.local", "SERVICE_PROVIDER");
        TestAccount admin = createAdmin("admin.audit." + suffix + "@solvio.local");

        // Non-admin users MUST get 403 on admin endpoints
        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + customer.token()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users/paged")
                        .header("Authorization", "Bearer " + provider.token()))
                .andExpect(status().isForbidden());

        // Customer creates a request so category in-use check and user detail checks have real data
        String reqBody = objectMapper.writeValueAsString(Map.of(
                "categoryName", "HOME & DOMESTIC",
                "selectedServices", List.of("Maid Services", "House Cleaning"),
                "requestTitle", "Weekly Home Cleaning",
                "description", "Need weekly deep sweeping and dusting for 2BHK.",
                "city", "Hyderabad",
                "preferredDate", LocalDate.now().plusDays(5).toString()
        ));

        MvcResult reqRes = mockMvc.perform(post("/api/service-requests")
                        .header("Authorization", "Bearer " + customer.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isCreated())
                .andReturn();
        long categoryId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("categoryId").asLong();

        // Admin analytics
        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.totalRequests", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.popularCategories", notNullValue()));

        // Paginated & filtered user listing must NEVER expose password
        mockMvc.perform(get("/api/admin/users/paged")
                        .param("role", "CUSTOMER")
                        .param("search", customer.email())
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].email", is(customer.email())))
                .andExpect(content().string(not(containsString("password"))));

        // Individual customer user details
        mockMvc.perform(get("/api/admin/users/" + customer.userId() + "/details")
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is(customer.email())))
                .andExpect(jsonPath("$.requests", hasSize(1)))
                .andExpect(content().string(not(containsString("password"))));

        // Individual provider user details
        mockMvc.perform(get("/api/admin/users/" + provider.userId() + "/details")
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providerProfile.businessName", is("Provider Audit")));

        // Deactivate and reactivate user + verify audit logs
        mockMvc.perform(put("/api/admin/users/" + customer.userId() + "/status")
                        .header("Authorization", "Bearer " + admin.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive", is(false)));

        // Deactivated customer login blocked
        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", customer.email(),
                                "password", "TestPass123!"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/users/" + customer.userId() + "/status")
                        .header("Authorization", "Bearer " + admin.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive", is(true)));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));

        // Deleting a category referenced by requests must return 409 Conflict
        mockMvc.perform(delete("/api/categories/" + categoryId)
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isConflict());
    }

    @Test
    void quotationRejectNotificationsComplaintsAndPaymentReadinessFlow() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        TestAccount customer = registerAndLogin("Cust Flow", "cust.flow." + suffix + "@solvio.local", "CUSTOMER");
        TestAccount provider1 = registerAndLogin("Prov One", "prov1.flow." + suffix + "@solvio.local", "SERVICE_PROVIDER");
        TestAccount provider2 = registerAndLogin("Prov Two", "prov2.flow." + suffix + "@solvio.local", "SERVICE_PROVIDER");
        TestAccount admin = createAdmin("admin.flow." + suffix + "@solvio.local");

        // Customer has welcome notification from registration
        mockMvc.perform(get("/api/notifications/unread/count")
                        .header("Authorization", "Bearer " + customer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", greaterThanOrEqualTo(1)));

        // Customer creates request
        MvcResult reqRes = mockMvc.perform(post("/api/service-requests")
                        .header("Authorization", "Bearer " + customer.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryName", "REPAIRS & MAINTENANCE",
                                "selectedServices", List.of("Electrician"),
                                "requestTitle", "Switchboard Replacement",
                                "description", "Main MCB box sparking and needs replacement.",
                                "city", "Bengaluru"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long requestId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("requestId").asLong();

        // Provider 1 & 2 submit quotations
        MvcResult q1Res = mockMvc.perform(post("/api/quotations")
                        .header("Authorization", "Bearer " + provider1.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "requestId", requestId,
                                "quotedPrice", 2500,
                                "description", "Full MCB replacement with testing",
                                "estimatedDays", 1
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long q1Id = objectMapper.readTree(q1Res.getResponse().getContentAsString()).get("quotationId").asLong();

        MvcResult q2Res = mockMvc.perform(post("/api/quotations")
                        .header("Authorization", "Bearer " + provider2.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "requestId", requestId,
                                "quotedPrice", 1800,
                                "description", "Standard MCB replacement",
                                "estimatedDays", 1
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long q2Id = objectMapper.readTree(q2Res.getResponse().getContentAsString()).get("quotationId").asLong();

        // Customer rejects Provider 1's quotation
        mockMvc.perform(patch("/api/quotations/" + q1Id + "/reject")
                        .header("Authorization", "Bearer " + customer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("DECLINED")));

        // Customer accepts Provider 2's quotation -> Booking created
        MvcResult bkgRes = mockMvc.perform(post("/api/bookings/quotation/" + q2Id)
                        .header("Authorization", "Bearer " + customer.token()))
                .andExpect(status().isCreated())
                .andReturn();
        long bookingId = objectMapper.readTree(bkgRes.getResponse().getContentAsString()).get("bookingId").asLong();

        // Payment readiness check returns NOT_PAID and 503 on initiate when unconfigured
        mockMvc.perform(get("/api/payments/booking/" + bookingId)
                        .header("Authorization", "Bearer " + customer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus", is("NOT_PAID")))
                .andExpect(jsonPath("$.gatewayConfigured", is(false)));

        mockMvc.perform(post("/api/payments/booking/" + bookingId + "/initiate")
                        .header("Authorization", "Bearer " + customer.token()))
                .andExpect(status().isServiceUnavailable());

        // Customer submits a complaint -> Admin resolves it
        MvcResult compRes = mockMvc.perform(post("/api/complaints/booking/" + bookingId)
                        .header("Authorization", "Bearer " + customer.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Provider arrived 3 hours late without notice.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("OPEN")))
                .andReturn();
        long complaintId = objectMapper.readTree(compRes.getResponse().getContentAsString()).get("complaintId").asLong();

        mockMvc.perform(put("/api/complaints/admin/" + complaintId + "/status")
                        .header("Authorization", "Bearer " + admin.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"resolution\":\"Spoke with provider and issued scheduling warning.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("RESOLVED")));

        // Mark all notifications read
        mockMvc.perform(put("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + customer.token()))
                .andExpect(status().isOk());
    }

    @Test
    void forgotPasswordOtpNonEnumerationAttemptLimitResetAndOAuthConfig() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        TestAccount customer = registerAndLogin("OTP User", "otp." + suffix + "@solvio.local", "CUSTOMER");

        // Unknown email must return identical generic 200 message (non-enumeration)
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nonexistent." + suffix + "@solvio.local\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", containsString("If an account exists")));

        // Registered email generates hashed OTP in DB
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", customer.email()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresInMinutes", is(10)));

        // Immediate resend blocked by 60-second cooldown
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", customer.email()))))
                .andExpect(status().isTooManyRequests());

        // Set known OTP hash for deterministic verification of wrong attempt + valid reset + single-use
        PasswordResetToken savedToken = resetTokenRepository.findTopByEmailOrderByCreatedAtDesc(customer.email()).orElseThrow();
        savedToken.setOtpHash(passwordEncoder.encode("654321"));
        resetTokenRepository.save(savedToken);

        // Wrong OTP fails with 400
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", customer.email(),
                                "otp", "111111",
                                "newPassword", "NewPass123!"
                        ))))
                .andExpect(status().isBadRequest());

        // Valid OTP resets password
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", customer.email(),
                                "otp", "654321",
                                "newPassword", "NewPass123!"
                        ))))
                .andExpect(status().isOk());

        // Reusing same OTP fails
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", customer.email(),
                                "otp", "654321",
                                "newPassword", "AnotherPass123!"
                        ))))
                .andExpect(status().isBadRequest());

        // Login with new password succeeds
        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", customer.email(),
                                "password", "NewPass123!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()));

        // Google OAuth without GOOGLE_CLIENT_ID configured returns 503 honestly
        mockMvc.perform(get("/api/auth/oauth-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.googleOAuthConfigured", is(false)));

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"sample-token\"}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void sellerOwnerListingsCrudAndAdminAnalyticsVisibility() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        TestAccount seller = registerAndLogin("Ravi Seller", "seller." + suffix + "@solvio.local", "SELLER");
        TestAccount owner = registerAndLogin("Meera Owner", "owner." + suffix + "@solvio.local", "OWNER");
        TestAccount customer = registerAndLogin("Asha Buyer", "buyer." + suffix + "@solvio.local", "CUSTOMER");
        TestAccount admin = createAdmin("admin.listings." + suffix + "@solvio.local");

        Long categoryId = objectMapper.readTree(
                mockMvc.perform(get("/api/categories"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString())
                .get(0).get("categoryId").asLong();

        // Seller creates PRODUCT listing
        MvcResult prodRes = mockMvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + seller.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", categoryId,
                                "title", "Refurbished Office Laptop",
                                "description", "16GB RAM, 512GB SSD",
                                "listingType", "PRODUCT",
                                "price", 28500,
                                "location", "Hyderabad"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.listingType", is("PRODUCT")))
                .andReturn();
        long prodId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("listingId").asLong();

        // Owner creates RENTAL listing
        mockMvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + owner.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", categoryId,
                                "title", "2BHK Furnished Flat",
                                "description", "Near metro station with parking",
                                "listingType", "RENTAL",
                                "price", 19000,
                                "location", "Hyderabad"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.listingType", is("RENTAL")));

        // Customer cannot create a listing (403)
        mockMvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + customer.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", categoryId,
                                "title", "Unauthorized Item",
                                "listingType", "PRODUCT",
                                "price", 500,
                                "location", "Hyderabad"
                        ))))
                .andExpect(status().isForbidden());

        // Customer can view active listings
        mockMvc.perform(get("/api/listings")
                        .header("Authorization", "Bearer " + customer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));

        // Seller updates then deletes own listing
        mockMvc.perform(put("/api/listings/" + prodId)
                        .header("Authorization", "Bearer " + seller.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", categoryId,
                                "title", "Refurbished Office Laptop Pro",
                                "description", "Updated specs",
                                "listingType", "PRODUCT",
                                "price", 29500,
                                "location", "Hyderabad"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Refurbished Office Laptop Pro")));

        mockMvc.perform(delete("/api/listings/" + prodId)
                        .header("Authorization", "Bearer " + seller.token()))
                .andExpect(status().isOk());

        // Admin analytics reflects sellers, owners, and active listings
        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSellers", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.totalOwners", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.totalListings", greaterThanOrEqualTo(1)));
    }
}
