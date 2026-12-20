package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Category;

import java.util.Locale;

/**
 * Validated search parameters. Everything comes in as raw strings from the query string
 * so that bad numbers end up as a 400 from here instead of a Spring conversion error.
 *
 * @param prefix   normalized name prefix, empty means "match all"
 * @param category null means any category
 */
public record SearchRequest(String prefix, Category category, int page, int size) {

    public static final int MAX_QUERY_LENGTH = 80;
    public static final int MAX_PAGE = 1000;
    public static final int MAX_SIZE = 100;
    public static final int DEFAULT_SIZE = 20;

    public static SearchRequest of(String q, String category, String page, String size) {
        return new SearchRequest(
                normalizeQuery(q),
                parseCategory(category),
                parseInt("page", page, 0, 0, MAX_PAGE),
                parseInt("size", size, DEFAULT_SIZE, 1, MAX_SIZE));
    }

    static String normalizeQuery(String q) {
        if (q == null) {
            return "";
        }
        String trimmed = q.trim();
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            throw new InvalidSearchException("q must be at most " + MAX_QUERY_LENGTH + " characters");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    static Category parseCategory(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        // exact match on purpose - "tools" is not accepted, per spec
        for (Category c : Category.values()) {
            if (c.name().equals(value)) {
                return c;
            }
        }
        throw new InvalidSearchException("Unknown category: " + value);
    }

    static int parseInt(String name, String raw, int defaultValue, int min, int max) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new InvalidSearchException(name + " must be a whole number");
        }
        if (value < min || value > max) {
            throw new InvalidSearchException(name + " must be between " + min + " and " + max);
        }
        return value;
    }

    public long offset() {
        return (long) page * size;
    }
}
