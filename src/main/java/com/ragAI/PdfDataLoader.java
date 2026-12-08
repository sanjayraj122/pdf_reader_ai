
package com.ragAI;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PdfDataLoader {

    private static final Logger log =
            LoggerFactory.getLogger(PdfDataLoader.class);

    @Value("classpath:/indian_constitution.pdf")
    private Resource pdfResource;

    private final VectorStore vectorStore;

    public PdfDataLoader(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostConstruct
    public void loadPdfData() {

        log.info("Checking PDF ingestion...");

        try {

            // 1. Check whether PDF resource exists
            if (!pdfResource.exists()) {
                throw new IllegalStateException(
                        "Indian Constitution PDF not found");
            }

            log.info("Loading Indian Constitution PDF...");

            // 2. Configure PDF reader
            PdfDocumentReaderConfig config =
                    PdfDocumentReaderConfig.builder()
                            .withPagesPerDocument(1)
                            .build();

            // 3. Read PDF
            PagePdfDocumentReader pdfDocumentReader =
                    new PagePdfDocumentReader(pdfResource, config);

            List<Document> documents =
                    pdfDocumentReader.read();

            log.info("Total PDF pages: {}", documents.size());

            TokenTextSplitter tokenTextSplitter =
                    TokenTextSplitter.builder()
                            .withChunkSize(800)
                            .withMinChunkSizeChars(350)
                            .withMinChunkLengthToEmbed(5)
                            .withMaxNumChunks(10000)
                            .withKeepSeparator(true)
                            .build();

            List<Document> chunks =
                    tokenTextSplitter.split(documents);

            log.info("Total PDF chunks: {}", chunks.size());

            // 5. Store chunks in PostgreSQL with pgvector
            vectorStore.add(chunks);

            log.info("PDF successfully stored in pgvector");

        } catch (Exception e) {

            log.error("Failed to load PDF data", e);

            throw new IllegalStateException(
                    "PDF ingestion failed", e);
        }
    }
}
