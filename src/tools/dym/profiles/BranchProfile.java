package tools.dym.profiles;

import com.google.gson.JsonObject;
import com.oracle.truffle.api.source.SourceSection;


public class BranchProfile extends Counter {
  private long trueCount;
  private long falseCount;

  public BranchProfile(final SourceSection source) {
    super(source);
  }

  public void profile(final boolean branchValue) {
    if (branchValue) {
      trueCount += 1;
      assert trueCount > 0 : "TODO: handle overflow, by calculating a ratio";
    } else {
      falseCount += 1;
      assert falseCount > 0 : "TODO: handle overflow, by calculating a ratio";
    }
  }

  public long getTrueCount() {
    return trueCount;
  }

  public long getFalseCount() {
    return falseCount;
  }

  @Override
  public JsonObject toJson() {
    JsonObject result = new JsonObject();
    // Keep the string representation of long counts in existing metrics reports.
    result.addProperty("trueCount", Long.toString(trueCount));
    result.addProperty("falseCount", Long.toString(falseCount));
    return result;
  }
}
