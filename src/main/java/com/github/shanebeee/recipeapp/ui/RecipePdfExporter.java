package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.model.Recipe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Exports a recipe to a valid PDF using a minimal but correct PDF structure.
 *
 * Each page is rendered as a high-quality JPEG image via java.awt,
 * then assembled into a PDF using a carefully constructed PDF 1.4 container.
 *
 * Markdown supported:
 *   ## Heading   → large gold heading
 *   ### Heading  → smaller dark heading
 *   **bold**     → bold inline text
 *   - / * item   → bulleted list item
 *   1. 2. etc    → numbered list item
 */
public class RecipePdfExporter {

    private static final Logger log = LoggerFactory.getLogger(RecipePdfExporter.class);

    // A4 at 150 DPI
    private static final int DPI    = 150;
    private static final int PAGE_W = (int)(8.27  * DPI);  // 1240
    private static final int PAGE_H = (int)(11.69 * DPI);  // 1753
    private static final int MARGIN = (int)(0.75  * DPI);  // 112
    private static final int TEXT_W = PAGE_W - 2 * MARGIN;

    // Palette
    private static final Color BG      = new Color(0xF8, 0xF4, 0xEC);
    private static final Color C_TEXT  = new Color(0x1A, 0x1C, 0x28);
    private static final Color C_GOLD  = new Color(0x8B, 0x6A, 0x1A);
    private static final Color C_MUTED = new Color(0x5A, 0x58, 0x50);
    private static final Color C_LINE  = new Color(0xC8, 0xB8, 0x88);

    // Fonts
    private static final Font F_TITLE  = new Font("Georgia", Font.BOLD,   34);
    private static final Font F_H2     = new Font("Georgia", Font.BOLD,   22);
    private static final Font F_H3     = new Font("Georgia", Font.BOLD,   16);
    private static final Font F_BODY   = new Font("Georgia", Font.PLAIN,  15);
    private static final Font F_BOLD   = new Font("Georgia", Font.BOLD,   15);
    private static final Font F_ITALIC = new Font("Georgia", Font.ITALIC, 14);
    private static final Font F_SMALL  = new Font("Georgia", Font.PLAIN,  11);

    private RecipePdfExporter() {}

    // ─────────────────────────────────────────────────────────────────────────
    // Public API
    // ─────────────────────────────────────────────────────────────────────────

