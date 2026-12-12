package com.studymate.service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import com.studymate.exception.PdfProcessingException;
import com.studymate.model.PdfExtraction;
import com.studymate.model.PdfPage;

/**
 * Reads text from a PDF with Apache PDFBox, page by page.
 */
@Service
public class PdfProcessingService {

    public PdfExtraction extract(File pdfFile) {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            int pageCount = document.getNumberOfPages();
            if (pageCount == 0) {
                throw new PdfProcessingException("The PDF has no pages.");
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);

            List<PdfPage> pages = new ArrayList<>();
            for (int page = 1; page <= pageCount; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String text = stripper.getText(document).trim();
                if (!text.isEmpty()) {
                    pages.add(new PdfPage(page, text));
                }
            }

            if (pages.isEmpty()) {
                throw new PdfProcessingException(
                        "No text could be extracted from this PDF. It may contain only scanned images.");
            }
            return new PdfExtraction(pageCount, pages);
        } catch (InvalidPasswordException ex) {
            throw new PdfProcessingException(
                    "This PDF is password protected. Please upload a PDF without a password.", ex);
        } catch (IOException ex) {
            throw new PdfProcessingException(
                    "This file could not be read as a PDF. It may be corrupt or not a PDF file.", ex);
        }
    }
}
