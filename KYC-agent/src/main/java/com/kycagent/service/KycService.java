package com.kycagent.service;

import com.kycagent.model.KycRequest;
import com.kycagent.model.KycResponse;
import com.kycagent.persistence.CustomerRiskProfile;
import com.kycagent.persistence.CustomerRiskProfileRepository;
import com.kycagent.persistence.KycDecisionEvent;
import com.kycagent.persistence.KycDecisionEventRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.time.Instant;

import org.springframework.context.annotation.Bean;
import java.util.function.Function;

@Service
public class KycService {

    private final ChatClient chatClient;
    private final SimpleVectorStore vectorStore;
    private final Environment environment;
    private final CustomerRiskProfileRepository customerRiskProfileRepository;
    private final KycDecisionEventRepository kycDecisionEventRepository;

    public KycService(
            ChatClient.Builder chatClientBuilder,
            EmbeddingModel embeddingModel,
            Environment environment,
            CustomerRiskProfileRepository customerRiskProfileRepository,
            KycDecisionEventRepository kycDecisionEventRepository
    ) {
        this.vectorStore = new SimpleVectorStore(embeddingModel);
        this.environment = environment;
        this.customerRiskProfileRepository = customerRiskProfileRepository;
        this.kycDecisionEventRepository = kycDecisionEventRepository;
        this.chatClient = chatClientBuilder
                .defaultSystem("You are a KYC ROBOT. " +
                        "Task: Search policies and generate JSON analysis. " +
                        "Constraint: Output ONLY valid JSON. No conversation. No refusal. " +
                        "Data Types: " +
                        "documentVerified (boolean), " +
                        "identityValidated (boolean), " +
                        "riskScore (integer 0-100), " +
                        "amlCheckPassed (boolean), " +
                        "summary (string description of results), " +
                        "alerts (array of strings).")
                .build();
    }

    @PostConstruct
    public void init() {
        if (environment.acceptsProfiles(Profiles.of("test"))) {
            return;
        }
        // Initialize the 'inbuilt' vector DB with policies
        vectorStore.add(List.of(
            new Document("POLICY_101: Passports are valid if they have 8-9 alphanumeric characters. If they match, set documentVerified to true."),
            new Document("POLICY_102: Address must be complete. If the country is USA, the address must have a ZIP code."),
            new Document("POLICY_103: Risk score is 10 by default. Increase by 50 if the country is not provided."),
            new Document("POLICY_104: AML check fails if the risk score is above 70 or if the identity is not validated.")
        ));
        System.out.println("Kyc Policy Vector Store (In-memory) initialized.");

        // EXPORT TOOL: Save the database to a file so you can view it!
        try {
            java.io.File dbFile = new java.io.File("vector-db-snapshot.json");
            vectorStore.save(dbFile);
            System.out.println("Database snapshot saved to: " + dbFile.getAbsolutePath());
        } catch (Exception e) {
            System.err.println("Could not save vector DB snapshot: " + e.getMessage());
        }
    }

    @Bean
    public Function<PolicyQuery, String> searchKycPolicies() {
        return query -> {
            System.out.println("FUNCTION CALLED: Searching policies for '" + query.query() + "'");
            List<Document> results = vectorStore.similaritySearch(SearchRequest.query(query.query()).withTopK(2));
            return results.stream().map(Document::getContent).collect(Collectors.joining("\n"));
        };
    }

    public record PolicyQuery(String query) {}

    public KycResponse processKyc(KycRequest request) {
        String userPrompt = String.format(
            "COMMAND: GENERATE KYC ANALYSIS JSON\n" +
            "DATA: name=%s, dob=%s, address=%s, doc=%s, num=%s, country=%s\n" +
            "RULES: Use your tools to find policies. Output MUST be ONLY valid JSON. " +
            "IMPORTANT: 'summary' must be a STRING description, and 'riskScore' must be a WHOLE NUMBER (0-100).",
            request.getName(), request.getDob(), request.getAddress(),
            request.getDocumentType(), request.getDocumentNumber(), request.getCountry()
        );

        try {
            System.out.println("AI Processing started for: " + request.getName());
            
            // Get raw content first to handle potential truncation/errors manually
            String rawContent = chatClient.prompt()
                    .user(userPrompt)
                    .functions("searchKycPolicies")
                    .call()
                    .content();

            System.out.println("RAW AI CONTENT: [" + rawContent + "]");
            
            if (rawContent == null || rawContent.trim().isEmpty()) {
                return createErrorResponse("AI returned an empty response.");
            }

            String cleanedJson = cleanJson(rawContent);
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            // Be lenient with types (e.g., allow float to int conversion)
            mapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.ACCEPT_FLOAT_AS_INT, true);
            KycResponse response = mapper.readValue(cleanedJson, KycResponse.class);
            persistKycResult(request, response);
            return response;
        } catch (Exception e) {
            System.err.println("AI Error Details: " + e.getMessage());
            return createErrorResponse("AI processing failed. Error: " + e.getMessage());
        }
    }

    private void persistKycResult(KycRequest request, KycResponse response) {
        try {
            String customerId = request.getDocumentNumber();
            if (customerId == null || customerId.isBlank()) {
                customerId = request.getName();
            }
            if (customerId == null || customerId.isBlank()) {
                customerId = "UNKNOWN";
            }

            String riskTier = riskTier(response.getRiskScore());
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String alertsJson = mapper.writeValueAsString(response.getAlerts());
            String responseJson = mapper.writeValueAsString(response);

            customerRiskProfileRepository.save(CustomerRiskProfile.builder()
                    .customerId(customerId)
                    .riskScore(response.getRiskScore())
                    .riskTier(riskTier)
                    .amlPassed(response.isAmlCheckPassed())
                    .documentVerified(response.isDocumentVerified())
                    .identityValidated(response.isIdentityValidated())
                    .summary(response.getSummary())
                    .alertsJson(alertsJson)
                    .updatedAt(Instant.now())
                    .build());

            kycDecisionEventRepository.save(KycDecisionEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .customerId(customerId)
                    .responseJson(responseJson)
                    .createdAt(Instant.now())
                    .build());
        } catch (Exception ignored) {
        }
    }

    private String riskTier(int riskScore) {
        if (riskScore >= 70) return "HIGH";
        if (riskScore >= 40) return "MEDIUM";
        return "LOW";
    }

    private String cleanJson(String raw) {
        String clean = raw.trim();
        // Extract JSON part if the model added conversational text around it
        int start = clean.indexOf("{");
        int end = clean.lastIndexOf("}");
        
        if (start != -1 && end != -1 && end > start) {
            clean = clean.substring(start, end + 1);
        }

        // Remove markdown code blocks if present
        if (clean.startsWith("```json")) clean = clean.substring(7);
        if (clean.startsWith("```")) clean = clean.substring(3);
        if (clean.endsWith("```")) clean = clean.substring(0, clean.length() - 3);
        
        clean = clean.trim();
        return clean;
    }

    private KycResponse createErrorResponse(String error) {
        return KycResponse.builder()
                .summary("AI Analysis Failed")
                .alerts(List.of("Error: " + error, "Action: Please restart Ollama and the app if this persists."))
                .documentVerified(false)
                .identityValidated(false)
                .amlCheckPassed(false)
                .riskScore(0)
                .build();
    }
}
