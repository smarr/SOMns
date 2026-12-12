package tools.debugger.session;

import java.util.HashMap;
import java.util.Map;

import com.oracle.truffle.api.RootCallTarget;
import com.oracle.truffle.api.Truffle;
import com.oracle.truffle.api.debug.Breakpoint;
import com.oracle.truffle.api.debug.Debugger;
import com.oracle.truffle.api.debug.DebuggerSession;
import com.oracle.truffle.api.debug.SourceElement;
import com.oracle.truffle.api.debug.SuspendAnchor;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.instrumentation.EventBinding;
import com.oracle.truffle.api.instrumentation.EventContext;
import com.oracle.truffle.api.instrumentation.ExecutionEventListener;
import com.oracle.truffle.api.instrumentation.ExecutionEventNode;
import com.oracle.truffle.api.instrumentation.Instrumenter;
import com.oracle.truffle.api.instrumentation.SourceSectionFilter;
import com.oracle.truffle.api.instrumentation.StandardTags.RootTag;
import com.oracle.truffle.api.instrumentation.Tag;
import com.oracle.truffle.api.nodes.Node;
import com.oracle.truffle.api.source.SourceSection;

import bd.source.FullSourceCoordinate;
import bd.source.SourceCoordinate;
import som.VM;
import som.interpreter.actors.ReceivedRootNode;
import som.vm.VmSettings;
import tools.concurrency.Tags.ExpressionBreakpoint;
import tools.debugger.WebDebugger;
import tools.debugger.entities.BreakpointType;
import tools.debugger.nodes.AbstractBreakpointNode;
import tools.debugger.nodes.BreakpointNodeGen;
import tools.debugger.nodes.DisabledBreakpointNode;


public class Breakpoints {

  private final DebuggerSession debuggerSession;
  private final Instrumenter instrumenter;
  private final Map<SectionBreakpoint, EventBinding<?>> sectionBreakpoints = new HashMap<>();
  private final ThreadLocal<Boolean> sectionBreakpointHit = new ThreadLocal<>();
  private final ThreadLocal<RootStep> rootStep = new ThreadLocal<>();

  /**
   * Breakpoints directly managed by Truffle.
   */
  private final Map<BreakpointInfo, Breakpoint> truffleBreakpoints;

  /** Manually managed breakpoints. */
  private final Map<SectionBreakpoint, BreakpointEnabling> breakpoints;

  public Breakpoints(final Debugger debugger, final WebDebugger webDebugger,
      final Instrumenter instrumenter) {
    this.instrumenter = instrumenter;
    this.truffleBreakpoints = new HashMap<>();
    this.breakpoints = new HashMap<>();
    this.debuggerSession =
        debugger.startSession(webDebugger, SourceElement.STATEMENT, SourceElement.ROOT);
    instrumenter.attachExecutionEventListener(
        SourceSectionFilter.newBuilder().tagIs(RootTag.class).build(), new RootStepListener());
  }

  public void prepareSteppingUntilNextRootNode() {
    rootStep.set(new RootStep(SuspendAnchor.BEFORE));
  }

  public void prepareSteppingAfterNextRootNode() {
    rootStep.set(new RootStep(SuspendAnchor.AFTER));
  }

  private static final class RootStep {
    private final SuspendAnchor anchor;
    private int depth;

    RootStep(final SuspendAnchor anchor) {
      this.anchor = anchor;
    }
  }

  private final class RootStepListener implements ExecutionEventListener {
    @Override
    public void onEnter(final EventContext context, final VirtualFrame frame) {
      RootStep step = rootStep.get();
      if (step != null) {
        step.depth += 1;
        if (step.anchor == SuspendAnchor.BEFORE) {
          suspend(context);
        }
      }
    }

    @Override
    public void onReturnValue(final EventContext context, final VirtualFrame frame,
        final Object result) {
      onExit(context);
    }

    @Override
    public void onReturnExceptional(final EventContext context, final VirtualFrame frame,
        final Throwable error) {
      onExit(context);
    }

    private void onExit(final EventContext context) {
      RootStep step = rootStep.get();
      if (step != null && step.depth > 0) {
        step.depth -= 1;
        if (step.depth == 0 && step.anchor == SuspendAnchor.AFTER) {
          suspend(context);
        }
      }
    }

    private void suspend(final EventContext context) {
      rootStep.remove();
      Node node = context.getInstrumentedNode();
      debuggerSession.suspendHere(node);
    }
  }

