package com.tucanoo.supportrag.web.dto;

/**
 * One knowledge-base article that was used to answer the question.
 * Shown under the answer so the user can see where it came from.
 *
 * @param title   a friendly title, e.g. "Password Reset"
 * @param file    the source file name, e.g. "04-password-reset.md"
 * @param excerpt a short piece of the matching text
 */
public record Source(String title, String file, String excerpt) {
}
