package io.floci.fraud;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import io.floci.testcontainers.FlociContainer;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * A real local cloud, scoped to one test. Testcontainers starts Floci, the AWS
 * SDK points at it, and S3 "just works" — no shared environment, no mocks.
 * This is the slide-19 example, made runnable against the demo app's stack.
 */
@Testcontainers
class S3IntegrationTest {

    static {
        // Docker Engine 29 rejects the old API version docker-java falls back to.
        // Pin a version within the daemon's supported range (min 1.40) so the
        // client negotiates cleanly. Set before FlociContainer touches Docker.
        if (System.getProperty("api.version") == null) {
            System.setProperty("api.version", "1.44");
        }
    }

    @Container
    static FlociContainer floci = new FlociContainer();

    @Test
    void createsBucket() {
        S3Client s3 = S3Client.builder()
                .endpointOverride(URI.create(floci.getEndpoint()))
                .region(Region.of(floci.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(floci.getAccessKey(), floci.getSecretKey())))
                .forcePathStyle(true)
                .build();

        s3.createBucket(b -> b.bucket("my-bucket"));

        boolean exists = s3.listBuckets().buckets().stream()
                .anyMatch(b -> "my-bucket".equals(b.name()));
        assertTrue(exists, "bucket 'my-bucket' should exist after createBucket");
    }
}
