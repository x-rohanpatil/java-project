package com.invoicedesk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class InvoiceDeskApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void contextLoadsSeededDemoAndServesAuthenticatedApi() throws Exception {
        // Unauthenticated API access must return 401
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized());

        // Login with seeded demo credentials
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"aarav@pixelcraft.in\",\"password\":\"demo1234\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("token").asText();
        assertNotNull(token);
        assertFalse(token.isBlank());

        // Dashboard returns seeded aggregates
        MvcResult dashResult = mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode dashJson = objectMapper.readTree(dashResult.getResponse().getContentAsString());
        assertEquals(6, dashJson.get("monthlyIncome").size());
        assertTrue(dashJson.get("totalPending").decimalValue().signum() > 0);
        assertTrue(dashJson.get("totalOverdue").decimalValue().signum() > 0);

        // Invoices list returns 15 seeded invoices and PDF download works
        MvcResult invResult = mockMvc.perform(get("/api/invoices")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode invList = objectMapper.readTree(invResult.getResponse().getContentAsString());
        assertEquals(15, invList.size());

        long firstInvoiceId = invList.get(0).get("id").asLong();
        MvcResult pdfResult = mockMvc.perform(get("/api/invoices/" + firstInvoiceId + "/pdf")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        byte[] pdfBytes = pdfResult.getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 1000);
        assertEquals("%PDF-", new String(pdfBytes, 0, 5));
    }
}
