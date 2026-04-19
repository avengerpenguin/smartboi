package com.avengerpenguin.smartboi;

import com.avengerpenguin.smartboi.index.Index;
import dev.langchain4j.model.embedding.EmbeddingModel;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.io.IOException;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.IndexReader;
import org.apache.lucene.search.*;

@Path("/")
public class SearchResource {

    @Inject Template index;

    @Inject Index searchIndex;

    @Inject EmbeddingModel embeddingModel;

    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance index() {
        return index.instance();
    }

    @GET
    @Path("/test")
    @Produces(MediaType.TEXT_HTML)
    public String test() {
        return "<p>Loaded without a page reload.</p>";
    }

    @GET
    @Path("/search")
    @Produces(MediaType.TEXT_HTML)
    public String search(@QueryParam("q") String queryText) throws IOException {
        final IndexReader reader = searchIndex.reader();
        final IndexSearcher searcher = new IndexSearcher(reader);

        // Convert query to vector using text-embedding-ada-002 model
        float[] queryVector = embeddingModel.embed(queryText).content().vector();

        // Search index for vectors similar to query vector
        Query query = new KnnFloatVectorQuery("content_vector", queryVector, 1);
        TopDocs topDocs = searcher.search(query, 100);
        ScoreDoc[] hits = topDocs.scoreDocs;

        System.err.println("Found " + hits.length + " hits.");

        return Arrays.stream(hits)
                .map(
                        hit -> {
                            Document d = null;
                            try {
                                d = searcher.storedFields().document(hit.doc);
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                            return "<li>" + d.get("title") + "</li>";
                        })
                .collect(Collectors.joining("\n"));
    }
}
