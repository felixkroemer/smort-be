package com.felixkroemer.smort.infrastructure.dynamodb;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class DynamoDbTableInitializer implements ApplicationRunner {

  private final DynamoDbClient dynamoDbClient;

  @Override
  public void run(ApplicationArguments args) {
    if (tableExists()) {
      return;
    }

    try {
      dynamoDbClient.createTable(createTableRequest());
    } catch (ResourceInUseException ignored) {
    }

    dynamoDbClient
        .waiter()
        .waitUntilTableExists(r -> r.tableName(DynamoDbClientConfig.COMMON_TABLE_NAME));
  }

  private boolean tableExists() {
    try {
      dynamoDbClient.describeTable(r -> r.tableName(DynamoDbClientConfig.COMMON_TABLE_NAME));
      return true;
    } catch (ResourceNotFoundException e) {
      return false;
    }
  }

  private static CreateTableRequest createTableRequest() {
    return CreateTableRequest.builder()
        .tableName(DynamoDbClientConfig.COMMON_TABLE_NAME)
        .billingMode(BillingMode.PAY_PER_REQUEST)
        .attributeDefinitions(
            attributeDefinition("pk"),
            attributeDefinition("sk"),
            attributeDefinition("userDeckIndexGsiPk"),
            attributeDefinition("userDeckIndexGsiSk"),
            attributeDefinition("userNoteIndexGsiPk"),
            attributeDefinition("userNoteIndexGsiSk"),
            attributeDefinition("userAnalysisIndexGsiPk"),
            attributeDefinition("userAnalysisIndexGsiSk"),
            attributeDefinition("statusBulkFormatIndexGsiPk"),
            attributeDefinition("statusBulkFormatIndexGsiSk"))
        .keySchema(
            keySchemaElement("pk", KeyType.HASH), keySchemaElement("sk", KeyType.RANGE))
        .globalSecondaryIndexes(
            globalSecondaryIndex("UserDeckIndex", "userDeckIndexGsiPk", "userDeckIndexGsiSk"),
            globalSecondaryIndex("UserNoteIndex", "userNoteIndexGsiPk", "userNoteIndexGsiSk"),
            globalSecondaryIndex(
                "UserAnalysisIndex", "userAnalysisIndexGsiPk", "userAnalysisIndexGsiSk"),
            globalSecondaryIndex(
                "StatusBulkFormatIndex",
                "statusBulkFormatIndexGsiPk",
                "statusBulkFormatIndexGsiSk"))
        .build();
  }

  private static AttributeDefinition attributeDefinition(String name) {
    return AttributeDefinition.builder()
        .attributeName(name)
        .attributeType(ScalarAttributeType.S)
        .build();
  }

  private static KeySchemaElement keySchemaElement(String name, KeyType keyType) {
    return KeySchemaElement.builder().attributeName(name).keyType(keyType).build();
  }

  private static GlobalSecondaryIndex globalSecondaryIndex(
      String indexName, String partitionKey, String sortKey) {
    return GlobalSecondaryIndex.builder()
        .indexName(indexName)
        .keySchema(
            keySchemaElement(partitionKey, KeyType.HASH),
            keySchemaElement(sortKey, KeyType.RANGE))
        .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
        .build();
  }
}
