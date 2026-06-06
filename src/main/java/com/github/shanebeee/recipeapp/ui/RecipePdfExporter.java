package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.model.Recipe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates a clean, iPad-friendly PDF for a recipe using pure Java.
 * No third-party dependencies — uses java.awt for rendering and a
 * hand-written minimal PDF container.
 *
 * Markdown rendering:
 *   ## Heading   → gold H2
 *   ### Heading  → dark H3
 *   **bold**     → bold inline (rendered as separate text runs)
 *   - / * bullet → bulleted line with indent
 *   1. 2. etc    → numbered line with indent
 */
public class RecipePdfExporter {

    private static final Logger log = LoggerFactory.getLogger(RecipePdfExporter.class);

    // A4 at 150 DPI
    private static final int DPI     = 150;
    private static final int PAGE_W  = (int) (8.27  * DPI);   // 1240 px
    private static final int PAGE_H  = (int) (11.69 * DPI);   // 1754 px
    private static final int MARGIN  = (int) (0.75  * DPI);   // 112 px
    private static final int TEXT_W  = PAGE_W - 2 * MARGIN;

    // Palette — warm cream page, dark navy text, gold accents
    private static final Color BG      = new Color(0xF8, 0xF4, 0xEC);
    private static final Color C_TEXT  = new Color(0x1A, 0x1C, 0x28);
    private static final Color C_GOLD  = new Color(0x8B, 0x6A, 0x1A);
    private static final Color C_MUTED = new Color(0x5A, 0x58, 0x50);
    private static final Color C_LINE  = new Color(0xC8, 0xB8, 0x88);

    // Fonts
    private static final Font F_TITLE  = new Font("Georgia", Font.BOLD,   36);
    private static final Font F_H2     = new Font("Georgia", Font.BOLD,   22);
    private static final Font F_H3     = new Font("Georgia", Font.BOLD,   16);
    private static final Font F_BODY   = new Font("Georgia", Font.PLAIN,  15);
    private static final Font F_BOLD   = new Font("Georgia", Font.BOLD,   15);
    private static final Font F_ITALIC = new Font("Georgia", Font.ITALIC, 14);
    private static final Font F_SMALL  = new Font("Georgia", Font.PLAIN,  12);

    private RecipePdfExporter() {}

    public static void export(Recipe recipe, Path outputPath) throws IOException {
        String content = (recipe.hasAdjustment() && recipe.getAdjustedContent() != null)
                ? recipe.getAdjustedContent()
                : recipe.getFullContent();
        if (content == null || content.isBlank())
            throw new IOException("Recipe has no content to export.");

        List<BufferedImage> pages = render(recipe, content);
        writePdf(pages, outputPath);
    }

    // =========================================================================
    // Rendering
    // =========================================================================

    private static List<BufferedImage> render(Recipe recipe, String content) {
        List<Line> lines = buildLines(recipe, content);
        List<BufferedImage> pages = new ArrayList<>();

        BufferedImage page = newPage();
        Graphics2D g = g2d(page);
        int y = MARGIN;
        int footerY = PAGE_H - MARGIN / 2;

        for (Line line : lines) {
            int h = line.height(g);
            if (y + h > footerY - 20) {
                drawFooter(g, recipe.getTitle(), pages.size() + 1);
                g.dispose();
                pages.add(page);
                page = newPage();
                g = g2d(page);
                y = MARGIN;
            }
            y = line.draw(g, y);
        }

        drawFooter(g, recipe.getTitle(), pages.size() + 1);
        g.dispose();
        pages.add(page);
        return pages;
    }

    // =========================================================================
    // Line builder — parses markdown into Line objects
    // =========================================================================

    private static List<Line> buildLines(Recipe recipe, String content) {
        List<Line> out = new ArrayList<>();

        // Title block
        out.add(new RichLine(List.of(new Span(recipe.getTitle(), F_TITLE, C_TEXT)), 0, null, 8));
        if (recipe.getDescription() != null && !recipe.getDescription().isBlank())
            out.add(new RichLine(List.of(new Span(recipe.getDescription(), F_ITALIC, C_MUTED)), 0, null, 4));
        if (recipe.getMealComponents() != null && !recipe.getMealComponents().isBlank())
            out.add(new RichLine(List.of(new Span("Meal: " + recipe.getMealComponents(), F_SMALL, C_GOLD)), 0, null, 4));

        out.add(new DividerLine(16));
        out.add(new Spacer(8));

        for (String raw : content.split("\n", -1)) {
            String l = raw.stripTrailing();

            if (l.isBlank()) {
                out.add(new Spacer(6));
            } else if (l.startsWith("## ")) {
                out.add(new Spacer(10));
                out.add(new RichLine(List.of(new Span(l.substring(3).strip(), F_H2, C_GOLD)), 0, null, 2));
                out.add(new DividerLine(6));
            } else if (l.startsWith("### ")) {
                out.add(new Spacer(6));
                out.add(new RichLine(List.of(new Span(l.substring(4).strip(), F_H3, C_TEXT)), 0, null, 2));
            } else if (l.matches("^[-*]\\s+.+")) {
                String text = l.replaceFirst("^[-*]\\s+", "");
                out.add(new RichLine(parseInline(text), 24, "• ", 2));
            } else if (l.matches("^\\d+\\.\\s+.+")) {
                String[] parts = l.split("\\s+", 2);
                String num  = parts[0];
                String text = parts.length > 1 ? parts[1] : "";
                out.add(new RichLine(parseInline(text), 28, num + " ", 2));
            } else {
                out.add(new RichLine(parseInline(l), 0, null, 2));
            }
        }

        return out;
    }

