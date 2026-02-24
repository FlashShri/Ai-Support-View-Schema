package com.nextgenERP.ai_support.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AIViewController {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AIViewController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @PostMapping("/generate-view")
    public Map<String, Object> generate(@RequestBody Map<String, Object> request) {

        Map<String, Object> formSchema =
                (Map<String, Object>) request.get("formSchema");

        System.out.println(formSchema);
        String prompt = buildPrompt(formSchema);

        String response = chatClient.prompt()
                .user(prompt)
                .call()
                .content();

        // 🔥 Print RAW AI output
        System.out.println("========== RAW AI RESPONSE ==========");
        System.out.println(response);
        System.out.println("=====================================");

        Map<String, Object> parsed = parseJson(response);

        // 🔥 Print Parsed JSON
        System.out.println("========== PARSED VIEW DRAFT ==========");
        try {
            System.out.println(
                    objectMapper.writerWithDefaultPrettyPrinter()
                            .writeValueAsString(parsed)
            );
        } catch (Exception ignored) {}

        System.out.println("=======================================");

        Map<String, Object> result = new HashMap<>();
        result.put("generatedBy", "AI");
        result.put("viewDraft", parsed);

        return result;
    }
    private String buildPrompt(Map<String, Object> formSchema) {
        try {
            String formJson = objectMapper.writeValueAsString(formSchema);

            return """
You are a deterministic metadata transformation engine.

Your task is to convert a FORM schema into a VIEW schema
used in our ERP system.

You MUST strictly follow the structural contract below.

========================
VIEW SCHEMA CONTRACT
========================

Root object must contain:
- processName (string)
- schemaType = "VIEW"
- layout (object)
- sections (array)
- viewId (string)

layout:
{
  "type": "sectioned",
  "defaultColumns": 2
}

Each section:
{
  "id": string,
  "title": string,
  "visibleAtStages": ["DRAFT","SUBMITTED","INITIATED","APPROVED"],
  "fields": []
}

Each field:
{
  "key": string (must match FORM field.name exactly),
  "label": string,
  "type": one of ["text","number","currency","textarea","status","datetime"],
  "source": "submission" or "system",
  "layout": {
      "row": number,
      "grid": { "xs": 12, "md": 6 }
  }
}

You MUST:
- Use field.name as key
- Convert:
  radio → text
  singleSelect → text
  number → number
  textarea → textarea
- Preserve original labels (English part only)
- Generate row numbers sequentially
- Place all form fields in first section
- Add a second section called "System Information"
  with fields:
    status (type: status, source: system)
    createdAt (type: datetime, source: system)
    updatedAt (type: datetime, source: system)

You MUST NOT:
- Invent new keys
- Rename fields
- Add explanations
- Add comments
- Wrap output in markdown
- Add text before or after JSON

Return ONLY valid JSON.

========================
FORM SCHEMA INPUT
========================
""" + formJson;

        } catch (Exception e) {
            throw new RuntimeException("Failed to build prompt");
        }
    }

    private Map<String, Object> parseJson(String json) {
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            System.err.println("❌ AI returned invalid JSON");
            System.err.println(json);
            throw new RuntimeException("Invalid JSON from AI");
        }
    }
}