package co.vimagox.cimiento.site;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.ext.heading.anchor.HeadingAnchorExtension;
import org.commonmark.node.Code;
import org.commonmark.node.Heading;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

/**
 * Writes the site, served at vimagox.dev/cimiento/ (every link is relative, so anywhere):
 *
 * <ul>
 * <li>{@code index.html}: {@code site/index.html} in {@code site/template.html}.</li>
 * <li>{@code docs/<name>.html}: each Markdown file {@code site/docs.txt} lists, by its path in the repository, with
 * the pages' navigation beside it. A link to a listed file goes to its page; to any other file, to GitHub.</li>
 * <li>{@code assets/}: {@code site.css}, the fonts and the brand's SVG files.</li>
 * </ul>
 *
 * <p>A page's status is a paragraph of its own after the title, {@code Status: works}, {@code next}, {@code planned}
 * or {@code idea}, with an optional note after a full stop; it shows as a label on the page and in the navigation.
 */
public final class SiteBuilder {

    static final String URL = "https://vimagox.dev/cimiento/";
    static final String REPO = "https://github.com/vimagox/cimiento";
    static final String NAME = "Cimiento";
    static final String DESCRIPTION = "Cimiento is the opinionated starting point for JavaFX apps: a template and a "
            + "command line for an app with its settings, splash screen, translations and installers.";
    static final List<String> STATUSES = Arrays.asList("works", "next", "planned", "idea");
    private static final Pattern STATUS = Pattern.compile("Status: (\\w+)\\.?\\s*(.*)", Pattern.DOTALL);
    private static final Pattern LINK = Pattern.compile("(href|src)=\"([^\"]*)\"");
    private static final Pattern ID = Pattern.compile("id=\"([^\"]+)\"");

    /** A page: its file in the repository, its name on the site, its title, section and status. */
    static final class Doc {
        final String file;
        final String page;
        final String section;
        String title;
        String status;
        String note;

        Doc(String file, String section) {
            this.file = file;
            String name = file.substring(file.lastIndexOf('/') + 1);
            this.page = name.substring(0, name.length() - 3).toLowerCase(Locale.ROOT) + ".html";
            this.section = section;
        }
    }

    private final Path root;
    private final Path out;
    private final Parser parser;
    private final HtmlRenderer renderer;

    SiteBuilder(Path root, Path out) {
        this.root = root;
        this.out = out;
        List<Extension> extensions = Arrays.asList(TablesExtension.create(), HeadingAnchorExtension.create());
        parser = Parser.builder().extensions(extensions).build();
        renderer = HtmlRenderer.builder().extensions(extensions).build();
    }

    /** {@code SiteBuilder <repository> <out>} */
    public static void main(String[] args) throws IOException {
        if (args.length != 2) throw new IllegalArgumentException("SiteBuilder <repository> <out>");
        Path out = Paths.get(args[1]);
        new SiteBuilder(Paths.get(args[0]), out).build();
        System.out.println("Wrote " + out.toAbsolutePath().resolve("index.html"));
    }

    void build() throws IOException {
        Path site = root.resolve("site");
        delete(out);
        copy(site.resolve("site.css"), out.resolve("assets/site.css"));
        for (Path f : list(site.resolve("assets/fonts"), "*")) copy(f, out.resolve("assets/fonts").resolve(f.getFileName().toString()));
        for (Path f : list(root.resolve("brand"), "*.svg")) copy(f, out.resolve("assets").resolve(f.getFileName().toString()));

        List<Doc> docs = docs();
        String template = read(site.resolve("template.html"));
        write(out.resolve("index.html"), page(template, "", NAME + " · The foundation for your JavaFX app", DESCRIPTION,
                true, read(site.resolve("index.html")), ""));

        for (int i = 0; i < docs.size(); i++) {
            Doc d = docs.get(i);
            Node document = parser.parse(read(root.resolve(d.file)));
            Node statusLine = statusParagraph(document);
            String note = statusLine == null ? "" : noteHtml(renderer.render(statusLine));
            if (statusLine != null) statusLine.unlink();
            String html = links(renderer.render(document), d, docs);
            if (d.status != null) {
                int end = html.indexOf("</h1>");
                String label = "<p class=\"status\">" + badge(d.status)
                        + (note.isEmpty() ? "" : " " + note) + "</p>\n";
                html = end < 0 ? label + html : html.substring(0, end + 6) + label + html.substring(end + 6);
            }
            StringBuilder b = new StringBuilder("<div class=\"docs\">\n<nav class=\"docs-nav\" aria-label=\"Pages\">\n")
                    .append(nav(docs, d)).append("</nav>\n<article class=\"doc\">\n").append(html)
                    .append("<nav class=\"pager\" aria-label=\"Next and previous\">");
            if (i > 0) b.append(pager("prev", "Previous", docs.get(i - 1)));
            if (i + 1 < docs.size()) b.append(pager("next", "Next", docs.get(i + 1)));
            b.append("</nav>\n<p class=\"edit\"><a href=\"").append(REPO).append("/blob/main/").append(d.file)
                    .append("\">Edit this page on GitHub</a></p>\n</article>\n");
            String toc = toc(document);
            b.append("<aside class=\"toc\">").append(toc.isEmpty() ? "" : "<p>On this page</p>\n<ul>\n" + toc + "</ul>")
                    .append("</aside>\n</div>\n");
            write(out.resolve("docs").resolve(d.page),
                    page(template, "../", d.title + " · " + NAME, summary(document), false, b.toString(), "docs/" + d.page));
        }
        write(out.resolve("docs/index.html"), redirect(docs.get(0).page));
    }

