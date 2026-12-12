package tools.dym.nodes;

import com.oracle.truffle.api.frame.VirtualFrame;

import som.vmobjects.SObjectWithClass;
import tools.dym.profiles.AllocationProfile;


public final class AllocationProfilingNode extends CountingNode<AllocationProfile> {

  public AllocationProfilingNode(final AllocationProfile profile) {
    super(profile);
  }

  @Override
  protected void onEnter(final VirtualFrame frame) {}

  @Override
  protected void onReturnValue(final VirtualFrame frame, final Object result) {
    counter.recordAllocation((SObjectWithClass) result);
  }
}
