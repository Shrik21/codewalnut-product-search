package com.codewalnut.searchhub.search;

import java.util.List;

public final class SearchValidationException extends RuntimeException {

  private final List<String> errors;

  public SearchValidationException(List<String> errors) {
    super(String.join("; ", errors));
    this.errors = List.copyOf(errors);
  }

  public List<String> getErrors() {
    return errors;
  }
}
