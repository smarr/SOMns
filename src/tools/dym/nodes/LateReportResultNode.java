package tools.dym.nodes;

import com.oracle.truffle.api.CompilerDirectives;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.instrumentation.EventBinding;
import com.oracle.truffle.api.instrumentation.EventContext;
import com.oracle.truffle.api.instrumentation.ExecutionEventNode;
import com.oracle.truffle.api.instrumentation.ExecutionEventNodeFactory;
import com.oracle.truffle.api.instrumentation.Instrumenter;

import tools.dym.DynamicMetrics;


/**
 * This node will try to specialize itself at a later point, hopefully
 * the other relevant nodes are already available then.
 */
public class LateReportResultNode extends ExecutionEventNode {
  private final Instrumenter                            instrumenter;
  private final EventContext                            ctx;
  private final EventBinding<ExecutionEventNodeFactory> binding;

  public LateReportResultNode(final Instrumenter instrumenter, final EventContext ctx,
      final EventBinding<ExecutionEventNodeFactory> binding) {
    this.instrumenter = instrumenter;
    this.ctx = ctx;
    this.binding = binding;
  }

  private ExecutionEventNode specialize() {
    ExecutionEventNode parent =
        DynamicMetrics.findDirectParentEventNode(instrumenter, ctx, binding);

    if (parent == null) {
      return this;
    }

    OperationProfilingNode p = (OperationProfilingNode) parent;
    int idx = p.registerSubexpressionAndGetIdx(ctx.getInstrumentedNode());
    return replace(new ReportResultNode(p.getProfile(), idx));
  }

  @Override
  protected void onEnter(final VirtualFrame frame) {
    CompilerDirectives.transferToInterpreterAndInvalidate();
    ExecutionEventNode node = specialize();
    if (node == this) {
      return;
    } else {
      ((ReportResultNode) node).onEnter(frame);
    }
  }

  @Override
  protected void onReturnValue(final VirtualFrame frame, final Object result) {
    CompilerDirectives.transferToInterpreterAndInvalidate();
    ExecutionEventNode node = specialize();
    if (node == this) {
      return;
    } else {
      ((ReportResultNode) node).onReturnValue(frame, result);
    }
  }

  @Override
  protected void onReturnExceptional(final VirtualFrame frame, final Throwable exception) {
    CompilerDirectives.transferToInterpreterAndInvalidate();
    ExecutionEventNode node = specialize();
    if (node == this) {
      return;
    } else {
      ((ReportResultNode) node).onReturnExceptional(frame, exception);
    }
  }
}