    public static void export(Recipe recipe, Path outputPath) throws IOException {
        String content = (recipe.hasAdjustment() && recipe.getAdjustedContent() != null)
                ? recipe.getAdjustedContent()
                : recipe.getFullContent();
        if (content == null || content.isBlank())
            throw new IOException("Recipe has no content to export.");

        List<BufferedImage> pages = renderPages(recipe, content);
        writeValidPdf(pages, outputPath);
        log.info("PDF exported to {}", outputPath);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Page rendering
    // ─────────────────────────────────────────────────────────────────────────

    private static List<BufferedImage> renderPages(Recipe recipe, String content) {
        List<DocLine> lines = buildDocLines(recipe, content);
        List<BufferedImage> pages = new ArrayList<>();

        BufferedImage page = blankPage();
        Graphics2D g = setup(page);
        int y = MARGIN;
        final int bottomLimit = PAGE_H - MARGIN;

        for (DocLine line : lines) {
            int h = line.measure(g);
            if (y + h > bottomLimit) {
                footer(g, recipe.getTitle(), pages.size() + 1);
                g.dispose();
                pages.add(page);
                page = blankPage();
                g = setup(page);
                y = MARGIN;
            }
            y = line.render(g, y);
        }
        footer(g, recipe.getTitle(), pages.size() + 1);
        g.dispose();
        pages.add(page);
        return pages;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Document model
    // ─────────────────────────────────────────────────────────────────────────

    private static List<DocLine> buildDocLines(Recipe recipe, String content) {
        List<DocLine> out = new ArrayList<>();

        out.add(new SpanLine(spans(recipe.getTitle(), F_TITLE, C_TEXT), 0, null, 10));
        if (notBlank(recipe.getDescription()))
            out.add(new SpanLine(spans(recipe.getDescription(), F_ITALIC, C_MUTED), 0, null, 4));
        if (notBlank(recipe.getMealComponents()))
            out.add(new SpanLine(spans("Meal: " + recipe.getMealComponents(), F_SMALL, C_GOLD), 0, null, 6));
        out.add(new HRule(14));
        out.add(new Gap(6));

        for (String raw : content.split("\n", -1)) {
            String s = raw.stripTrailing();
            if (s.isBlank()) {
                out.add(new Gap(6));
            } else if (s.startsWith("## ")) {
                out.add(new Gap(10));
                out.add(new SpanLine(spans(s.substring(3).strip(), F_H2, C_GOLD), 0, null, 2));
                out.add(new HRule(6));
            } else if (s.startsWith("### ")) {
                out.add(new Gap(6));
                out.add(new SpanLine(spans(s.substring(4).strip(), F_H3, C_TEXT), 0, null, 2));
            } else if (s.matches("^[-*]\\s+.+")) {
                out.add(new SpanLine(parseInline(s.replaceFirst("^[-*]\\s+", "")), 24, "• ", 2));
            } else if (s.matches("^\\d+\\.\\s+.+")) {
                String[] p = s.split("\\s+", 2);
                out.add(new SpanLine(parseInline(p.length > 1 ? p[1] : ""), 32, p[0] + " ", 2));
            } else {
                out.add(new SpanLine(parseInline(s), 0, null, 2));
            }
        }
        return out;
    }

    /** Parses **bold** markers into Span list. */
    private static List<Span> parseInline(String text) {
        List<Span> out = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            int bs = text.indexOf("**", i);
            if (bs < 0) { out.add(new Span(text.substring(i), F_BODY, C_TEXT)); break; }
            if (bs > i)   out.add(new Span(text.substring(i, bs), F_BODY, C_TEXT));
            int be = text.indexOf("**", bs + 2);
            if (be < 0) { out.add(new Span(text.substring(bs), F_BODY, C_TEXT)); break; }
            out.add(new Span(text.substring(bs + 2, be), F_BOLD, C_TEXT));
            i = be + 2;
        }
        return out.isEmpty() ? List.of(new Span(text, F_BODY, C_TEXT)) : out;
    }

    private static List<Span> spans(String text, Font font, Color color) {
        return List.of(new Span(text, font, color));
    }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }

    // ─────────────────────────────────────────────────────────────────────────
    // Line types
    // ─────────────────────────────────────────────────────────────────────────

    private interface DocLine {
        int measure(Graphics2D g);
        int render(Graphics2D g, int y);
    }

    private record Span(String text, Font font, Color color) {}

    private record Gap(int px) implements DocLine {
        public int measure(Graphics2D g) { return px; }
        public int render(Graphics2D g, int y) { return y + px; }
    }

    private record HRule(int pad) implements DocLine {
        public int measure(Graphics2D g) { return 8 + pad; }
        public int render(Graphics2D g, int y) {
            g.setColor(C_LINE);
            g.setStroke(new BasicStroke(1.2f));
            g.drawLine(MARGIN, y + 4, PAGE_W - MARGIN, y + 4);
            return y + 8 + pad;
        }
    }

    /** A line of mixed-font spans, word-wrapped to TEXT_W - indent. */
    private static class SpanLine implements DocLine {
        private final List<Span> spans;
        private final int indent;
        private final String prefix;  // null, "• ", "1. " etc
        private final int pad;

        SpanLine(List<Span> spans, int indent, String prefix, int pad) {
            this.spans = spans; this.indent = indent; this.prefix = prefix; this.pad = pad;
        }

