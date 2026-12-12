package tools.debugger.session;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.oracle.truffle.api.RootCallTarget;
import com.oracle.truffle.api.Truffle;
import com.oracle.truffle.api.debug.Breakpoint;
import com.oracle.truffle.api.debug.Debugger;
import com.oracle.truffle.api.debug.DebuggerSession;
import com.oracle.truffle.api.debug.SourceElement;
import com.oracle.truffle.api.debug.StepConfig;
import com.oracle.truffle.api.debug.SuspendAnchor;
import com.oracle.truffle.api.debug.SuspendedEvent;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.instrumentation.EventBinding;
import com.oracle.truffle.api.instrumentation.EventContext;
import com.oracle.truffle.api.instrumentation.ExecutionEventListener;
import com.oracle.truffle.api.instrumentation.InstrumentableNode;
import com.oracle.truffle.api.instrumentation.Instrumenter;
import com.oracle.truffle.api.instrumentation.SourceFilter;
import com.oracle.truffle.api.instrumentation.SourceSectionFilter;
import com.oracle.truffle.api.instrumentation.StandardTags.RootTag;
import com.oracle.truffle.api.instrumentation.Tag;
import com.oracle.truffle.api.nodes.Node;
import com.oracle.truffle.api.source.Source;
import com.oracle.truffle.api.source.SourceSection;

import bd.source.FullSourceCoordinate;
import bd.source.SourceCoordinate;
import som.VM;
import som.interpreter.SomLanguage;
import som.interpreter.actors.ReceivedRootNode;
import som.vm.VmSettings;
import tools.concurrency.Tags.ExpressionBreakpoint;
import tools.debugger.WebDebugger;
import tools.debugger.entities.BreakpointType;
import tools.debugger.nodes.AbstractBreakpointNode;
import tools.debugger.nodes.BreakpointNodeGen;
import tools.debugger.nodes.DisabledBreakpointNode;


public class Breakpoints {

  private final DebuggerSession                          debuggerSession;
  private final Instrumenter                             instrumenter;
  private final Map<SectionBreakpoint, EventBinding<?>>  sectionBindings     = new HashMap<>();
  private final Map<SectionBreakpoint, List<Breakpoint>> sectionBreakpoints  = new HashMap<>();
  private final Map<Breakpoint, Class<? extends Tag>>    sectionTags         =
      new ConcurrentHashMap<>();
  private final ThreadLocal<SuspendAnchor>               rootStep            =
      new ThreadLocal<>();
  private final ThreadLocal<Boolean>                     preparingRootReturn =
      new ThreadLocal<>();
  private static final StepConfig                        ROOT_RETURN         =
      StepConfig.newBuilder()
                .sourceElements(SourceElement.ROOT)
                .suspendAnchors(SourceElement.ROOT, SuspendAnchor.AFTER)
                .build();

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
    // Arm a suspension at the root before the debugger's own entry listener runs.
    instrumenter.attachExecutionEventListener(
        SourceSectionFilter.newBuilder().tagIs(RootTag.class).includeInternal(false).build(),
        new RootStepListener());
    this.debuggerSession =
        debugger.startSession(webDebugger, SourceElement.STATEMENT, SourceElement.ROOT);
  }

  public void prepareSteppingUntilNextRootNode() {
    rootStep.set(SuspendAnchor.BEFORE);
  }

  public void prepareSteppingAfterNextRootNode() {
    rootStep.set(SuspendAnchor.AFTER);
  }

  private final class RootStepListener implements ExecutionEventListener {
    @Override
    public void onEnter(final EventContext context, final VirtualFrame frame) {
      SuspendAnchor anchor = rootStep.get();
      if (anchor != null) {
        rootStep.remove();
        if (anchor == SuspendAnchor.AFTER) {
          preparingRootReturn.set(true);
        }
        debuggerSession.suspend(Thread.currentThread());
      }
    }

    @Override
    public void onReturnValue(final EventContext context, final VirtualFrame frame,
        final Object result) {}

    @Override
    public void onReturnExceptional(final EventContext context, final VirtualFrame frame,
        final Throwable error) {}
  }

  public boolean takeRootReturnRequest() {
    boolean requested = Boolean.TRUE.equals(preparingRootReturn.get());
    preparingRootReturn.remove();
    return requested;
  }

  /** Use Truffle's normal step machinery to preserve the return anchor and stack frames. */
  public static void prepareRootReturn(final SuspendedEvent event) {
    event.prepareStepOver(ROOT_RETURN);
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
    if (!bId.isEnabled()) {
      EventBinding<?> binding = sectionBindings.remove(bId);
      if (binding != null) {
        for (Breakpoint breakpoint : sectionBreakpoints.remove(bId)) {
          breakpoint.dispose();
          sectionTags.remove(breakpoint);
        }
        binding.dispose();
      }
      return;
    }
    if (sectionBindings.containsKey(bId)) {
      return;
    }

    FullSourceCoordinate coord = bId.getCoordinate();
    List<Breakpoint> installed = new ArrayList<>();
    sectionBreakpoints.put(bId, installed);
    SourceFilter filter = SourceFilter.newBuilder()
                                      .sourceIs(source -> coord.uri.equals(source.getURI()))
                                      .build();
    sectionBindings.put(bId, instrumenter.attachLoadSourceListener(filter, event -> {
      synchronized (Breakpoints.this) {
        if (sectionBreakpoints.get(bId) == installed) {
          installForSource(event.getSource(), coord, tag, anchor, installed);
        }
      }
    }, true));
  }

  private void installForSource(final Source source, final FullSourceCoordinate coord,
      final Class<? extends Tag> tag, final SuspendAnchor anchor,
      final List<Breakpoint> installed) {
    if (coord.startLine < 1 || coord.startColumn < 1 || coord.charLength < 0
        || coord.startLine > source.getLineCount()
        || coord.startColumn > source.getLineLength(coord.startLine) + 1) {
      return;
    }
    int start = source.getLineStartOffset(coord.startLine) + coord.startColumn - 1;
    if (coord.charLength > source.getLength() - start) {
      return;
    }

    SourceSection section = source.createSection(start, coord.charLength);
    Breakpoint.Builder builder = Breakpoint.newBuilder(section).suspendAnchor(anchor);
    if (tag == RootTag.class) {
      builder.sourceElements(SourceElement.ROOT);
    } else {
      builder.sourceElements(SourceElement.EXPRESSION, SourceElement.STATEMENT);
    }
    Breakpoint breakpoint = builder.build();
    sectionTags.put(breakpoint, tag);
    debuggerSession.install(breakpoint);
    installed.add(breakpoint);
  }

  private static boolean calledByReceivedRoot() {
    RootCallTarget caller = (RootCallTarget) Truffle.getRuntime()
                                                    .iterateFrames(
                                                        frame -> frame.getCallTarget(), 1);
    return caller != null && caller.getRootNode() instanceof ReceivedRootNode;
  }

  public boolean isBreakpointHit(final SuspendedEvent event) {
    for (Breakpoint breakpoint : event.getBreakpoints()) {
      Class<? extends Tag> tag = sectionTags.get(breakpoint);
      if (tag == null) {
        return true;
      }
      Node node = event.getTopStackFrame().getRawNode(SomLanguage.class);
      if (node instanceof InstrumentableNode instrumentable && instrumentable.hasTag(tag)
          && (tag != RootTag.class || calledByReceivedRoot())) {
        return true;
      }
    }
    return false;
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
