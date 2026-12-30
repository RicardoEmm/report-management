package org.ricardoemm.expense.report.storage;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.s3.S3Client;

public class FileStorage {

    private final S3Client client = S3Client.builder()
            .httpClientBuilder(UrlConnectionHttpClient.builder())
            .build();

    private final String BUCKET = System.getenv("BUCKET_NAME");

    public static String keyFor(String reportId) {
        return "reports/" + reportId + ".csv";
    }

    public void upload(String key, String content) {
        client.putObject(p -> p.bucket(BUCKET).key(key).contentType("text/csv; charset=utf-8"),
                RequestBody.fromString(content));
    }

    public void delete(String key) {
        client.deleteObject(d -> d.bucket(BUCKET).key(key));
    }
}
