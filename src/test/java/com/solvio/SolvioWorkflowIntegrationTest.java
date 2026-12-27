package com.solvio;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Transactional
class SolvioWorkflowIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private String registerAndLogin(String fullName, String email, String role) throws Exception {
        String registerPayload = objectMapper.writeValueAsString(Map.of(
                "fullName", fullName,
                "email", email,
                "password", "TestPass123!",
                "role", role,
                "city", "Hyderabad"
        ));

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is(email.toLowerCase())));

        String loginPayload = objectMapper.writeValueAsString(Map.of(
                "email", email,
                "password", "TestPass123!"
        ));

        MvcResult loginResult = mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return loginJson.get("token").asText();
    }

    @Test
    void fullCustomerProviderRequestQuotationBookingAndAuthorizationFlow() throws Exception {
        // 1. Verify all 16 categories are seeded
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(16))));

        String suffix = String.valueOf(System.nanoTime());
        String cust1Token = registerAndLogin("Customer One", "cust1." + suffix + "@solvio.local", "CUSTOMER");
        String cust2Token = registerAndLogin("Customer Two", "cust2." + suffix + "@solvio.local", "CUSTOMER");
        String prov1Token = registerAndLogin("Provider One", "prov1." + suffix + "@solvio.local", "SERVICE_PROVIDER");
        String prov2Token = registerAndLogin("Provider Two", "prov2." + suffix + "@solvio.local", "SERVICE_PROVIDER");

        // Block ADMIN self-registration
        String adminRegPayload = objectMapper.writeValueAsString(Map.of(
                "fullName", "Sneaky Admin",
                "email", "admin." + suffix + "@solvio.local",
                "password", "TestPass123!",
                "role", "ADMIN"
        ));
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminRegPayload))
                .andExpect(status().isForbidden());

        // 2. Customer 1 creates a multi-service request
        String requestPayload = objectMapper.writeValueAsString(Map.of(
                "categoryName", "EVENTS, WEDDINGS & FUNCTIONS",
                "selectedServices", List.of("Wedding Catering", "Wedding Decoration", "Photography"),
                "requestTitle", "Full Wedding Coordination Package",
                "description", "Need catering for 250 guests, mandap floral decor, and candid photography.",
                "city", "Hyderabad",
                "address", "Jubilee Hills Road 36",
                "minBudget", 85000,
                "maxBudget", 120000,
                "preferredDate", LocalDate.now().plusDays(14).toString()
        ));

        MvcResult createReqRes = mockMvc.perform(post("/api/service-requests")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceCode", notNullValue()))
                .andExpect(jsonPath("$.selectedServices", hasSize(3)))
                .andExpect(jsonPath("$.status", is("OPEN")))
                .andReturn();

        long requestId = objectMapper.readTree(createReqRes.getResponse().getContentAsString())
                .get("requestId").asLong();

        // Cross-customer unauthorized access check
        mockMvc.perform(get("/api/service-requests/" + requestId)
                        .header("Authorization", "Bearer " + cust2Token))
                .andExpect(status().isForbidden());

        // 3. Providers view available requests & submit quotations
        mockMvc.perform(get("/api/service-requests/available")
                        .header("Authorization", "Bearer " + prov1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].referenceCode", notNullValue()));

        String quote1Payload = objectMapper.writeValueAsString(Map.of(
                "requestId", requestId,
                "quotedPrice", 98000,
                "description", "Includes 3-course banquet, floral mandap, and 2 candid photographers.",
                "estimatedDays", 2,
                "estimatedCompletionTime", "2 days full event setup",
                "additionalNotes", "Free pre-event venue walkthrough included."
        ));

        MvcResult quote1Res = mockMvc.perform(post("/api/quotations")
                        .header("Authorization", "Bearer " + prov1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quote1Payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andReturn();

        long quotation1Id = objectMapper.readTree(quote1Res.getResponse().getContentAsString())
                .get("quotationId").asLong();

        // Duplicate active quotation by same provider must fail (409)
        mockMvc.perform(post("/api/quotations")
                        .header("Authorization", "Bearer " + prov1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quote1Payload))
                .andExpect(status().isConflict());

        // Provider 2 submits competing quotation
        String quote2Payload = objectMapper.writeValueAsString(Map.of(
                "requestId", requestId,
                "quotedPrice", 112000,
                "description", "Premium stage florals, multi-cuisine menu, and drone coverage.",
                "estimatedDays", 3,
                "estimatedCompletionTime", "3 days setup and delivery"
        ));

        mockMvc.perform(post("/api/quotations")
                        .header("Authorization", "Bearer " + prov2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quote2Payload))
                .andExpect(status().isCreated());

        // 4. Customer 1 compares quotations (must see both + provider profile details)
        mockMvc.perform(get("/api/quotations/request/" + requestId)
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].provider.businessName", notNullValue()));

        // Customer 2 cannot read Customer 1's quotations
        mockMvc.perform(get("/api/quotations/request/" + requestId)
                        .header("Authorization", "Bearer " + cust2Token))
                .andExpect(status().isForbidden());

        // 5. Customer 1 selects Quotation 1 to create Booking
        MvcResult bookingRes = mockMvc.perform(post("/api/bookings/quotation/" + quotation1Id)
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingReference", notNullValue()))
                .andExpect(jsonPath("$.bookingStatus", is("PENDING")))
                .andExpect(jsonPath("$.agreedAmount", is(98000)))
                .andReturn();

        long bookingId = objectMapper.readTree(bookingRes.getResponse().getContentAsString())
                .get("bookingId").asLong();

        // Provider 2 (unassigned) cannot view or update Provider 1's booking
        mockMvc.perform(get("/api/bookings/" + bookingId)
                        .header("Authorization", "Bearer " + prov2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/bookings/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + prov2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isForbidden());

        // 6. Provider 1 advances booking: PENDING -> ACCEPTED -> CONFIRMED -> IN_PROGRESS -> COMPLETED
        for (String nextStatus : List.of("ACCEPTED", "CONFIRMED", "IN_PROGRESS", "COMPLETED")) {
            mockMvc.perform(patch("/api/bookings/" + bookingId + "/status")
                            .header("Authorization", "Bearer " + prov1Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", nextStatus))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.bookingStatus", is(nextStatus)));
        }

        // 7. Customer 1 submits review on completed booking
        mockMvc.perform(post("/api/reviews/booking/" + bookingId)
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Smooth coordination and punctual team.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating", is(5)));
    }
}
