package tools.dym.nodes;

import java.lang.reflect.Array;

import com.oracle.truffle.api.CompilerDirectives.TruffleBoundary;
import com.oracle.truffle.api.frame.VirtualFrame;

import som.vmobjects.SArray;
import som.vmobjects.SArray.PartiallyEmptyArray;
import tools.dym.profiles.ArrayCreationProfile;


public class ArrayAllocationProfilingNode extends CountingNode<ArrayCreationProfile> {

  public ArrayAllocationProfilingNode(final ArrayCreationProfile counter) {
    super(counter);
  }

  @Override
  protected void onReturnValue(final VirtualFrame frame, final Object result) {
    counter.profileArraySize(getLength((SArray) result));
  }

  @TruffleBoundary
  private static int getLength(final SArray array) {
    Object storage = array.getStoragePlain();
    if (storage instanceof Integer length) {
      return length;
    } else if (storage instanceof PartiallyEmptyArray partial) {
      return partial.getLength();
    }
    return Array.getLength(storage);
  }
}
