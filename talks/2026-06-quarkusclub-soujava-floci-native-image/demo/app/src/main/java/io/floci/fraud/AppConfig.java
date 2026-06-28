package io.floci.fraud;

import io.smallrye.config.ConfigMapping;

/**
 * Type-safe view over the {@code app.*} configuration. One place defines every
 * setting the app reads, so resources inject this instead of scattering
 * {@code @ConfigProperty} strings across the codebase.
 */
@ConfigMapping(prefix = "app")
public interface AppConfig {

    /** AWS / Floci wiring (endpoint, region, credentials). */
    Aws aws();

    /** SQS queue the UI enqueues transactions to. */
    String queueName();

    /** DynamoDB table the scored transactions land in. */
    String table();

    /** S3 bucket holding the receipt artifacts. */
    String bucket();

    interface Aws {
        String endpoint();

        String region();

        String accessKey();

        String secretKey();
    }
}
