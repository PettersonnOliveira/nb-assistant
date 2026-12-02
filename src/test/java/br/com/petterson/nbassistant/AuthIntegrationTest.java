package br.com.petterson.nbassistant;

import br.com.petterson.nbassistant.initializer.DocumentInitializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import com.google.genai.Client;
import org.springframework.ai.google.genai.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "JWT_SECRET=test-jwt-secret-key-with-at-least-32-characters",
        "GEMINI_API_KEY=test-key",
        "spring.ai.google.genai.project-id=nb-assistant-ai-test",
        "spring.ai.google.genai.location=us-central1",
        "spring.ai.google.genai.embedding.project-id=nb-assistant-ai-test",
        "spring.ai.google.genai.embedding.location=us-central1",
        "OCI_NAMESPACE=test",
        "OCI_TENANCY_ID=test",
        "OCI_USER_ID=test",
        "OCI_FINGERPRINT=test",
        "OCI_PRIVATE_KEY_PATH=test",
        "OCI_REGION=sa-saopaulo-1",
        "OCI_BUCKET_NAME=test",
        "OCI_COMPARTMENT_ID=test",
        "spring.ai.vectorstore.pgvector.initialize-schema=false"
})
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private VectorStore vectorStore;

    @MockitoBean
    private DocumentInitializer documentInitializer;

    @MockitoBean
    private Client googleGenAiClient;
    @MockitoBean
    private GoogleGenAiEmbeddingConnectionDetails googleGenAiEmbeddingConnectionDetails;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void registerAndLoginReturnValidJwtAndRejectTamperedToken() throws Exception {
        String registerBody = """
                {
                  "name": "Test User",
                  "email": "user@test.com",
                  "password": "password123"
                }
                """;

        MvcResult regResult = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String token = regJson.get("token").asText();
        assertThat(token).isNotBlank();

        String loginBody = """
                {
                  "email": "user@test.com",
                  "password": "password123"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token + "tampered"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isForbidden());
    }
}
