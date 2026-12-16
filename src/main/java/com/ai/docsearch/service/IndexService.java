package com.ai.docsearch.service;

import com.ai.docsearch.models.Document;
import com.ai.docsearch.models.Snippet;
import com.ai.docsearch.service.DocumentService;
import com.ai.docsearch.utils.TextUtils;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.en.EnglishAnalyzer;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.StoredFields;
import org.apache.lucene.index.Term;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * In-memory Lucene index. One Lucene doc per sentence, so a hit is already a small snippet.
 * Rebuilt from the DB on every startup.
 */
@Component
public class IndexService {

    private static final String DOC_ID = "docId";

    private static final String TITLE = "title";

    private static final String TEXT = "text";

    @Autowired
    DocumentService documentService;

    private final Analyzer analyzer = new EnglishAnalyzer();

    private final IndexWriter writer;

    public IndexService() {
        try {
            writer = new IndexWriter(new ByteBuffersDirectory(), new IndexWriterConfig(analyzer));
            writer.commit();
        } catch (IOException e) {
            throw new IllegalStateException("Could not create Lucene index", e);
        }
    }

    public void rebuild() throws IOException {
        writer.deleteAll();
        for (Document document : documentService.getAllDocuments()) {
            indexDocument(document);
        }
    }

    public void indexDocument(Document document) throws IOException {
        String docId = String.valueOf(document.getId());
        writer.deleteDocuments(new Term(DOC_ID, docId));
        for (String sentence : TextUtils.sentences(document.getContent())) {
            org.apache.lucene.document.Document luceneDoc = new org.apache.lucene.document.Document();
            luceneDoc.add(new StringField(DOC_ID, docId, Field.Store.YES));
            luceneDoc.add(new StoredField(TITLE, document.getTitle()));
            luceneDoc.add(new TextField(TEXT, sentence, Field.Store.YES));
            writer.addDocument(luceneDoc);
        }
        writer.commit();
    }

    /**
     * BM25 search. documentIds null or empty means search all documents.
     */
    public List<Snippet> search(String queryText, List<Long> documentIds, int limit) throws IOException {
        List<Snippet> snippets = new ArrayList<>();
        if (queryText == null || queryText.isBlank()) {
            return snippets;
        }

        Query query = buildQuery(queryText, documentIds);
        try (DirectoryReader reader = DirectoryReader.open(writer)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            StoredFields storedFields = searcher.storedFields();
            for (ScoreDoc hit : searcher.search(query, limit).scoreDocs) {
                org.apache.lucene.document.Document luceneDoc = storedFields.document(hit.doc);
                snippets.add(new Snippet(Long.valueOf(luceneDoc.get(DOC_ID)), luceneDoc.get(TITLE),
                        luceneDoc.get(TEXT), hit.score));
            }
        }
        return snippets;
    }

    private Query buildQuery(String queryText, List<Long> documentIds) {
        Query textQuery;
        try {
            textQuery = new QueryParser(TEXT, analyzer).parse(QueryParser.escape(queryText));
        } catch (ParseException e) {
            throw new IllegalArgumentException("Bad search query: " + queryText, e);
        }

        if (documentIds == null || documentIds.isEmpty()) {
            return textQuery;
        }

        BooleanQuery.Builder idFilter = new BooleanQuery.Builder();
        for (Long documentId : documentIds) {
            idFilter.add(new TermQuery(new Term(DOC_ID, String.valueOf(documentId))), BooleanClause.Occur.SHOULD);
        }
        return new BooleanQuery.Builder()
                .add(textQuery, BooleanClause.Occur.MUST)
                .add(idFilter.build(), BooleanClause.Occur.FILTER)
                .build();
    }
}