
package com.github.santanukar43;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.santanukar43.generator.Generator;
import software.amazon.awssdk.auth.credentials.EnvironmentVariableCredentialsProvider;
import software.amazon.awssdk.http.crt.AwsCrtHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/**
 * The module containing all dependencies required by the {@link App}.
 */
public class DependencyFactory {

    private DependencyFactory() {}

    /**
     * @return an instance of DynamoDbAsyncClient
     */
    public static DynamoDbClient dynamoDbClient() {
        return DynamoDbClient.builder()
                       .credentialsProvider(EnvironmentVariableCredentialsProvider.create())
                       .region(Region.of(System.getenv("REGION")))
                       .httpClientBuilder(AwsCrtHttpClient.builder())
                       .build();
    }

    public static Generator generator() {
        return new Generator();
    }

    public static ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    public static Configuration configuration() {
        return new Configuration(getEnvOrThrow("TABLE_NAME"),
                getEnvOrThrow("PK_ATTRIBUTE_NAME"),
                getEnvOrThrow("SEED_ATTRIBUTE_NAME"),
                getEnvOrThrow("PK_ATTRIBUTE_VALUE"),
                Integer.parseInt(getEnvOrThrow("TICKETS_TO_GENERATE")));
    }


    private static String getEnvOrThrow(String variableName) {
        String value = System.getenv(variableName);
        if (value == null) throw new IllegalStateException(String.format("%s env variable not set", variableName));
        return value;
    }
}