  public synchronized void addOrUpdate(final LineBreakpoint bId) {
    Breakpoint bp = truffleBreakpoints.get(bId);
    if (bp == null) {
      WebDebugger.log("LineBreakpoint: " + bId);
      bp = Breakpoint.newBuilder(bId.getURI()).lineIs(bId.getLine()).build();
      debuggerSession.install(bp);
      truffleBreakpoints.put(bId, bp);
    }
    bp.setEnabled(bId.isEnabled());
  }

  public synchronized void addOrUpdate(final SectionBreakpoint bId) {
    SectionBreakpoint loc = new SectionBreakpoint(bId.getCoordinate(), bId.bpType);
    BreakpointEnabling existingBP = breakpoints.get(loc);
    if (existingBP == null) {
      existingBP = new BreakpointEnabling(bId);
      breakpoints.put(loc, existingBP);
    } else {
      existingBP.setEnabled(bId.isEnabled());
    }
  }

  public synchronized void addOrUpdateBeforeExpression(final SectionBreakpoint bId) {
    installSectionBreakpoint(bId, ExpressionBreakpoint.class, SuspendAnchor.BEFORE);
  }

  public synchronized void addOrUpdateAfterExpression(final SectionBreakpoint bId) {
    installSectionBreakpoint(bId, ExpressionBreakpoint.class, SuspendAnchor.AFTER);
  }

  public synchronized void addOrUpdateAsyncBefore(final SectionBreakpoint bId) {
    installSectionBreakpoint(bId, RootTag.class, SuspendAnchor.BEFORE);
  }

  public synchronized void addOrUpdateAsyncAfter(final SectionBreakpoint bId) {
    installSectionBreakpoint(bId, RootTag.class, SuspendAnchor.AFTER);
  }

  private void installSectionBreakpoint(final SectionBreakpoint bId,
      final Class<? extends Tag> tag, final SuspendAnchor anchor) {
    EventBinding<?> binding = sectionBreakpoints.get(bId);
    if (!bId.isEnabled()) {
      if (binding != null) {
        binding.dispose();
        sectionBreakpoints.remove(bId);
      }
      return;
    }
    if (binding != null) {
      return;
    }

    FullSourceCoordinate coord = bId.getCoordinate();
    SourceSectionFilter filter = SourceSectionFilter.newBuilder()
        .sourceIs(source -> coord.uri.equals(source.getURI())).tagIs(tag).build();
    sectionBreakpoints.put(bId, instrumenter.attachExecutionEventFactory(filter, context -> {
      if (!coord.equals(SourceCoordinate.createFull(context.getInstrumentedSourceSection()))) {
        return null;
      }
      return new ExecutionEventNode() {
        @Override
        protected void onEnter(final VirtualFrame frame) {
          if (anchor == SuspendAnchor.BEFORE) {
            suspend();
          }
        }

        @Override
        protected void onReturnValue(final VirtualFrame frame, final Object result) {
          if (anchor == SuspendAnchor.AFTER) {
            suspend();
          }
        }

        @Override
        protected void onReturnExceptional(final VirtualFrame frame, final Throwable error) {
          if (anchor == SuspendAnchor.AFTER) {
            suspend();
          }
        }

        private void suspend() {
          if (tag != RootTag.class || calledByReceivedRoot()) {
            sectionBreakpointHit.set(true);
            try {
              debuggerSession.suspendHere(context.getInstrumentedNode());
            } finally {
              sectionBreakpointHit.remove();
            }
          }
        }
      };
    }));
  }

  private static boolean calledByReceivedRoot() {
    RootCallTarget caller = (RootCallTarget) Truffle.getRuntime()
        .iterateFrames(frame -> frame.getCallTarget(), 1);
    return caller != null && caller.getRootNode() instanceof ReceivedRootNode;
  }

  public boolean isSectionBreakpointHit() {
    return Boolean.TRUE.equals(sectionBreakpointHit.get());
  }

  public synchronized BreakpointEnabling getBreakpoint(
      final FullSourceCoordinate section, final BreakpointType type) {
    return breakpoints.computeIfAbsent(new SectionBreakpoint(section, type),
        ss -> new BreakpointEnabling(
            new SectionBreakpoint(false, section, type)));
  }

  public static AbstractBreakpointNode create(final SourceSection source,
      final BreakpointType type, final VM vm) {
    if (VmSettings.TRUFFLE_DEBUGGER_ENABLED) {
      FullSourceCoordinate sourceCoord = SourceCoordinate.createFull(source);
      return BreakpointNodeGen.create(vm.getBreakpoints().getBreakpoint(sourceCoord, type));
    } else {
      return new DisabledBreakpointNode();
    }
  }
}
