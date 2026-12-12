package tools.debugger.frontend;


/** A task run by the suspended guest thread on behalf of the debugger frontend. */
@FunctionalInterface
interface ApplicationThreadTask {
  /** @return true to wait for more commands, or false to resume execution. */
  boolean execute();
}
