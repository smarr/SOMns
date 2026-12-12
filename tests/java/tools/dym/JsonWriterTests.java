package tools.dym;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oracle.truffle.api.source.Source;
import com.oracle.truffle.api.source.SourceSection;

import tools.dym.profiles.BranchProfile;
import tools.dym.profiles.Counter;
import tools.dym.profiles.InvocationProfile;


public class JsonWriterTests {
  @Test
  public void preservesMetricsJsonSchema() throws IOException {
    String text = "quoted \"text\"\n";
    Source source = Source.newBuilder("som", text, "metrics.ns").build();
    SourceSection section = source.createSection(0, 6);

    Counter counter = new Counter(section);
    counter.inc();

    BranchProfile branches = new BranchProfile(section);
    branches.profile(true);

    InvocationProfile invocations = new InvocationProfile(section, null);
    invocations.profileArguments(new Object[0]);

    Path output = Files.createTempFile("somns-metrics", ".json");
    try {
      JsonWriter.fileOut(Map.of(
          JsonWriter.LITERAL_READS, Map.of(section, counter),
          JsonWriter.BRANCH_PROFILES, Map.of(section, branches),
          JsonWriter.METHOD_INVOCATION_PROFILE, Map.of(section, invocations)),
          output.toString());

      JsonObject report = JsonParser.parseString(Files.readString(output)).getAsJsonObject();
      JsonObject sourceJson = report.getAsJsonObject("sources").getAsJsonObject("s-0");
      assertEquals(text, sourceJson.get("sourceText").getAsString());
      assertTrue(sourceJson.get("mimeType").isJsonNull());

      JsonObject sectionJson = report.getAsJsonObject("sections").getAsJsonObject("ss-0");
      assertEquals("s-0", sectionJson.get("sourceId").getAsString());
      assertEquals(JsonParser.parseString("""
          {
            "literalReads": {"count": 1},
            "branchProfile": {"trueCount": "1", "falseCount": "0"},
            "methodInvocationProfile": [{"javaTypes": [], "somTypes": [], "invocations": 1}]
          }
          """), sectionJson.get("data"));
    } finally {
      Files.delete(output);
    }
  }
}
