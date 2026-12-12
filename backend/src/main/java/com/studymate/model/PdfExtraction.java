package com.studymate.model;

import java.util.List;

/**
 * Result of reading a PDF: the page count and the text of every page that has text.
 */
public record PdfExtraction(int pageCount, List<PdfPage> pages) {
}
