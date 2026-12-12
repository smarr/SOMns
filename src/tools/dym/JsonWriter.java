package tools.dym;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.oracle.truffle.api.source.Source;
import com.oracle.truffle.api.source.SourceSection;


public final class JsonWriter {

  public static final String METHOD_INVOCATION_PROFILE = "methodInvocationProfile";
  public static final String METHOD_CALLSITE           = "methodCallsite";
  public static final String CLOSURE_APPLICATIONS      = "closureApplications";
  public static final String NEW_OBJECT_COUNT          = "newObjectCount";
  public static final String NEW_ARRAY_COUNT           = "newArrayCount";
  public static final String FIELD_READS               = "fieldReads";
  public static final String FIELD_WRITES              = "fieldWrites";
  public static final String CLASS_READS               = "classReads";
  public static final String BRANCH_PROFILES           = "branchProfile";
  public static final String LITERAL_READS             = "literalReads";
  public static final String LOCAL_READS               = "localReads";
  public static final String LOCAL_WRITES              = "localWrites";
  public static final String OPERATIONS                = "operations";
  public static final String LOOPS                     = "loops";

  public static final String ACTOR_CREATION = "actorCreation";
  public static final String MESSAGE_SENDS  = "messageSends";

  private final Map<String, Map<SourceSection, ? extends JsonSerializable>> data;
  private final String                                                      outputFile;

  private JsonWriter(final Map<String, Map<SourceSection, ? extends JsonSerializable>> data,
      final String outputFile) {
    this.data = data;
    this.outputFile = outputFile;
  }

  private Set<SourceSection> allSections() {
    Set<SourceSection> allSections = new HashSet<>();
    data.values().forEach(map -> allSections.addAll(map.keySet()));
    return allSections;
  }

  private <U> Map<U, String> createIdMap(final Set<U> set, final String idPrefix) {
    Map<U, String> eToId = new HashMap<>();

    int i = 0;
    for (U e : set) {
      eToId.put(e, idPrefix + i);
      i += 1;
    }
    return eToId;
  }

  private JsonObject sourceToJson(final Source s, final String id) {
    JsonObject result = new JsonObject();
    result.addProperty("id", id);
    result.addProperty("sourceText", s.getCharacters().toString());
    result.addProperty("mimeType", s.getMimeType());
    result.addProperty("name", s.getName());
    result.addProperty("uri", s.getURI().toString());
    return result;
  }

  private JsonObject sectionToJson(final SourceSection ss, final String id,
      final Map<Source, String> sourceToId) {
    JsonObject result = new JsonObject();

    result.addProperty("id", id);
    result.addProperty("firstIndex", ss.getCharIndex());
    result.addProperty("length", ss.getCharLength());
    result.addProperty("sourceId", sourceToId.get(ss.getSource()));

    // TODO: include source-section tags once the metrics tool collects them.

    result.add("data", collectDataForSection(ss));

    return result;
  }

  private JsonObject collectDataForSection(final SourceSection section) {
    JsonObject result = new JsonObject();
    data.forEach((name, map) -> {
      JsonSerializable profile = map.get(section);
      if (profile != null) {
        result.add(name, profile.toJson());
      }
    });
    return result;
  }

  public static void fileOut(
      final Map<String, Map<SourceSection, ? extends JsonSerializable>> data,
      final String outputFile) {
    new JsonWriter(data, outputFile).createJsonFile();
  }

  public void createJsonFile() {
    Set<SourceSection> allSections = allSections();

    Set<Source> allSources = new HashSet<>();
    allSections.forEach(ss -> allSources.add(ss.getSource()));

    Map<Source, String> sourceToId = createIdMap(allSources, "s-");
    Map<SourceSection, String> sectionToId = createIdMap(allSections, "ss-");

    JsonObject allSourcesJson = new JsonObject();
    for (Source s : allSources) {
      String id = sourceToId.get(s);
      assert id != null && !id.equals("");
      allSourcesJson.add(id, sourceToJson(s, id));
    }

    JsonObject allSectionsJson = new JsonObject();
    for (SourceSection ss : allSections) {
      allSectionsJson.add(sectionToId.get(ss),
          sectionToJson(ss, sectionToId.get(ss), sourceToId));
    }

    JsonObject root = new JsonObject();
    root.add("sources", allSourcesJson);
    root.add("sections", allSectionsJson);

    try {
      try (PrintWriter jsonFile = new PrintWriter(new File(outputFile))) {
        jsonFile.println(root);
      }
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }
}
