package io.floci.fraud;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

/** Returns the raw S3 receipt artifact for a transaction (the "view raw" link). */
@Path("/api/receipt")
public class ReceiptResource {

    private final S3Client s3;
    private final String bucket;

    public ReceiptResource(S3Client s3, AppConfig config) {
        this.s3 = s3;
        this.bucket = config.bucket();
    }

    @GET
    @Path("/{userId}/{txId}")
    @Produces(MediaType.APPLICATION_JSON)
    public String receipt(@PathParam("userId") String userId, @PathParam("txId") String txId) {
        try {
            ResponseBytes<GetObjectResponse> obj = s3.getObjectAsBytes(
                    GetObjectRequest.builder()
                            .bucket(bucket)
                            .key("receipts/" + userId + "/" + txId + ".json")
                            .build());
            return obj.asUtf8String();
        } catch (Exception e) {
            throw new NotFoundException("receipt not found for " + txId);
        }
    }
}
