package tools.dym.profiles;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oracle.truffle.api.source.SourceSection;

import tools.dym.JsonSerializable;


public class Counter implements JsonSerializable {
  protected final SourceSection source;

  private int invocationCount;

  public Counter(final SourceSection source) {
    this.source = source;
  }

  public SourceSection getSourceSection() {
    return source;
  }

  public void inc() {
    invocationCount += 1;
  }

  public int getValue() {
    return invocationCount;
  }

  @Override
  public String toString() {
    return "Cnt[" + invocationCount + "]";
  }

  @Override
  public JsonElement toJson() {
    JsonObject result = new JsonObject();
    result.addProperty("count", invocationCount);
    return result;
  }
}
