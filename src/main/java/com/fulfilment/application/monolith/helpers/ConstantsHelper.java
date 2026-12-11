package com.fulfilment.application.monolith.helpers;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ConstantsHelper {

  @NoArgsConstructor(access = AccessLevel.PRIVATE)
  public static final class ErrorMessage {
    public static final String BUSINESS_CODE_MANDATORY = "Business Unit Code is mandatory";
    public static final String LOCATION_CAPACITY_EXCEEDED = "Maximum capacity exceeded for location is [{0}]";
    public static final String LOCATION_ILEGAL_ARGUMENT = "Location identifier must not be null or empty";
    public static final String LOCATION_MANDATORY = "Location is mandatory";
    public static final String LOCATION_NOT_FOUND = "Location with identifier [{0}] not found";
    public static final String LOCATION_WAREHOUSE_LIMIT_EXCEEDED = "Maximum number of warehouses reached for location is [{0}]";
    public static final String OPERATION_NOT_NULL = "Operation cannot be null";
    public static final String REQUEST_NOT_HANDLE = "Failed to handle request";
    public static final String STORE_ID_INVALIDLY = "Id was invalidly set on request";
    public static final String STORE_NAME_MISSED = "Store Name was not set on request";
    public static final String STORE_NAME_NOT_NULL = "Store name cannot be null";
    public static final String STORE_NOT_FOUND = "Store with id of [{0}] does not exist";
    public static final String STORE_NOT_NULL = "Store cannot be null";
    public static final String NEW_WAREHOUSE_CAPACITY_INSUFFICIENT = "New warehouse capacity is insufficient for existing stock";
    public static final String WAREHOUSE_ALREADY_ARCHIVED = "Warehouse is already archived";
    public static final String WAREHOUSE_ALREADY_EXISTS = "Warehouse with business unit code [{0}] already exists";
    public static final String WAREHOUSE_CAPACITY_GREATER_ZERO = "Warehouse capacity must be greater than zero";
    public static final String WAREHOUSE_INSUFFICIENT_CAPACITY = "Insufficient capacity for existing stock";
    public static final String WAREHOUSE_NOT_FOUND = "Warehouse with business unit code [{0}] not found";
    public static final String WAREHOUSE_NOT_NULL = "Warehouse cannot be null";
    public static final String WAREHOUSE_MISMATCH = "Warehouse stock mismatch. Expected [{0}], actual [{1}]";
    public static final String WAREHOUSE_STOCK_NOT_NEGATIVE = "Warehouse stock cannot be negative or null";
    public static final String WAREHOUSE_STOCK_EXCEED_CAPACITY = "Warehouse stock cannot exceed its capacity";
  }

  @NoArgsConstructor(access = AccessLevel.PRIVATE)
  public static final class HttpCodeResponseStatus {
    public static final int UNPROCESSABLE_ENTITY = 422;
  }

  @NoArgsConstructor(access = AccessLevel.PRIVATE)
  public static final class Table {
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Warehouse {
      public static final String BUSINESS_UNIT_CODE = "business_unit_code";
      public static final String LOCATION = "location";
    }
  }
}
