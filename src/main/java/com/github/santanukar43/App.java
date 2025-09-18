package com.github.santanukar43;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.github.santanukar43.generator.Generator;
import com.github.santanukar43.generator.TambolaGrid;
import com.github.santanukar43.util.Base62Util;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;


/**
 * Lambda function entry point. You can change to use other pojo type or implement
 * a different RequestHandler.
 *
 * @see <a href=https://docs.aws.amazon.com/lambda/latest/dg/java-handler.html>Lambda Java Handler</a>
 * for more information
 */
public class App implements RequestHandler<APIGatewayProxyRequestEvent, Object> {

    private static final String BRACKET_OPEN = "[";
    private static final String BRACKET_CLOSE = "]";
    private static final String COMMA = ",";
    private static final String DOUBLE_QUOTE = "\"";
    private final Logger logger;
    private final DynamoDbClient dynamoDbClient;
    private final Generator generator;
    private final Configuration configuration;

    public App() {
        // Initialize the SDK client outside the handler method so that it can be reused for subsequent invocations.
        // It is initialized when the class is loaded.
        logger = software.amazon.awssdk.utils.Logger.loggerFor(this.getClass()).logger();
        dynamoDbClient = DependencyFactory.dynamoDbClient();
        generator = DependencyFactory.generator();
        configuration = DependencyFactory.configuration();
        // Consider invoking a simple api here to pre-warm up the application, eg: dynamodb#listTables
    }

    @Override
    public Object handleRequest(final APIGatewayProxyRequestEvent request, final Context context) {
        // Read query parameter
        String tid = Optional.ofNullable(request.getQueryStringParameters())
                .orElse(Collections.emptyMap())
                .get("tid");
        if (StringUtils.isNotBlank(tid)) {
            // if query param ticket is present, generate 2 tickets using it and return for playable ticket functionality
            long seedStart = Base62Util.decodeBase62(tid);
            List<String[][]> tickets = new ArrayList<>();
            for (long seed = seedStart; seed < seedStart + 2; seed++) {
                TambolaGrid grid = generator.generateGrid(3, 9, 5, seed);
                tickets.add(grid.getGrid());
            }
            return getResponse(tickets);
        }

        long seedStart = getSeed();
        List<String[][]> tickets = new ArrayList<>();
        for (long seed = seedStart; seed < seedStart + configuration.ticketsToGenerate(); seed++) {
            TambolaGrid grid = generator.generateGrid(3, 9, 5, seed);
            tickets.add(grid.getGrid());
        }
        return getResponse(tickets);
    }

    private Map<String, Object> getResponse(List<String[][]> tickets) {
        Map<String, Object> response = new HashMap<>();
        response.put("statusCode", 200);
        response.put("headers", Map.of("Content-Type", "application/json"));
        try {
            response.put("body", String.format("{\"tickets\":%s}", writeValueAsString(tickets)));
        } catch (Exception e) {
            response.put("body", "{\"error\":\"failed to generate tickets\"}");
        }
        return response;
    }

    private String writeValueAsString(List<String[][]> tickets) {
        StringBuilder builder = new StringBuilder();
        builder.append(BRACKET_OPEN);
        for (int i = 0; i < tickets.size(); i++) {
            builder.append(BRACKET_OPEN);
            String[][] grid = tickets.get(i);
            for (int j = 0; j < grid.length; j++) {
                builder.append(BRACKET_OPEN);
                String[] row = grid[j];
                for (int k = 0; k < row.length; k++) {
                    builder.append(DOUBLE_QUOTE).append(row[k]).append(DOUBLE_QUOTE);
                    if (k < row.length - 1) {
                        builder.append(COMMA);
                    }
                }
                builder.append(j == grid.length - 1 ? BRACKET_CLOSE : BRACKET_CLOSE + COMMA);
            }
            builder.append(i == tickets.size() - 1 ? BRACKET_CLOSE : BRACKET_CLOSE + COMMA);
        }
        builder.append(BRACKET_CLOSE);
        return builder.toString();
    }

    private long getSeed() {
        Map<String, AttributeValue> expressionValues = new HashMap<>();
        expressionValues.put(":inc",
                AttributeValue.builder().n(String.valueOf(configuration.ticketsToGenerate())).build());

        Map<String, AttributeValue> key = new HashMap<>();
        key.put(configuration.pkAttributeName(), AttributeValue.builder().s(configuration.pkAttributeValue()).build());

        UpdateItemRequest request = UpdateItemRequest.builder()
                .tableName(configuration.tableName())
                .key(key)
                .updateExpression("SET #sv = #sv + :inc")
                .expressionAttributeNames(Map.of("#sv", configuration.seedAttributeName()))
                .expressionAttributeValues(expressionValues)
                .returnValues("UPDATED_OLD")
                .build();

        UpdateItemResponse response = dynamoDbClient.updateItem(request);
        logger.info("updated seedValue: {}", response.attributes().get(configuration.seedAttributeName()).n());
        return Long.parseLong(response.attributes().get(configuration.seedAttributeName()).n());
    }
}
