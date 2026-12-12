package tools.dym.profiles;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.oracle.truffle.api.CompilerDirectives.TruffleBoundary;
import com.oracle.truffle.api.source.SourceSection;

import som.interpreter.Invokable;


public class InvocationProfile extends Counter {

  private final Invokable method;

  private final Map<Arguments, Integer> argumentTypes;

  public InvocationProfile(final SourceSection source, final Invokable method) {
    super(source);
    argumentTypes = new HashMap<>();
    this.method = method;
  }

  public Invokable getMethod() {
    return method;
  }

  @TruffleBoundary
  public void profileArguments(final Object[] args) {
    argumentTypes.merge(
        new Arguments(args), 1, Integer::sum);
  }

  @Override
  public JsonArray toJson() {
    JsonArray result = new JsonArray();
    for (Entry<Arguments, Integer> e : argumentTypes.entrySet()) {
      JsonObject invocations = e.getKey().toJson();
      invocations.addProperty("invocations", e.getValue());
      result.add(invocations);
    }
    return result;
  }

  @Override
  public String toString() {
    return "InvProf" + argumentsMapToString(argumentTypes);
  }

  public static String argumentsMapToString(final Map<Arguments, Integer> args) {
    String result = "[";
    for (Entry<Arguments, Integer> e : args.entrySet()) {
      if (!"[".equals(result)) {
        result += "; ";
      }
      result += e.getKey().toString() + "=" + e.getValue();
    }
    return result + "]";
  }
}
