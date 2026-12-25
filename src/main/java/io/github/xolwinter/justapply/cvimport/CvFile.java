package io.github.xolwinter.justapply.cvimport;

import io.github.xolwinter.justapply.web.UserError;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;

/** Gets the text out of a PDF, Word or plain text file. */
final class CvFile {

    private static final int MAX_XML = 20_000_000; // a small zip can hide a huge document

    private CvFile() {
    }

    static String read(String name, byte[] content) {
        String kind = name.toLowerCase(Locale.ROOT).replaceFirst("^.*\\.", "");
        String text;
        try {
            text = switch (kind) {
                case "pdf" -> pdf(content);
                case "docx" -> word(content);
                case "txt", "md" -> new String(content, StandardCharsets.UTF_8);
                default -> throw UserError.badRequest("Choose a PDF, a Word file (.docx) or a text file.");
            };
        } catch (IOException | XMLStreamException e) {
            throw UserError.badRequest("This file could not be read. Paste the text of your CV instead.");
        }
        text = text.replace("\r", "").replace('\u00a0', ' ').replaceAll("[ \\t]+\n", "\n").replaceAll("\n{3,}", "\n\n").strip();
        if (text.isEmpty()) {
            throw UserError.badRequest("There is no text in this file: it may be a picture of a CV. Paste the text instead.");
        }
        return text;
    }

    private static String pdf(byte[] content) throws IOException {
        try (var document = Loader.loadPDF(content)) {
            return new PDFTextStripper().getText(document);
        }
    }

    /** A .docx is a zip: its text is in word/document.xml, inside "t" elements grouped in "p" paragraphs. */
    private static String word(byte[] content) throws IOException, XMLStreamException {
        try (var zip = new ZipInputStream(new ByteArrayInputStream(content))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (entry.getName().equals("word/document.xml")) {
                    byte[] xml = zip.readNBytes(MAX_XML + 1);
                    if (xml.length > MAX_XML) {
                        throw new IOException("Document too large");
                    }
                    return paragraphs(new ByteArrayInputStream(xml));
                }
            }
        }
        throw new IOException("Not a Word document");
    }

    private static String paragraphs(InputStream xml) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false); // no external files, no entity tricks
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        XMLStreamReader reader = factory.createXMLStreamReader(xml);
        StringBuilder text = new StringBuilder();
        boolean inText = false;
        while (reader.hasNext()) {
            switch (reader.next()) {
                case XMLStreamConstants.START_ELEMENT -> {
                    switch (reader.getLocalName()) {
                        case "t" -> inText = true;
                        case "tab" -> text.append(' ');
                        case "br" -> text.append('\n');
                        default -> { }
                    }
                }
                case XMLStreamConstants.END_ELEMENT -> {
                    inText = inText && !reader.getLocalName().equals("t");
                    if (reader.getLocalName().equals("p")) {
                        text.append('\n');
                    }
                }
                case XMLStreamConstants.CHARACTERS -> {
                    if (inText) {
                        text.append(reader.getText());
                    }
                }
                default -> { }
            }
        }
        return text.toString();
    }
}