    /** {@code site/docs.txt}: a section's name on a line of its own, then its pages' paths, one a line. */
    List<Doc> docs() throws IOException {
        List<Doc> docs = new ArrayList<Doc>();
        Set<String> pages = new HashSet<String>();
        String section = "";
        for (String line : Files.readAllLines(root.resolve("site/docs.txt"), StandardCharsets.UTF_8)) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (!line.endsWith(".md")) {
                section = line;
                continue;
            }
            if (!Files.isRegularFile(root.resolve(line))) throw new IOException("docs.txt lists " + line + ", which is not there");
            Doc d = new Doc(line, section);
            if (!pages.add(d.page)) throw new IOException("docs.txt lists two files that would both be " + d.page);
            Node document = parser.parse(read(root.resolve(line)));
            d.title = title(document, line);
            Node status = statusParagraph(document);
            if (status != null) {
                Matcher m = STATUS.matcher(text(status).trim());
                if (!m.matches() || !STATUSES.contains(m.group(1))) {
                    throw new IOException(line + ": a status is one of " + STATUSES + ": " + text(status));
                }
                d.status = m.group(1);
                d.note = m.group(2).replaceAll("\\s+", " ").trim();
            }
            docs.add(d);
        }
        if (docs.isEmpty()) throw new IOException("docs.txt lists no pages");
        return docs;
    }

    /** The paragraph right after the title when it starts with "Status:". */
    private static Node statusParagraph(Node document) {
        Node first = document.getFirstChild();
        if (!(first instanceof Heading) || ((Heading) first).getLevel() != 1) return null;
        Node next = first.getNext();
        if (next instanceof Paragraph && text(next).startsWith("Status:")) return next;
        return null;
    }

    /** The note of a rendered status paragraph, its code and links kept: what follows "Status: word." */
    static String noteHtml(String paragraph) {
        String inner = paragraph.trim().replaceFirst("^<p>", "").replaceFirst("</p>$", "");
        return inner.replaceFirst("^Status: \\w+\\.?\\s*", "").trim();
    }

    static String badge(String status) {
        return "<span class=\"badge " + status + "\">" + Character.toUpperCase(status.charAt(0)) + status.substring(1) + "</span>";
    }

    private static String nav(List<Doc> docs, Doc current) {
        StringBuilder b = new StringBuilder();
        String section = null;
        for (Doc d : docs) {
            if (!d.section.equals(section)) {
                if (section != null) b.append("</ul>\n");
                if (!d.section.isEmpty()) b.append("<p>").append(h(d.section)).append("</p>\n");
                b.append("<ul>\n");
                section = d.section;
            }
            b.append("<li><a href=\"").append(d.page).append('"').append(d == current ? " aria-current=\"page\"" : "")
                    .append('>').append(h(d.title));
            // a page that describes what is not built yet says so in the navigation too
            if (d.status != null && !d.status.equals("works")) b.append(' ').append(badge(d.status));
            b.append("</a></li>\n");
        }
        return b.append("</ul>\n").toString();
    }

    private static String pager(String kind, String word, Doc d) {
        return "<a class=\"" + kind + "\" href=\"" + d.page + "\"><span>" + word + "</span>" + h(d.title) + "</a>";
    }

    /** Links to listed files go to their pages; links to the repository's other files go to GitHub. */
    static String links(String html, Doc from, List<Doc> docs) {
        Matcher m = LINK.matcher(html);
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            String url = m.group(2);
            String to = url;
            if (!url.isEmpty() && !url.startsWith("#") && !url.startsWith("/") && !url.matches("[a-zA-Z][a-zA-Z0-9+.-]*:.*")) {
                int hash = url.indexOf('#');
                String path = hash < 0 ? url : url.substring(0, hash);
                String anchor = hash < 0 ? "" : url.substring(hash);
                String dir = from.file.contains("/") ? from.file.substring(0, from.file.lastIndexOf('/') + 1) : "";
                String file = Paths.get(dir + path).normalize().toString().replace('\\', '/');
                to = null;
                for (Doc d : docs) {
                    if (d.file.equals(file)) to = d.page + anchor;
                }
                if (to == null) {
                    boolean folder = path.endsWith("/") || !file.substring(file.lastIndexOf('/') + 1).contains(".");
                    to = REPO + (folder ? "/tree/main/" : "/blob/main/") + file + anchor;
                }
            }
            m.appendReplacement(b, Matcher.quoteReplacement(m.group(1) + "=\"" + to + "\""));
        }
        m.appendTail(b);
        return b.toString();
    }

    /** The page's second-level headings, as links. */
    private String toc(Node document) {
        StringBuilder b = new StringBuilder();
        for (Node n = document.getFirstChild(); n != null; n = n.getNext()) {
            if (n instanceof Heading && ((Heading) n).getLevel() == 2) {
                Matcher id = ID.matcher(renderer.render(n));
                if (id.find()) b.append("<li><a href=\"#").append(id.group(1)).append("\">").append(h(text(n))).append("</a></li>\n");
            }
        }
        return b.toString();
    }

    private static String title(Node document, String fallback) {
        for (Node n = document.getFirstChild(); n != null; n = n.getNext()) {
            if (n instanceof Heading && ((Heading) n).getLevel() == 1) return text(n);
        }
        return fallback;
    }

    /** The page's first paragraph, as its description. */
    private static String summary(Node document) {
        for (Node n = document.getFirstChild(); n != null; n = n.getNext()) {
            if (n instanceof Paragraph) {
                String t = text(n).replaceAll("\\s+", " ").trim();
                return t.length() > 200 ? t.substring(0, t.lastIndexOf(' ', 197)) + "…" : t;
            }
        }
        return DESCRIPTION;
    }

    static String text(Node n) {
        StringBuilder b = new StringBuilder();
        collect(n, b);
        return b.toString();
    }

    private static void collect(Node n, StringBuilder b) {
        if (n instanceof Text) b.append(((Text) n).getLiteral());
        else if (n instanceof Code) b.append(((Code) n).getLiteral());
        else if (n instanceof SoftLineBreak) b.append(' ');
        for (Node c = n.getFirstChild(); c != null; c = c.getNext()) collect(c, b);
    }

    static String page(String template, String root, String title, String description, boolean home, String content, String path) {
        return template
                .replace("{{root}}", root)
                .replace("{{title}}", h(title))
                .replace("{{description}}", h(description))
                .replace("{{url}}", URL + path)
                .replace("{{home-current}}", home ? " aria-current=\"page\"" : "")
                .replace("{{docs-current}}", home ? "" : " aria-current=\"page\"")
                .replace("{{content}}", content.replace("{{root}}", root));
    }

    private static String redirect(String to) {
        return "<!DOCTYPE html>\n<html lang=\"en\"><head><meta charset=\"utf-8\"><title>" + NAME + "</title>"
                + "<meta http-equiv=\"refresh\" content=\"0; url=" + to + "\"><link rel=\"canonical\" href=\"" + to + "\"></head>"
                + "<body><a href=\"" + to + "\">" + NAME + "</a></body></html>\n";
    }

    static String h(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static List<Path> list(Path dir, String glob) throws IOException {
        List<Path> files = new ArrayList<Path>();
        if (!Files.isDirectory(dir)) return files;
        try (DirectoryStream<Path> s = Files.newDirectoryStream(dir, glob)) {
            for (Path p : s) {
                if (Files.isRegularFile(p)) files.add(p);
            }
        }
        Collections.sort(files);
        return files;
    }

    private static String read(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }

    private static void write(Path p, String s) throws IOException {
        Files.createDirectories(p.toAbsolutePath().getParent());
        Files.write(p, s.getBytes(StandardCharsets.UTF_8));
    }

    private static void copy(Path from, Path to) throws IOException {
        Files.createDirectories(to.toAbsolutePath().getParent());
        Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void delete(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        List<Path> paths = new ArrayList<Path>();
        collectFiles(dir, paths);
        for (int i = paths.size() - 1; i >= 0; i--) Files.delete(paths.get(i));
    }

    private static void collectFiles(Path p, List<Path> into) throws IOException {
        into.add(p);
        if (Files.isDirectory(p)) {
            try (DirectoryStream<Path> s = Files.newDirectoryStream(p)) {
                for (Path c : s) collectFiles(c, into);
            }
        }
    }
}
