package com.studymate.config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * Application settings. Every value can be overridden with an environment
 * variable, see application.yml and the README.
 */
@ConfigurationProperties(prefix = "studymate")
public class AppProperties {

    /** Folder where uploaded PDF files are stored. */
    private String storageDir = "./data/uploads";

    /** File where the SimpleVectorStore keeps its vectors between restarts. */
    private String vectorStoreFile = "./data/vector-store.json";

    /** Maximum number of characters in one chunk. */
    private int chunkSize = 1000;

    /** Number of characters that two neighbouring chunks share. */
    private int chunkOverlap = 200;

    /** Number of chunks that similarity search returns. */
    private int topK = 5;

    /** Minimum similarity score (0..1) for a chunk to be used as context. */
    private double similarityThreshold = 0.25D;

    /** Largest accepted upload, for example 20MB. */
    private String maxFileSize = "20MB";

    public Path storagePath() {
        return Paths.get(storageDir).toAbsolutePath().normalize();
    }

    public Path vectorStorePath() {
        return Paths.get(vectorStoreFile).toAbsolutePath().normalize();
    }

    public long maxFileSizeBytes() {
        return DataSize.parse(maxFileSize).toBytes();
    }

    public String getStorageDir() {
        return storageDir;
    }

    public void setStorageDir(String storageDir) {
        this.storageDir = storageDir;
    }

    public String getVectorStoreFile() {
        return vectorStoreFile;
    }

    public void setVectorStoreFile(String vectorStoreFile) {
        this.vectorStoreFile = vectorStoreFile;
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public void setChunkSize(int chunkSize) {
        this.chunkSize = chunkSize;
    }

    public int getChunkOverlap() {
        return chunkOverlap;
    }

    public void setChunkOverlap(int chunkOverlap) {
        this.chunkOverlap = chunkOverlap;
    }

    public int getTopK() {
        return topK;
    }

    public void setTopK(int topK) {
        this.topK = topK;
    }

    public double getSimilarityThreshold() {
        return similarityThreshold;
    }

    public void setSimilarityThreshold(double similarityThreshold) {
        this.similarityThreshold = similarityThreshold;
    }

    public String getMaxFileSize() {
        return maxFileSize;
    }

    public void setMaxFileSize(String maxFileSize) {
        this.maxFileSize = maxFileSize;
    }
}
