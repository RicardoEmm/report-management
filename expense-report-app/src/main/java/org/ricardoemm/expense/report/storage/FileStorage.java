package org.ricardoemm.expense.report.storage;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.time.Duration;

public class FileStorage {

    private final S3Client client = S3Client.builder()
            .httpClientBuilder(UrlConnectionHttpClient.builder())
            .build();

    private final S3Presigner presigner = S3Presigner.create();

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

    public String downloadUrl(String key, Duration duration) {
        return presigner.presignGetObject(p -> p.signatureDuration(duration)
                .getObjectRequest(g -> g.bucket(BUCKET)
                        .key(key)
                        .responseContentDisposition("attachment; filename=\"report.csv\"")))
                .url()
                .toString();
    }
}
