package com.webappfoundation.site.books;

import java.util.List;

/** A simple page of results: {content, page, size, totalElements, totalPages}. */
public record PageResult<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
