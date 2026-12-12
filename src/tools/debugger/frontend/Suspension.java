package tools.debugger.frontend;

import java.util.ArrayList;
import java.util.concurrent.LinkedBlockingQueue;

import com.oracle.truffle.api.debug.DebugStackFrame;
import com.oracle.truffle.api.debug.SuspendedEvent;
import com.oracle.truffle.api.frame.Frame;
import com.oracle.truffle.api.nodes.Node;

import som.interpreter.LexicalScope.MethodScope;
import som.interpreter.SomLanguage;
import som.interpreter.actors.Actor;
import som.interpreter.actors.EventualMessage;
import som.interpreter.actors.SPromise.SResolver;
import som.interpreter.actors.SuspendExecutionNode;
import som.interpreter.objectstorage.ObjectTransitionSafepoint;
import som.primitives.ObjectPrims.HaltPrim;
import som.vm.Activity;
import tools.TraceData;
import tools.concurrency.TracingActivityThread;
import tools.debugger.FrontendConnector;
import tools.debugger.entities.EntityType;
import tools.debugger.entities.SteppingType;
import tools.debugger.WebDebugger;
import tools.debugger.message.VariablesRequest.FilterType;
import tools.debugger.session.Breakpoints;


/**
 * Suspension controls the interaction between the debugger front-end and the
 * application thread.
 *
 * <p>
 * It provides a simple mechanism to ask the application thread to perform
 * tasks on behalf of the front-end. This is useful for instance to walk the
 * stack and obtain the relevant data for the debugger.
 */
public class Suspension {
  public final long                                        activityId;
  private final Activity                                   activity;
  private final LinkedBlockingQueue<ApplicationThreadTask> tasks;

  private TracingActivityThread  activityThread;
  private SuspendedEvent         suspendedEvent;
  private ApplicationThreadStack stack;
  private boolean                breakpointHit;
  private boolean                rootReturnRequested;

  public Suspension(final Activity activity, final long activityId) {
    this.activity = activity;
    this.activityId = activityId;
    this.tasks = new LinkedBlockingQueue<>();
  }

  public synchronized void update(final SuspendedEvent e, final boolean breakpointHit,
      final boolean rootReturnRequested) {
    this.activityThread = (TracingActivityThread) Thread.currentThread();
    this.breakpointHit = breakpointHit;
    this.rootReturnRequested = rootReturnRequested;
    this.suspendedEvent = e;
    this.stack = new ApplicationThreadStack(e, this);
  }

  public synchronized boolean isBreakpointHit() {
    return breakpointHit;
  }

  public synchronized ArrayList<DebugStackFrame> getStackFrames() {
    return stack.get();
  }

  public EntityType[] getCurrentEntityScopes() {
    return activityThread.getConcurrentEntityScopes();
  }

  public synchronized long addScope(final Frame frame, final MethodScope lexicalScope) {
    return stack.addScope(frame, lexicalScope);
  }

  public synchronized long addObject(final Object obj) {
    return stack.addObject(obj);
  }

  /**
   * Get skipping frame count for the case when it is a HaltPrimitive or a
   * SuspendExecutionNode.
   */
  public synchronized int getFrameSkipCount() {
    int skipFrames = 0;
    Node node = suspendedEvent.getTopStackFrame().getRawNode(SomLanguage.class);
    if (node instanceof HaltPrim) {
      return Suspension.FRAMES_SKIPPED_FOR_HALT;
    } else if (node instanceof SuspendExecutionNode) {
      skipFrames = ((SuspendExecutionNode) node).getSkipFrames();
    }
    return skipFrames;
  }

  public long getGlobalId(final int localId) {
    return TraceData.makeGlobalId(localId, activityId);
  }

  private int getLocalId(final long globalId) {
    assert TraceData.getActivityIdFromGlobalValId(
        globalId) == activityId
        : "should be an id for current activity, otherwise, something is wrong";
    return TraceData.valIdFromGlobal(globalId);
  }

  public synchronized DebugStackFrame getFrame(final long globalId) {
    return stack.get().get(getLocalId(globalId));
  }

  public synchronized Object getScopeOrObject(final long globalVarRef) {
    return stack.getScopeOrObject(getLocalId(globalVarRef));
  }

  public static final int FRAMES_SKIPPED_FOR_HALT = 2;

  /**
   * Instruct the suspended thread to resume.
   */
  public void resume(final SteppingType step) {
    submitTask(() -> {
      if (rootReturnRequested && step == SteppingType.RESUME) {
        Breakpoints.prepareRootReturn(suspendedEvent);
      } else {
        step.process(this);
      }
      return false;
    });
  }

  /**
   * Instruct the suspended task to send its stack trace to the front-end.
   */
  public void sendStackTrace(final int startFrame, final int levels,
      final int requestId, final FrontendConnector frontend) {
    submitInspection(() -> frontend.sendStackTrace(startFrame, levels, this, requestId));
  }

  public void sendScopes(final long frameId, final FrontendConnector frontend,
      final int requestId) {
    submitInspection(() -> frontend.sendScopes(frameId, this, requestId));
  }

  public void sendVariables(final long varRef, final FrontendConnector frontend,
      final int requestId, final FilterType filter, final Long start, final Long count) {
    submitInspection(
        () -> frontend.sendVariables(varRef, requestId, this, filter, start, count));
  }

  private void submitInspection(final Runnable task) {
    submitTask(() -> {
      task.run();
      return true;
    });
  }

  private synchronized void submitTask(final ApplicationThreadTask task) {
    if (suspendedEvent != null) {
      tasks.add(task);
    }
  }

  /**
   * Suspend the current thread, and process tasks from the front-end.
   */
  public void suspend() {
    // don't participate in safepoints while being suspended
    ObjectTransitionSafepoint.INSTANCE.unregister();

    try {
      activityThread.markThreadAsSuspendedInDebugger();
      suspendWithoutObjectSafepoints();
    } finally {
      activityThread.markThreadAsResumedFromDebugger();
      ObjectTransitionSafepoint.INSTANCE.register();
    }
  }

  public void suspendWithoutObjectSafepoints() {
    boolean continueWaiting = true;
    while (continueWaiting) {
      try {
        continueWaiting = tasks.take().execute();

        if (!continueWaiting) {
          if (activityThread.isStepping(SteppingType.RETURN_FROM_ACTIVITY)) {
            activity.setStepToJoin(true);
          } else if (activityThread.isStepping(SteppingType.STEP_TO_NEXT_TURN)) {
            activity.setStepToNextTurn(true);
          } else if (activityThread.isStepping(
              SteppingType.RETURN_FROM_TURN_TO_PROMISE_RESOLUTION)) {
            assert activity instanceof Actor;
            EventualMessage turnMessage = EventualMessage.getCurrentExecutingMessage();
            SResolver resolver = turnMessage.getResolver();
            if (resolver != null) {
              resolver.getPromise().enableHaltOnResolution();
            }
          }
        }
      } catch (InterruptedException e) { /* Just continue waiting */ } catch (RuntimeException e) {
        WebDebugger.log("Error while processing a debugger command: " + e);
      }
    }
    synchronized (this) {
      suspendedEvent = null;
      stack = null;
      tasks.clear();
    }
  }

  public TracingActivityThread getActivityThread() {
    return activityThread;
  }

  public Activity getActivity() {
    return activity;
  }

  public synchronized SuspendedEvent getEvent() {
    return suspendedEvent;
  }
}
