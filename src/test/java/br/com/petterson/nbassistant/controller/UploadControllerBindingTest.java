package br.com.petterson.nbassistant.controller;

import br.com.petterson.nbassistant.exception.GlobalExceptionHandler;
import br.com.petterson.nbassistant.service.UploadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UploadControllerBindingTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new UploadController(mock(UploadService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void missingFileReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload")
                        .param("category", "COMPLIANCE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void missingCategoryReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(new MockMultipartFile(
                                "file", "guide.pdf", "application/pdf", "test".getBytes())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void invalidCategoryReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(new MockMultipartFile(
                                "file", "guide.pdf", "application/pdf", "test".getBytes()))
                        .param("category", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Categoria invalida. Valores validos de DocumentCategory: " +
                                "RECURSOS_HUMANOS, PRODUTOS_FINANCEIROS, CONTAS_KIDS_TEEN, COMPLIANCE, " +
                                "SEGURANCA, PREVENCAO_FRAUDE, PIX_PAGAMENTOS, ATENDIMENTO, " +
                                "TECNOLOGIA_APIS, MARKETING, OPERACOES"));
    }
}
