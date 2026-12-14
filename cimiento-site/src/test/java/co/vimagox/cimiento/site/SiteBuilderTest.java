package co.vimagox.cimiento.site;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SiteBuilderTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private Path repo() {
        return temp.getRoot().toPath().resolve("repo");
    }

    private void file(String path, String text) throws IOException {
        Path p = repo().resolve(path);
        Files.createDirectories(p.getParent());
        Files.write(p, text.getBytes(StandardCharsets.UTF_8));
    }

    private String read(String path) throws IOException {
        return new String(Files.readAllBytes(temp.getRoot().toPath().resolve("out").resolve(path)), StandardCharsets.UTF_8);
    }

    private void site(String docs) throws IOException {
        file("site/docs.txt", docs);
        file("site/template.html", "<title>{{title}}</title><a href=\"{{root}}\"{{home-current}}>home</a>{{content}}");
        file("site/index.html", "<p>landing {{root}}x</p>");
        file("site/site.css", "body {}");
        file("brand/favicon.svg", "<svg/>");
        file("guide.md", "# The guide\n\nRead [the design](design/a.md#why) and [the template](templates/app/).\n");
        file("design/a.md", "# A design\n\nStatus: planned. Waits for `the libraries`.\n\nIt does this.\n\n## Why\n\n"
                + "See [the guide](../guide.md) and [the build](../build.gradle.kts).\n");
    }

    private void build() throws IOException {
        new SiteBuilder(repo(), temp.getRoot().toPath().resolve("out")).build();
    }

    @Test
    public void writesTheLandingPageAndEveryListedPage() throws Exception {
        site("Use it\nguide.md\nDesign\ndesign/a.md\n");
        build();
        assertThat(read("index.html"), containsString("<p>landing x</p>"));
        assertThat(read("index.html"), containsString("aria-current"));
        assertThat(read("docs/guide.html"), containsString("<title>The guide · Cimiento</title>"));
        assertTrue(Files.isRegularFile(temp.getRoot().toPath().resolve("out/assets/favicon.svg")));
        assertThat(read("docs/index.html"), containsString("url=guide.html"));
    }

    @Test
    public void linksGoToPagesOrToGitHub() throws Exception {
        site("guide.md\ndesign/a.md\n");
        build();
        String guide = read("docs/guide.html");
        assertThat(guide, containsString("href=\"a.html#why\""));
        assertThat(guide, containsString("href=\"" + SiteBuilder.REPO + "/tree/main/templates/app\""));
        String design = read("docs/a.html");
        assertThat(design, containsString("href=\"guide.html\""));
        assertThat(design, containsString("href=\"" + SiteBuilder.REPO + "/blob/main/build.gradle.kts\""));
    }

    @Test
    public void aStatusIsALabelOnThePageAndInTheNavigation() throws Exception {
        site("guide.md\ndesign/a.md\n");
        build();
        String design = read("docs/a.html");
        assertThat(design, containsString("</h1>\n<p class=\"status\"><span class=\"badge planned\">Planned</span> Waits for <code>the libraries</code>.</p>"));
        assertThat(design, not(containsString("Status:")));
        assertThat(read("docs/guide.html"), containsString("A design <span class=\"badge planned\">"));
        List<SiteBuilder.Doc> docs = new SiteBuilder(repo(), temp.getRoot().toPath()).docs();
        assertEquals(Arrays.asList(null, "planned"), Arrays.asList(docs.get(0).status, docs.get(1).status));
    }

    @Test
    public void refusesAnUnknownStatusAMissingFileAndTwoPagesOfOneName() throws Exception {
        site("guide.md\n");
        file("site/docs.txt", "guide.md\nother.md\n");
        expectFailure("other.md, which is not there");
        file("design/guide.md", "# Another guide\n");
        file("site/docs.txt", "guide.md\ndesign/guide.md\n");
        expectFailure("would both be guide.html");
        file("design/a.md", "# A\n\nStatus: someday\n");
        file("site/docs.txt", "design/a.md\n");
        expectFailure("a status is one of");
    }

    private void expectFailure(String message) {
        try {
            build();
            fail("built anyway");
        } catch (IOException e) {
            assertThat(e.getMessage(), containsString(message));
        }
    }

    @Test
    public void theRepositorysOwnSiteBuilds() throws Exception {
        Path repo = java.nio.file.Paths.get(System.getProperty("user.dir")).getParent();
        new SiteBuilder(repo, temp.getRoot().toPath().resolve("real")).build();
        assertTrue(Files.isRegularFile(temp.getRoot().toPath().resolve("real/docs/decisions.html")));
    }
}
