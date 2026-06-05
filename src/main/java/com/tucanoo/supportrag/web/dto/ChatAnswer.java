package com.tucanoo.supportrag.web.dto;

import java.util.List;

/**
 * The assistant's answer plus the list of knowledge-base sources it used.
 */
public record ChatAnswer(String answer, List<Source> sources) {
}
