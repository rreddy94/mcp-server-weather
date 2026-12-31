package com.example.mcp.weather.service;

import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PostConstruct;
import org.springframework.ai.document.Document;
import org.springframework.ai.mcp.annotation.*;
import org.springframework.ai.mcp.annotation.context.McpSyncRequestContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DocumentService {

    private final Map<String, Document> documents = new ConcurrentHashMap<>();

    @PostConstruct
    void init() {

        Document policyDocument = new Document(
                "This is a policy document",
                Map.of(
                        "classification", "public",
                        "mimeType", "text/plain"
                )
        );
        documents.put("policyDocument", policyDocument);
    }

    @McpResource(
            uri = "document://{id}",
            name = "Document",
            description = "Access Stored Documents"
    )
    public McpSchema.ReadResourceResult getDocument(String id, McpMeta mcpMeta) {
        Document document = documents.get(id);

        if(Objects.isNull(document)) {
            return McpSchema.ReadResourceResult.builder(List.of(
                    McpSchema.TextResourceContents.builder("document://" + id, "Document Not Found")
                            .mimeType("text/plain").build()
            )).build();
        }

        String accessLevel = (String) mcpMeta.get("accessLevel");
        if("restricted".equalsIgnoreCase((String) document.getMetadata().get("classification")) &&
        !"admin".equalsIgnoreCase(accessLevel)) {
            return McpSchema.ReadResourceResult.builder(List.of(
                    McpSchema.TextResourceContents.builder("document://" + id, "Access Denied")
                            .mimeType("text/plain").build()
            )).build();
        }

        return McpSchema.ReadResourceResult.builder(List.of(
                McpSchema.TextResourceContents.builder("document://" + id, document.getFormattedContent())
                        .mimeType((String) document.getMetadata().get("mimeType")).build()
        )).build();
    }

    @McpTool(name = "analyze-document",
            description = "Analyze document content")
    public String analyzeDocument(
            McpSyncRequestContext mcpSyncRequestContext,
            @McpToolParam(description = "Document Id", required = true) String documentId,
            @McpToolParam(description = "Analysis Type", required = false) String type
    ) {
        Document document = documents.get(documentId);
        if(Objects.isNull(document)) {
            return "Document not found";
        }

        Object progressToken = mcpSyncRequestContext.request().progressToken();
        if(Objects.nonNull(progressToken)) {
            mcpSyncRequestContext.progress(p -> p.progress(0.0).total(1.0).message("Starting Analysis"));
        }

        //perform analysis
        String analysisType = type != null ? type : "summary";
        String result = "Performed the analysis";

        if(Objects.nonNull(progressToken)) {
            mcpSyncRequestContext.progress(p -> p.progress(1.0).total(1.0).message("Analysis Complete"));
        }
        return result;
    }

    @McpPrompt(
            name = "document-summary",
            description = "Generate document summary prompt"
    )
    public McpSchema.GetPromptResult documentSummaryPrompt(
            @McpArg(name = "docId", required = true) String docId,
            @McpArg(name = "length", required = false) String length
    ) {
        Document document = documents.get(docId);
        if(Objects.isNull(document)) {
            return McpSchema.GetPromptResult.builder(List.of(
                    new McpSchema.PromptMessage(McpSchema.Role.ASSISTANT,
                            McpSchema.TextContent.builder("Document not found").build())
            )).description("error").build();
        }

        String promptText = String.format("Please summarize the following document in %s: \n \n %s",
                length != null ? length: "a few paragraphs",
                document.getFormattedContent());

        return McpSchema.GetPromptResult
                .builder(List.of(
                    new McpSchema.PromptMessage(McpSchema.Role.USER,
                    McpSchema.TextContent.builder(promptText).build())
                ))
                .description("Document Summary")
                .build();

    }

    @McpComplete(prompt = "document-summary")
    public List<String> completeDocumentId(String prefix) {

        return documents.keySet().stream()
                .filter(id -> id.startsWith(prefix))
                .sorted()
                .limit(10)
                .toList();
    }

}
