package com.github.santanukar43;

public record Configuration(String tableName,
                            String pkAttributeName,
                            String seedAttributeName,
                            String pkAttributeValue,
                            int ticketsToGenerate) {
}

