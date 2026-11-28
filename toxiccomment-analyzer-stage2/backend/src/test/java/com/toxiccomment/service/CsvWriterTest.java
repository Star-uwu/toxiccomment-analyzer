package com.toxiccomment.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvWriterTest {
    @Test
    void text_escapesSpecialCharacters() {
        assertThat(CsvWriter.text("plain")).isEqualTo("plain");
        assertThat(CsvWriter.text("a,b")).isEqualTo("\"a,b\"");
        assertThat(CsvWriter.text("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(CsvWriter.text("line1\nline2")).isEqualTo("\"line1\nline2\"");
        assertThat(CsvWriter.text(null)).isEmpty();
    }

    @Test
    void text_neutralizesFormulaInjection() {
        assertThat(CsvWriter.text("=HYPERLINK(\"http://evil\")")).startsWith("\"'=");
        assertThat(CsvWriter.text("+1")).isEqualTo("'+1");
        assertThat(CsvWriter.text("@cmd")).isEqualTo("'@cmd");
    }

    @Test
    void output_startsWithUtf8Bom_andUsesCrlf() {
        CsvWriter w = new CsvWriter();
        w.row(List.of("a", "b"));
        byte[] bytes = w.toBytes();
        assertThat(bytes[0]).isEqualTo((byte) 0xEF);
        assertThat(bytes[1]).isEqualTo((byte) 0xBB);
        assertThat(bytes[2]).isEqualTo((byte) 0xBF);
        assertThat(new String(bytes, StandardCharsets.UTF_8)).endsWith("a,b\r\n");
    }
}
