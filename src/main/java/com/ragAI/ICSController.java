
package com.ragAI;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ics")
public class ICSController {

    private final ChatModel chatModel;
    private final VectorStore vectorStore;

    private static final String PROMPT = """
            You are an expert assistant on the Indian Constitution.

            Answer the user's question using ONLY the information
            provided in the DOCUMENTS section.

            Instructions:
            1. Provide accurate and clear answers.
            2. Do not make up information.
            3. If the answer is not available in the documents,
               respond with:
               "I don't know the answer based on the available documents."
            4. Explain the answer in simple language.

            QUESTION:
            {input}

            DOCUMENTS:
            {documents}

            ANSWER:
            """;

    public ICSController(
            ChatModel chatModel,
            VectorStore vectorStore) {

        this.chatModel = chatModel;
        this.vectorStore = vectorStore;
    }

    @GetMapping("/ask")
    public String askQuestion(
            @RequestParam(
                    value = "question",
                    defaultValue = "List all the Articles in the Indian Constitution"
            )
            String question) {

        // 1. Retrieve relevant documents from pgvector
        String relevantDocuments = findSimilarData(question);

        // 2. Prepare prompt parameters
        PromptTemplate template = new PromptTemplate(PROMPT);

        Map<String, Object> parameters = new HashMap<>();

        parameters.put("input", question);
        parameters.put("documents", relevantDocuments);

        // 3. Create prompt
        var prompt = template.create(parameters);

        // 4. Call LLM
        return chatModel.call(prompt)
                .getResult()
                .getOutput()
                .getText();
    }

    private String findSimilarData(String question) {

        // Search top 5 similar documents
        List<Document> documents =
                vectorStore.similaritySearch(
                        SearchRequest.builder()
                                .query(question)
                                .topK(5)
                                .build()
                );

        // Convert retrieved documents into context
        return documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n"));
    }
}
