package com.avengerpenguin.smartboi.index;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

@ApplicationScoped
public class Index {

    private final Path indexDir =
            Paths.get(System.getProperty("lucene.index.dir", "target/lucene-index"));

    private Directory directory;
    private DirectoryReader reader;

    @PostConstruct
    void init() {
        try {
            this.directory = FSDirectory.open(indexDir);
            this.reader = DirectoryReader.open(directory);
            System.err.println(
                    "Loaded Lucene index from "
                            + indexDir.toAbsolutePath()
                            + " ("
                            + reader.numDocs()
                            + " docs)");
        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to open Lucene index at " + indexDir.toAbsolutePath(), e);
        }
    }

    public DirectoryReader reader() {
        return reader;
    }

    @PreDestroy
    void shutdown() {
        try {
            if (reader != null) {
                reader.close();
            }
            if (directory != null) {
                directory.close();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to close Lucene index", e);
        }
    }
}
