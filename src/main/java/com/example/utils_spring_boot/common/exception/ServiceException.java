package com.example.utils_spring_boot.common.exception;

import com.fasterxml.jackson.core.JsonProcessingException;

public class ServiceException extends RuntimeException {

  public ServiceException(String errMsg, JsonProcessingException e) {
    super(errMsg, e);
  }
}
