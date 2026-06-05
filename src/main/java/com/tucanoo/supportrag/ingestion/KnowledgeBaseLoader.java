package com.tucanoo.supportrag.ingestion;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Loads the knowledge base into the vector store when the application starts.
 *
 * <p>This is the "ingestion" step of RAG. It runs once: it reads every markdown file in
 * {@code resources/kb}, splits each file into smaller chunks, and stores them in PostgreSQL. While
 * storing, Spring AI automatically asks OpenAI to turn each chunk into an embedding (a list of
 * numbers that captures its meaning), so we can later search by meaning instead of by keyword.
 *
 * <p>It is idempotent: if the vector store already has data, it does nothing. This means you can
 * restart the app freely without creating duplicate chunks.
 */
@Component
public class KnowledgeBaseLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseLoader.class);

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;
    private final String knowledgeBaseLocation;

    public KnowledgeBaseLoader(VectorStore vectorStore,
                               JdbcTemplate jdbcTemplate,
                               @Value("${app.kb.location}") String knowledgeBaseLocation) {
        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
        this.knowledgeBaseLocation = knowledgeBaseLocation;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Integer existing = jdbcTemplate.queryForObject("SELECT count(*) FROM vector_store", Integer.class);
        if (existing != null && existing > 0) {
            log.info("Knowledge base already loaded ({} chunks). Skipping ingestion.", existing);
            return;
        }

        Resource[] files = new PathMatchingResourcePatternResolver().getResources(knowledgeBaseLocation);
        log.info("Ingesting knowledge base from {} ({} files found)...", knowledgeBaseLocation, files.length);

        // 1. Read each markdown file into Documents, remembering which file each came from.
        List<Document> documents = new ArrayList<>();
        for (Resource file : files) {
            MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()
                    .withAdditionalMetadata("source", file.getFilename())
                    .build();
            documents.addAll(new MarkdownDocumentReader(file, config).get());
        }

        // 2. Split the documents into smaller chunks. Smaller chunks search more accurately.
        //    The splitter copies our "source" metadata onto every chunk.
        List<Document> chunks = TokenTextSplitter.builder()
                .withChunkSize(400)
                .build()
                .apply(documents);

        // 3. Store the chunks. Spring AI embeds each one via OpenAI and writes it to pgvector.
        log.info("Embedding and storing {} chunks...", chunks.size());
        vectorStore.add(chunks);
        log.info("Knowledge base ingestion complete.");
    }
}