        /** Split spans into display rows respecting the wrap width. */
        private List<List<Span>> wrap(Graphics2D g) {
            int maxW = TEXT_W - indent;
            List<List<Span>> rows = new ArrayList<>();
            List<Span>       row  = new ArrayList<>();
            int rowW = 0;

            for (Span span : spans) {
                String remaining = span.text();
                while (!remaining.isEmpty()) {
                    g.setFont(span.font());
                    FontMetrics fm = g.getFontMetrics();

                    // Find how many chars fit on this row
                    int fit = maxW - rowW;
                    if (fit <= 0 && !row.isEmpty()) {
                        rows.add(new ArrayList<>(row));
                        row.clear(); rowW = 0; fit = maxW;
                    }

                    // Word-boundary wrap
                    int end = remaining.length();
                    while (end > 0 && fm.stringWidth(remaining.substring(0, end)) > fit) {
                        // Step back to last space
                        int sp = remaining.lastIndexOf(' ', end - 1);
                        end = (sp > 0) ? sp : end - 1;
                    }
                    if (end == 0) end = remaining.length(); // single word too wide — just draw it

                    String chunk = remaining.substring(0, end);
                    remaining = end < remaining.length() ? remaining.substring(end).stripLeading() : "";

                    if (!chunk.isEmpty()) {
                        append(row, new Span(chunk, span.font(), span.color()));
                        rowW += fm.stringWidth(chunk + " ");
                    }

                    if (!remaining.isEmpty()) {
                        rows.add(new ArrayList<>(row));
                        row.clear(); rowW = 0;
                    }
                }
            }
            if (!row.isEmpty()) rows.add(row);
            if (rows.isEmpty()) rows.add(List.of(new Span("", F_BODY, C_TEXT)));
            return rows;
        }

        /** Append span, merging with the last if same font+color. */
        private static void append(List<Span> row, Span s) {
            if (!row.isEmpty()) {
                Span last = row.getLast();
                if (last.font().equals(s.font()) && last.color().equals(s.color())) {
                    row.set(row.size() - 1, new Span(last.text() + " " + s.text(), s.font(), s.color()));
                    return;
                }
            }
            row.add(s);
        }

        private int rowHeight(Graphics2D g) {
            int h = 0;
            for (Span s : spans) { g.setFont(s.font()); h = Math.max(h, g.getFontMetrics().getHeight()); }
            return h + 2;
        }

        @Override public int measure(Graphics2D g) { return wrap(g).size() * rowHeight(g) + pad; }

