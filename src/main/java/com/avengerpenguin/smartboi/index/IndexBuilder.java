package com.avengerpenguin.smartboi.index;

import dev.langchain4j.model.embedding.EmbeddingModel;
import io.quarkus.picocli.runtime.annotations.TopCommand;
import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.QuarkusApplication;
import io.quarkus.runtime.annotations.QuarkusMain;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipFile;
import me.tongfei.progressbar.ProgressBar;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.lucene.codecs.lucene104.Lucene104Codec;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.KnnFloatVectorField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.VectorSimilarityFunction;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import picocli.CommandLine;

@TopCommand
@QuarkusMain(name = "index-builder")
@CommandLine.Command
public final class IndexBuilder implements Runnable, QuarkusApplication {

    private static final Path INPUT_ZIP =
            Paths.get("vector_database_wikipedia_articles_embedded.zip");
    private static final Path OUTPUT_INDEX_DIR = Paths.get("target", "lucene-index");

    @Inject CommandLine.IFactory factory;

    @Inject EmbeddingModel embeddingModel;
    @Inject SummarisationService summarisationService;

    public static void main(String[] args) {
        System.setProperty("quarkus.package.main-class", "index-builder");
        Quarkus.run(IndexBuilder.class, args);
    }

    @Override
    public int run(String... args) {
        return new CommandLine(this, factory).execute(args);
    }

    @Override
    public void run() {

//        if (Files.isDirectory(IndexBuilder.OUTPUT_INDEX_DIR)) {
//            System.err.println(
//                    "Lucene index already exists at "
//                            + OUTPUT_INDEX_DIR.toAbsolutePath()
//                            + ", skipping build.");
//            return;
//        }

        try {
            buildIndex(INPUT_ZIP, OUTPUT_INDEX_DIR);
            System.err.println("Lucene index written to " + OUTPUT_INDEX_DIR.toAbsolutePath());
        } catch (final IOException e) {
            throw new RuntimeException("Failed to build Lucene index", e);
        }
    }

    public void buildIndex(final Path zipPath, final Path indexDir) throws IOException {
        Files.createDirectories(indexDir);

        final CSVFormat csvFormat = CSVFormat.DEFAULT.builder().setHeader().build();
        final Lucene104Codec knnVectorsCodec = new HighDimensionsLucene104Codec();
        //        final IndexWriterConfig config = new IndexWriterConfig(new
        // StandardAnalyzer()).setCodec(knnVectorsCodec);
        final IndexWriterConfig config = new IndexWriterConfig();

        System.err.println("Building Lucene index from " + zipPath.toAbsolutePath());

        try (ZipFile zip = new ZipFile(zipPath.toFile());
                Directory directory = FSDirectory.open(indexDir);
                IndexWriter writer = new IndexWriter(directory, config)) {

            final var entry = zip.entries().nextElement();
            final CSVParser parser =
                    csvFormat.parse(
                            new InputStreamReader(
                                    ProgressBar.wrap(zip.getInputStream(entry), "Data")));
            parser.stream()
                    .map(this::convertRowToDocument)
                    .forEach(
                            doc -> {
                                try {
                                    writer.addDocument(doc);
                                    //                    System.err.print("Indexed " +
                                    // doc.get("title"));
                                } catch (final IOException e) {
                                    throw new RuntimeException(e);
                                }
                            });

            writer.commit();
            System.err.println();
            System.err.println("Lucene index built successfully");
        }
    }

    private Document convertRowToDocument(final CSVRecord record) {
        final Document doc = new Document();
        doc.add(new StringField("id", record.get("id"), Field.Store.YES));
        doc.add(new StringField("url", record.get("url"), Field.Store.YES));
        doc.add(new StringField("title", record.get("title"), Field.Store.YES));
        doc.add(new TextField("text", record.get("text"), Field.Store.YES));

//        float[] titleVector = embeddingModel.embed(record.get("title")).content().vector();
//        //        float[] titleVector = embed(record.get("title"));
//        doc.add(
//                new KnnFloatVectorField(
//                        "title_vector", titleVector, VectorSimilarityFunction.COSINE));

        final String summary = summarisationService.summarise(record.get("text"));
        System.err.println(record.get("title"));
        System.err.println(summary);
        System.err.println();
        float[] contentVector = embeddingModel.embed(summary).content().vector();
        //        float[] contentVector = embed(record.get("text"));
        doc.add(
                new KnnFloatVectorField(
                        "content_vector", contentVector, VectorSimilarityFunction.COSINE));

        return doc;
    }

}
