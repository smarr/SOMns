package tools.superinstructions;

import java.util.HashMap;
import java.util.Map;

import com.oracle.truffle.api.CompilerDirectives.TruffleBoundary;
import com.oracle.truffle.api.source.SourceSection;

import som.interpreter.nodes.ExpressionNode.InstrumentationValue;


/**
 * A counter which keeps track of the number of node activations
 * and their respective result types (that is, Java types).
 */
final class TypeCounter {
  protected final SourceSection     source;
  private final Map<Class<?>, Long> activations;

  TypeCounter(final SourceSection source) {
    this.source = source;
    this.activations = new HashMap<>();
  }

  public SourceSection getSourceSection() {
    return source;
  }

  @TruffleBoundary
  public void recordType(final Object result) {
    Object value = result instanceof InstrumentationValue
        ? ((InstrumentationValue) result).value()
        : result;
    if (value == null) {
      return;
    }
    Class<?> type = value.getClass();
    activations.merge(type, 1L, Long::sum);
  }

  @Override
  public String toString() {
    return "TypeCnt[" + activations.size() + " types]";
  }

  public Map<Class<?>, Long> getActivations() {
    return activations;
  }
}