        @Override public int render(Graphics2D g, int y) {
            List<List<Span>> rows = wrap(g);
            int rh = rowHeight(g);
            boolean first = true;

            for (List<Span> row : rows) {
                int asc = 0;
                for (Span s : row) { g.setFont(s.font()); asc = Math.max(asc, g.getFontMetrics().getAscent()); }

                if (first && prefix != null) {
                    g.setFont(F_BOLD); g.setColor(C_GOLD);
                    g.drawString(prefix, MARGIN, y + asc);
                    first = false;
                }

                int x = MARGIN + indent;
                for (Span s : row) {
                    g.setFont(s.font()); g.setColor(s.color());
                    g.drawString(s.text(), x, y + asc);
                    x += g.getFontMetrics().stringWidth(s.text() + " ");
                }
                y += rh;
            }
            return y + pad;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PDF writer  — valid PDF 1.4, one JPEG image per page
    // ─────────────────────────────────────────────────────────────────────────

    private static void writeValidPdf(List<BufferedImage> pages, Path out) throws IOException {
        // 1. Encode every page as JPEG
        List<byte[]> jpegs = new ArrayList<>();
        for (BufferedImage img : pages) {
            var bos = new ByteArrayOutputStream();
            ImageIO.write(img, "jpeg", bos);
            jpegs.add(bos.toByteArray());
        }

        // 2. Build PDF byte stream
        var pdf = new ByteArrayOutputStream();
        List<Integer> xref = new ArrayList<>(); // byte offsets of each object

        // Header
        pdfWrite(pdf, "%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n"); // binary comment signals binary content

        int n = jpegs.size();
        // Object numbering:
        //   1       = Catalog
        //   2       = Pages
        //   3+3i    = Page i
        //   3+3i+1  = Image XObject i
        //   3+3i+2  = Content Stream i

        // Obj 1: Catalog
        xref.add(pdf.size());
        pdfObj(pdf, 1, "<< /Type /Catalog /Pages 2 0 R >>");

        // Obj 2: Pages
        var kids = new StringBuilder("[ ");
        for (int i = 0; i < n; i++) kids.append(3 + 3 * i).append(" 0 R ");
        kids.append("]");
        xref.add(pdf.size());
        pdfObj(pdf, 2, "<< /Type /Pages /Kids " + kids + " /Count " + n + " >>");

        for (int i = 0; i < n; i++) {
            int pgObj  = 3 + 3 * i;
            int imgObj = 4 + 3 * i;
            int csObj  = 5 + 3 * i;
            byte[] jpeg = jpegs.get(i);

            // Content stream: paint the image scaled to fill the page
            byte[] cs = ("q " + PAGE_W + " 0 0 " + PAGE_H + " 0 0 cm /Img" + i + " Do Q\n")
                    .getBytes(StandardCharsets.US_ASCII);

            // Page object
            xref.add(pdf.size());
            pdfObj(pdf, pgObj,
                    "<< /Type /Page /Parent 2 0 R"
                    + " /MediaBox [ 0 0 " + PAGE_W + " " + PAGE_H + " ]"
                    + " /Contents " + csObj + " 0 R"
                    + " /Resources << /XObject << /Img" + i + " " + imgObj + " 0 R >> >> >>");

            // Image XObject
            xref.add(pdf.size());
            pdfWrite(pdf, imgObj + " 0 obj\n");
            pdfWrite(pdf, "<< /Type /XObject /Subtype /Image"
                    + " /Width " + PAGE_W
                    + " /Height " + PAGE_H
                    + " /ColorSpace /DeviceRGB"
                    + " /BitsPerComponent 8"
                    + " /Filter /DCTDecode"
                    + " /Length " + jpeg.length
                    + " >>\nstream\n");
            pdf.write(jpeg);
            pdfWrite(pdf, "\nendstream\nendobj\n");

            // Content stream
            xref.add(pdf.size());
            pdfWrite(pdf, csObj + " 0 obj\n");
            pdfWrite(pdf, "<< /Length " + cs.length + " >>\nstream\n");
            pdf.write(cs);
            pdfWrite(pdf, "\nendstream\nendobj\n");
        }

        // xref table — must have exactly (2 + n*3) entries after the free entry
        int startxref = pdf.size();
        int totalObjs = 2 + n * 3 + 1; // free entry + catalog + pages + 3 per page
        pdfWrite(pdf, "xref\n0 " + totalObjs + "\n");
        pdfWrite(pdf, "0000000000 65535 f \n"); // entry 0: free
        for (int off : xref) {
            pdfWrite(pdf, String.format("%010d 00000 n \n", off));
        }
        pdfWrite(pdf, "trailer\n<< /Size " + totalObjs + " /Root 1 0 R >>\n");
        pdfWrite(pdf, "startxref\n" + startxref + "\n%%EOF\n");

        try (var fos = new FileOutputStream(out.toFile())) {
            pdf.writeTo(fos);
        }
    }

    private static void pdfObj(ByteArrayOutputStream pdf, int num, String dict) throws IOException {
        pdfWrite(pdf, num + " 0 obj\n" + dict + "\nendobj\n");
    }

    private static void pdfWrite(ByteArrayOutputStream pdf, String s) throws IOException {
        pdf.write(s.getBytes(StandardCharsets.US_ASCII));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Graphics helpers
    // ─────────────────────────────────────────────────────────────────────────

    private static BufferedImage blankPage() {
        var img = new BufferedImage(PAGE_W, PAGE_H, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(BG);
        g.fillRect(0, 0, PAGE_W, PAGE_H);
        g.dispose();
        return img;
    }

    private static Graphics2D setup(BufferedImage img) {
        var g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,         RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    private static void footer(Graphics2D g, String title, int pageNum) {
        String text = "RecipeApp  •  " + title + "  •  Page " + pageNum;
        g.setFont(F_SMALL);
        g.setColor(C_MUTED);
        FontMetrics fm = g.getFontMetrics();
        int fx = (PAGE_W - fm.stringWidth(text)) / 2;
        int fy = PAGE_H - MARGIN / 3;
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(0.8f));
        g.drawLine(MARGIN, fy - fm.getHeight() - 4, PAGE_W - MARGIN, fy - fm.getHeight() - 4);
        g.setColor(C_MUTED);
        g.drawString(text, fx, fy);
    }
}
