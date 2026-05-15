package com.qiuzhi.agent.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loginUploadCreateAnalysisAndConversationFlow() throws Exception {
        String token = loginAndGetToken();

        Long resumeId = uploadResume(token);

        MvcResult jobResult = mockMvc.perform(post("/api/jobs")
                        .with(csrf().asHeader())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Java 后端开发实习生",
                                  "company":"示例科技",
                                  "jdText":"岗位职责：1. 参与 Java 后端接口开发；2. 负责 Spring Boot、MySQL、Redis 相关功能实现；岗位要求：熟悉 Java、Spring Boot、MySQL、Redis、Git、SQL、HTTP、JVM、数据结构。"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jobId").exists())
                .andReturn();

        Long jobId = objectMapper.readTree(jobResult.getResponse().getContentAsString()).path("data").path("jobId").asLong();

        MvcResult analysisResult = mockMvc.perform(post("/api/analysis/run")
                        .with(csrf().asHeader())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "resumeId": %d,
                                  "jobId": %d
                                }
                                """.formatted(resumeId, jobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.analysisId").exists())
                .andReturn();

        Long analysisId = objectMapper.readTree(analysisResult.getResponse().getContentAsString()).path("data").path("analysisId").asLong();

        mockMvc.perform(get("/api/analysis/{analysisId}", analysisId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.score").exists());

        MvcResult streamStart = mockMvc.perform(post("/api/agent/chat/stream")
                        .with(csrf().asHeader())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "analysisId": %d,
                                  "message": "给我 5 个面试官可能会问的问题"
                                }
                                """.formatted(analysisId)))
                .andExpect(request().asyncStarted())
                .andReturn();

        String sseBody = waitForSseBody(streamStart);
        org.hamcrest.MatcherAssert.assertThat(sseBody, org.hamcrest.Matchers.containsString("event:tool_start"));
        org.hamcrest.MatcherAssert.assertThat(sseBody, org.hamcrest.Matchers.containsString("event:tool_result"));
        org.hamcrest.MatcherAssert.assertThat(sseBody, org.hamcrest.Matchers.containsString("event:delta"));
        org.hamcrest.MatcherAssert.assertThat(sseBody, org.hamcrest.Matchers.containsString("event:done"));

        mockMvc.perform(get("/api/agent/conversations")
                        .header("Authorization", "Bearer " + token)
                        .param("analysisId", String.valueOf(analysisId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").exists());

        JsonNode doneConversation = extractDonePayload(sseBody);
        long conversationId = doneConversation.path("conversationId").asLong();

        mockMvc.perform(get("/api/agent/conversations/{id}/messages", conversationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].role").value("user"))
                .andExpect(jsonPath("$.data[1].toolTrace").isArray());
    }

    @Test
    void uploadScanLikePdfShouldFail() throws Exception {
        String token = loginAndGetToken();
        byte[] pdf = createPdf("short");
        MockMultipartFile file = new MockMultipartFile("file", "scan.pdf", "application/pdf", pdf);

        mockMvc.perform(multipart("/api/resumes/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("仅支持文本型 PDF，扫描件暂不支持"));
    }

    @Test
    void previewEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/resumes/1/preview"))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetToken() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"demo",
                                  "password":"123456"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").exists())
                .andReturn();

        return objectMapper.readTree(loginResult.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private Long uploadResume(String token) throws Exception {
        byte[] pdf = createPdf("""
                EDUCATION
                University of Example Computer Science
                SKILLS
                Java Spring Boot MySQL Redis Git SQL HTTP JVM data structure
                PROJECTS
                AI Job Coach Agent backend development with Spring Boot and Redis cache optimization for internship practice
                INTERNSHIPS
                Example Tech backend intern API integration and testing
                CERTIFICATES
                CET6
                """ + UUID.randomUUID());

        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", pdf);
        MvcResult uploadResult = mockMvc.perform(multipart("/api/resumes/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resumeId").exists())
                .andReturn();

        return objectMapper.readTree(uploadResult.getResponse().getContentAsString()).path("data").path("resumeId").asLong();
    }

    private byte[] createPdf(String text) throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                stream.newLineAtOffset(50, 700);
                for (String line : text.split("\n")) {
                    stream.showText(line);
                    stream.newLineAtOffset(0, -14);
                }
                stream.endText();
            }
            java.io.ByteArrayOutputStream outputStream = new java.io.ByteArrayOutputStream();
            document.save(outputStream);
            return outputStream.toByteArray();
        }
    }

    private JsonNode extractDonePayload(String sseBody) throws Exception {
        String[] chunks = sseBody.split("\n\n");
        for (String chunk : chunks) {
            if (chunk.contains("event:done")) {
                for (String line : chunk.split("\n")) {
                    if (line.startsWith("data:")) {
                        return objectMapper.readTree(line.substring(5).trim());
                    }
                }
            }
        }
        return objectMapper.createObjectNode();
    }

    private String waitForSseBody(MvcResult result) throws Exception {
        long deadline = System.currentTimeMillis() + 5000;
        String body = "";
        while (System.currentTimeMillis() < deadline) {
            body = result.getResponse().getContentAsString();
            if (body.contains("event:done")) {
                return body;
            }
            Thread.sleep(100);
        }
        return body;
    }
}