    /**
     * Parses a line of text that may contain **bold** markers into a list of Spans.
     * e.g. "**Rice Cooker:** Use it to save time" →
     *   [Span("Rice Cooker:", BOLD), Span(" Use it to save time", BODY)]
     */
    private static List<Span> parseInline(String text) {
        List<Span> spans = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            int boldStart = text.indexOf("**", i);
            if (boldStart == -1) {
                // Rest of line is plain
                if (i < text.length()) spans.add(new Span(text.substring(i), F_BODY, C_TEXT));
                break;
            }
            // Plain text before the **
            if (boldStart > i) spans.add(new Span(text.substring(i, boldStart), F_BODY, C_TEXT));
            // Find closing **
            int boldEnd = text.indexOf("**", boldStart + 2);
            if (boldEnd == -1) {
                // No closing ** — treat rest as plain
                spans.add(new Span(text.substring(boldStart), F_BODY, C_TEXT));
                break;
            }
            spans.add(new Span(text.substring(boldStart + 2, boldEnd), F_BOLD, C_TEXT));
            i = boldEnd + 2;
        }
        return spans.isEmpty() ? List.of(new Span(text, F_BODY, C_TEXT)) : spans;
    }

    // =========================================================================
    // Line types
    // =========================================================================

    private interface Line {
        int height(Graphics2D g);
        int draw(Graphics2D g, int y);
    }

    /** A span of text with a specific font and colour. */
    private record Span(String text, Font font, Color color) {}

    /**
     * A wrapped rich-text line supporting mixed bold/plain spans.
     * prefix (e.g. "•" or "1.") is drawn in gold at (MARGIN, y).
     */
    private static class RichLine implements Line {
        private final List<Span> spans;
        private final int indent;       // left indent for wrapped text
        private final String prefix;    // drawn at MARGIN before the indent
        private final int bottomPad;

        RichLine(List<Span> spans, int indent, String prefix, int bottomPad) {
            this.spans     = spans;
            this.indent    = indent;
            this.prefix    = prefix;
            this.bottomPad = bottomPad;
        }

        private List<List<Span>> wrap(Graphics2D g) {
            // We need to word-wrap the spans across lines respecting TEXT_W - indent
            int maxW = TEXT_W - indent;
            List<List<Span>> lines = new ArrayList<>();
            List<Span> current = new ArrayList<>();
            int currentW = 0;

            for (Span span : spans) {
                String[] words = span.text().split("(?<=\\s)|(?=\\s)", -1);
                for (String word : words) {
                    g.setFont(span.font());
                    int ww = g.getFontMetrics().stringWidth(word);
                    if (currentW + ww > maxW && !current.isEmpty() && !word.isBlank()) {
                        lines.add(new ArrayList<>(current));
                        current.clear();
                        currentW = 0;
                    }
                    if (!word.isBlank() || !current.isEmpty()) {
                        // Merge with last span if same font+color
                        if (!current.isEmpty()) {
                            Span last = current.getLast();
                            if (last.font().equals(span.font()) && last.color().equals(span.color())) {
                                current.set(current.size() - 1, new Span(last.text() + word, span.font(), span.color()));
                            } else {
                                current.add(new Span(word, span.font(), span.color()));
                            }
                        } else {
                            current.add(new Span(word, span.font(), span.color()));
                        }
                        currentW += ww;
                    }
                }
            }
            if (!current.isEmpty()) lines.add(current);
            if (lines.isEmpty()) lines.add(List.of(new Span("", F_BODY, C_TEXT)));
            return lines;
        }

        private int lineHeight(Graphics2D g) {
            int h = 0;
            for (Span s : spans) {
                g.setFont(s.font());
                h = Math.max(h, g.getFontMetrics().getHeight());
            }
            return h + 2;
        }

        @Override
        public int height(Graphics2D g) {
            int lh = lineHeight(g);
            return wrap(g).size() * lh + bottomPad;
        }

        @Override
        public int draw(Graphics2D g, int y) {
            List<List<Span>> wrappedLines = wrap(g);
            int lh = lineHeight(g);
            boolean firstLine = true;

            for (List<Span> line : wrappedLines) {
                // Ascent from the dominant font
                int ascent = 0;
                for (Span s : line) { g.setFont(s.font()); ascent = Math.max(ascent, g.getFontMetrics().getAscent()); }

                // Draw prefix on first line
                if (firstLine && prefix != null) {
                    g.setFont(F_BOLD);
                    g.setColor(C_GOLD);
                    g.drawString(prefix, MARGIN, y + ascent);
                    firstLine = false;
                }

                int x = MARGIN + indent;
                for (Span s : line) {
                    g.setFont(s.font());
                    g.setColor(s.color());
                    g.drawString(s.text(), x, y + ascent);
                    x += g.getFontMetrics().stringWidth(s.text());
                }
                y += lh;
            }
            return y + bottomPad;
        }
    }

    private record Spacer(int px) implements Line {
        public int height(Graphics2D g) { return px; }
        public int draw(Graphics2D g, int y) { return y + px; }
    }

    private record DividerLine(int bottomPad) implements Line {
        public int height(Graphics2D g) { return 10 + bottomPad; }
        public int draw(Graphics2D g, int y) {
            g.setColor(C_LINE);
            g.drawLine(MARGIN, y + 5, PAGE_W - MARGIN, y + 5);
            return y + 10 + bottomPad;
        }
    }

    // =========================================================================
    // PDF file writing
    // =========================================================================

    private static void writePdf(List<BufferedImage> pages, Path outputPath) throws IOException {
        List<byte[]> jpegs = new ArrayList<>();
        for (BufferedImage p : pages) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            ImageIO.write(p, "jpeg", b);
            jpegs.add(b.toByteArray());
        }
        try (OutputStream out = new FileOutputStream(outputPath.toFile())) {
            writePdfStream(jpegs, out);
        }
    }

    private static void writePdfStream(List<byte[]> jpegs, OutputStream out) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        List<Long> offsets = new ArrayList<>();
        int n = jpegs.size();

        write(buf, "%PDF-1.4\n");

        // Obj 1: Catalog
        offsets.add((long) buf.size());
        write(buf, "1 0 obj\n<</Type/Catalog/Pages 2 0 R>>\nendobj\n");

        // Obj 2: Pages
        offsets.add((long) buf.size());
        StringBuilder kids = new StringBuilder("[");
        for (int i = 0; i < n; i++) kids.append(3 + i * 3).append(" 0 R ");
        kids.append("]");
        write(buf, "2 0 obj\n<</Type/Pages/Kids " + kids + "/Count " + n + ">>\nendobj\n");

        // Per-page objects: Page, XObject, ContentStream
        for (int i = 0; i < n; i++) {
            byte[] jpeg = jpegs.get(i);
            int pgObj  = 3 + i * 3;
            int imgObj = 4 + i * 3;
            int csObj  = 5 + i * 3;

            String cs = "q\n" + PAGE_W + " 0 0 " + PAGE_H + " 0 0 cm\n/Im" + i + " Do\nQ\n";
            byte[] csBytes = cs.getBytes();

            offsets.add((long) buf.size());
            write(buf, pgObj + " 0 obj\n<</Type/Page/Parent 2 0 R"
                    + "/MediaBox[0 0 " + PAGE_W + " " + PAGE_H + "]"
                    + "/Contents " + csObj + " 0 R"
                    + "/Resources<</XObject<</ Im" + i + " " + imgObj + " 0 R>>>>>>\nendobj\n");

            offsets.add((long) buf.size());
            write(buf, imgObj + " 0 obj\n<</Type/XObject/Subtype/Image"
                    + "/Width " + PAGE_W + "/Height " + PAGE_H
                    + "/ColorSpace/DeviceRGB/BitsPerComponent 8"
                    + "/Filter/DCTDecode/Length " + jpeg.length + ">>\nstream\n");
            buf.write(jpeg);
            write(buf, "\nendstream\nendobj\n");

            offsets.add((long) buf.size());
            write(buf, csObj + " 0 obj\n<</Length " + csBytes.length + ">>\nstream\n");
            buf.write(csBytes);
            write(buf, "\nendstream\nendobj\n");
        }

        // xref
        long xrefPos = buf.size();
        int total = 2 + n * 3 + 1;
        write(buf, "xref\n0 " + total + "\n0000000000 65535 f \n");
        for (long off : offsets) write(buf, String.format("%010d 00000 n \n", off));
        write(buf, "trailer\n<</Size " + total + "/Root 1 0 R>>\nstartxref\n" + xrefPos + "\n%%EOF\n");

        out.write(buf.toByteArray());
    }

    private static void write(ByteArrayOutputStream b, String s) throws IOException {
        b.write(s.getBytes());
    }

    // =========================================================================
    // Graphics helpers
    // =========================================================================

    private static BufferedImage newPage() {
        BufferedImage img = new BufferedImage(PAGE_W, PAGE_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(BG);
        g.fillRect(0, 0, PAGE_W, PAGE_H);
        g.dispose();
        return img;
    }

    private static Graphics2D g2d(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,         RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    private static void drawFooter(Graphics2D g, String title, int page) {
        g.setFont(F_SMALL);
        g.setColor(C_MUTED);
        String text = "RecipeApp  •  " + title + "  •  Page " + page;
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (PAGE_W - fm.stringWidth(text)) / 2, PAGE_H - MARGIN / 2);
        g.setColor(C_LINE);
        g.drawLine(MARGIN, PAGE_H - MARGIN / 2 - fm.getHeight() - 4,
                PAGE_W - MARGIN, PAGE_H - MARGIN / 2 - fm.getHeight() - 4);
    }
}
