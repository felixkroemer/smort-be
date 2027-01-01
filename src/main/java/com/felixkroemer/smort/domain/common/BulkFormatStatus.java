package com.felixkroemer.smort.domain.common;

public enum BulkFormatStatus {
  PENDING,
  IN_PROGRESS,
  WAITING_RETRY,
  COMPLETED,
  FAILED,
  CANCELLED
}
