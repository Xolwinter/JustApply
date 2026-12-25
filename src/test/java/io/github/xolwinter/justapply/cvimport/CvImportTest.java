package io.github.xolwinter.justapply.cvimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.xolwinter.justapply.ApiTest;
import io.github.xolwinter.justapply.web.UserError;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class CvImportTest extends ApiTest {

    private static final String CV = """
            Zoé Martin
            zoe@mail.example | 06 12 34 56 78 | +1 514 555 0123
            Data engineer, Acme, 09/2019 - 12/2022
            • Built 12 pipelines
              with Python
            Master, Lyon, 2019""";

    private static final String ANSWER = """
            {"experiences": [
              {"kind": "job", "title": "Data engineer", "organisation": "Acme", "start": "2019-09", "end": "December",
               "raw": "- Built 12 pipelines with Python",
               "facts": [{"category": "result", "text": "Built 12 pipelines", "quote": "Built 12 pipelines"},
                         {"category": "tool", "text": "Used Spark", "quote": "Spark"}]},
              {"kind": "education", "title": "Master", "raw": "Master with honours", "end": "2019"}]}""";

    private static byte[] pdf(String line) throws Exception {
        try (var document = new PDDocument(); var out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            if (!line.isEmpty()) {
                try (var content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 700);
                    content.showText(line);
                    content.endText();
                }
            }
            document.save(out);
            return out.toByteArray();
        }
    }

    private static byte[] word(String xml) throws Exception {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(xml.getBytes(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }

    @Test
    void readsPdfWordAndTextFiles() throws Exception {
        assertThat(CvFile.read("cv.PDF", pdf("Data engineer at Acme"))).isEqualTo("Data engineer at Acme");
        assertThat(CvFile.read("cv.docx", word("""
                <w:document xmlns:w="w"><w:p><w:r><w:t>Data </w:t></w:r><w:r><w:t>engineer</w:t></w:r></w:p>
                <w:p><w:r><w:t>Été</w:t><w:tab/><w:t>2019</w:t></w:r></w:p></w:document>"""))).isEqualTo("Data engineer\nÉté 2019");
        assertThat(CvFile.read("cv.txt", "Été".getBytes(StandardCharsets.UTF_8))).isEqualTo("Été");
    }

    @Test
    void explainsUnreadableFiles() throws Exception {
        assertThatThrownBy(() -> CvFile.read("cv.png", new byte[1])).isInstanceOf(UserError.class).hasMessageContaining("PDF");
        assertThatThrownBy(() -> CvFile.read("cv.pdf", "no".getBytes())).isInstanceOf(UserError.class).hasMessageContaining("could not be read");
        assertThatThrownBy(() -> CvFile.read("cv.docx", "no".getBytes())).isInstanceOf(UserError.class).hasMessageContaining("could not be read");
        byte[] scan = pdf("");
        assertThatThrownBy(() -> CvFile.read("cv.pdf", scan)).isInstanceOf(UserError.class).hasMessageContaining("picture");
        byte[] trick = word("<!DOCTYPE d [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><p><t>&x;</t></p>");
        assertThatThrownBy(() -> CvFile.read("cv.docx", trick)).isInstanceOf(UserError.class);
    }

    @Test
    void takesAFileWithoutItsContactDetails() throws Exception {
        ok("PUT", "/api/profile", Map.of("name", "zoé martin"));
        var file = new MockMultipartFile("file", "cv.txt", "text/plain", CV.getBytes(StandardCharsets.UTF_8));
        var response = mvc.perform(MockMvcRequestBuilders.multipart("/api/cv-imports/file").file(file)
                .header("X-JustApply", "1")).andReturn().getResponse();
        String text = json.readTree(response.getContentAsString(StandardCharsets.UTF_8)).get("text").asString();
        assertThat(text).contains("[name]", "[email]", "09/2019 - 12/2022").doesNotContain("Zoé", "zoe@", "06 12", "514");
    }

    @Test
    void addsWhatThePersonChoseWithFactsToConfirm() throws Exception {
        ok("POST", "/api/experiences", Map.of("title", "Consultant", "organisation", "ACME"));
        long id = ok("POST", "/api/cv-imports", Map.of("text", CV)).get("id").asLong();
        assertThat(get("/api/cv-imports").get(0).asLong()).isEqualTo(id);
        var found = ok("POST", "/api/ai/read-cv/" + id + "/paste", Map.of("text", ANSWER)).get("found");
        assertThat(found.get(0).get("faithful").asBoolean()).isTrue();
        assertThat(found.get(0).get("duplicate").asString()).isEqualTo("Consultant");
        assertThat(found.get(0).get("end").asString()).as("not a date").isEmpty();
        assertThat(found.get(1).get("faithful").asBoolean()).as("honours is not in the CV").isFalse();
        assertThat(found.get(1).get("duplicate").isNull()).isTrue();

        assertThat(send("POST", "/api/cv-imports/" + id + "/add", "{\"experiences\": []}").getStatus()).isEqualTo(400);
        assertThat(send("POST", "/api/cv-imports/" + id + "/add",
                "{\"experiences\": [" + found.get(0) + "]}").getStatus()).isEqualTo(200);
        var library = get("/api/experiences");
        assertThat(library.size()).isEqualTo(2);
        var facts = get("/api/experiences/" + library.get(0).get("id").asLong()).get("facts");
        assertThat(facts.get(0).get("status").asString()).isEqualTo("proposed");
        assertThat(facts.get(0).get("grounded").asBoolean()).isTrue();
        assertThat(facts.get(1).get("grounded").asBoolean()).isFalse();
        assertThat(send("GET", "/api/cv-imports/" + id, null).getStatus()).as("the CV is not kept").isEqualTo(404);
    }
}
