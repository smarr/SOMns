package som.interpreter.actors;

import com.oracle.truffle.api.dsl.GenerateNodeFactory;
import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.source.SourceSection;

import bd.primitives.Primitive;
import bd.primitives.nodes.WithContext;
import som.VM;
import som.interpreter.actors.SPromise.SResolver;
import som.interpreter.nodes.nary.BinaryExpressionNode;


@GenerateNodeFactory
@Primitive(selector = "resolve:", receiverType = SResolver.class)
public abstract class EagerResolvePromiseNode extends BinaryExpressionNode
    implements WithContext<EagerResolvePromiseNode, VM> {

  @Child protected AbstractPromiseResolutionNode resolve;

  @Override
  protected void onInitialize(final SourceSection sourceSection) {
    resolve = ResolvePromiseNodeFactory.create(null, null, null, null);
    resolve.initialize(sourceSection);
  }

  @Override
  public final EagerResolvePromiseNode initialize(final VM vm) {
    resolve.initialize(vm);
    return this;
  }

  @Specialization
  public SResolver resolve(final VirtualFrame frame, final SResolver resolver,
      final Object value) {
    return (SResolver) resolve.executeEvaluated(frame, resolver, value, false, false);
  }
}
