package io.floci.fraud;

import java.net.URI;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * Produces AWS SDK v2 clients pointed at Floci. The endpoint override is the
 * crux: inside the ECS container we reach Floci at host.docker.internal:4566.
 */
@ApplicationScoped
public class AwsClients {

    private final AppConfig.Aws aws;

    public AwsClients(AppConfig config) {
        this.aws = config.aws();
    }

    private StaticCredentialsProvider creds() {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(aws.accessKey(), aws.secretKey()));
    }

    @Produces
    @Singleton
    SqsClient sqs() {
        return SqsClient.builder()
                .endpointOverride(URI.create(aws.endpoint()))
                .region(Region.of(aws.region()))
                .credentialsProvider(creds())
                .build();
    }

    @Produces
    @Singleton
    DynamoDbClient dynamo() {
        return DynamoDbClient.builder()
                .endpointOverride(URI.create(aws.endpoint()))
                .region(Region.of(aws.region()))
                .credentialsProvider(creds())
                .build();
    }

    @Produces
    @Singleton
    S3Client s3() {
        return S3Client.builder()
                .endpointOverride(URI.create(aws.endpoint()))
                .region(Region.of(aws.region()))
                .credentialsProvider(creds())
                // path-style is required for Floci/LocalStack-style S3
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }
}
