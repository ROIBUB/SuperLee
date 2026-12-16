package DataLayer.query;

import java.util.List;

/** One page of a list. The first page is number 0. */
public record Page<T>(List<T> items, int page, int size, long total) {}
