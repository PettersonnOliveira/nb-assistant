package br.com.petterson.nbassistant;

import br.com.petterson.nbassistant.dto.CategoryInfo;
import br.com.petterson.nbassistant.dto.ChatResponse;
import br.com.petterson.nbassistant.dto.DashboardResponse;
import br.com.petterson.nbassistant.initializer.DocumentInitializer;
import br.com.petterson.nbassistant.rag.RagService;
import br.com.petterson.nbassistant.service.DashboardService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import org.junit.jupiter.api.Test;
import org.springframework.ai.google.genai.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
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

    @Autowired
    private CorsConfigurationSource corsConfigurationSource;

    @MockitoBean
    private VectorStore vectorStore;

    @MockitoBean
    private DocumentInitializer documentInitializer;

    @MockitoBean
    private Client googleGenAiClient;
    @MockitoBean
    private GoogleGenAiEmbeddingConnectionDetails googleGenAiEmbeddingConnectionDetails;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private RagService ragService;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void corsAllowsCloudflareRenderAndLocalhostOrigins() {
        CorsConfiguration cors = corsConfigurationSource.getCorsConfiguration(
                new MockHttpServletRequest("GET", "/api/dashboard"));

        assertThat(cors).isNotNull();
        assertThat(cors.getAllowedOriginPatterns())
                .contains("https://*.pages.dev", "https://nb-assistant.onrender.com", "http://localhost:*");
        assertThat(cors.getAllowedMethods()).containsExactly("GET", "POST", "PUT", "DELETE", "OPTIONS");
        assertThat(cors.getAllowedHeaders()).containsExactly("Authorization", "Content-Type");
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

        mockMvc.perform(get("/api/test")
                        .header("Authorization", "Bearer " + token + "tampered"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUiRequestsAreAllowed() throws Exception {
        when(dashboardService.getDashboard()).thenReturn(
                new DashboardResponse(0, 0, 0, 0, 0, 0, 0, Map.of()));
        when(dashboardService.getCategories()).thenReturn(List.of(
                new CategoryInfo("GENERAL", "Geral", "📁", 1)));
        when(ragService.ask("question", "test-chat", "GENERAL"))
                .thenReturn(new ChatResponse("answer", List.of()));

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDocuments").value(0));

        mockMvc.perform(get("/api/dashboard/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("GENERAL"));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question": "question",
                                  "chatId": "test-chat",
                                  "category": "GENERAL"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("answer"));
    }

    @Test
    void unrelatedUnauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/test"))
                .andExpect(status().isForbidden());
    }
}
