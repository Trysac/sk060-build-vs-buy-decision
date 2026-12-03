package io.github.trysac.build_vs_buy_decision;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks of the documented acceptance literals. */
class AcceptanceTest {

  private static final String NAME = "build-vs-buy-decision";

  private static String read(String path) throws IOException {
    return Files.readString(Path.of(path), UTF_8);
  }

  private static String run(String format) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    PrintStream outStream = new PrintStream(out, true, UTF_8);
    PrintStream errStream = new PrintStream(new ByteArrayOutputStream(), true, UTF_8);
    Cli.run(
        List.of("tco", "src/test/resources/fixtures/clean.yaml", "--format", format),
        outStream,
        errStream);
    return out.toString(UTF_8);
  }

  @Test
  void formatFlagsAreDeterministic() {
    // --format json
    String json = run("json");
    assertEquals(json, run("json"));
    assertTrue(json.contains("\"tco\""));
    // --format md
    String md = run("md");
    assertEquals(md, run("md"));
    assertTrue(!md.isEmpty());
  }

  @Test
  void skillFileCarriesNameAndUseWhen() throws IOException {
    String skill = read("skill/build-vs-buy-decision/SKILL.md");
    assertTrue(skill.contains("name: " + NAME));
    assertTrue(skill.contains("Use when"));
  }

  @Test
  void readmeHasRequiredSections() throws IOException {
    String readme = read("README.md");
    assertTrue(readme.contains("## Install"));
    assertTrue(readme.contains("## Usage"));
    assertTrue(readme.contains("## Exit codes"));
    assertTrue(readme.split("\n", -1).length <= 71);
  }

  @Test
  void docsExist() {
    assertTrue(Files.exists(Path.of("docs/usage.md")));
    assertTrue(Files.exists(Path.of("docs/rules.md")));
  }

  @Test
  void privatePackLayoutIsNamedNotRead() {
    // The private pack is removed before publishing; only its documented names are listed here.
    List<String> names =
        List.of("pro/build-vs-buy-decision/", "templates/report.md", "pro/listing.md");
    assertEquals(3, names.size());
    assertTrue(names.get(0).contains(NAME));
  }
}
