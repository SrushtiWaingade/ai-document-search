package com.ai.docsearch.config;

import com.ai.docsearch.service.DocumentService;
import com.ai.docsearch.service.IndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Runs once at startup: stores every .txt file in app.documents-dir in the DB,
 * then builds the Lucene index from the DB.
 */
@Component
public class DocumentLoader implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DocumentLoader.class);

    private static final String TXT_EXTENSION = ".txt";

    @Autowired
    DocumentService documentService;

    @Autowired
    IndexService indexService;

    @Value("${app.documents-dir}")
    String documentsDir;

    @Override
    public void run(String... args) throws IOException {
        int loaded = loadDocuments(Path.of(documentsDir));
        logger.info("Loaded {} documents from {}", loaded, documentsDir);
        indexService.rebuild();
    }

    public int loadDocuments(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            logger.warn("Documents folder not found: {}", folder.toAbsolutePath());
            return 0;
        }

        List<Path> txtFiles;
        try (Stream<Path> files = Files.list(folder)) {
            txtFiles = files.filter(file -> file.toString().endsWith(TXT_EXTENSION)).sorted().toList();
        }

        int loaded = 0;
        for (Path file : txtFiles) {
            String content = Files.readString(file);
            if (content.isBlank()) {
                continue;
            }
            String fileName = file.getFileName().toString();
            String title = fileName.substring(0, fileName.length() - TXT_EXTENSION.length());
            documentService.saveOrUpdate(title, content);
            loaded++;
        }
        return loaded;
    }
}