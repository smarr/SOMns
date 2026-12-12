package tools.dym.profiles;

import com.oracle.truffle.api.CompilerDirectives.TruffleBoundary;
import com.oracle.truffle.api.source.SourceSection;

import som.interpreter.objectstorage.ClassFactory;
import som.interpreter.objectstorage.ObjectLayout;
import som.vmobjects.SObjectWithClass;


public class AllocationProfile extends Counter {

  private int    numFields = -1;
  private String typeName;

  public AllocationProfile(final SourceSection source) {
    super(source);
  }

  @TruffleBoundary
  public synchronized void recordAllocation(final SObjectWithClass object) {
    ClassFactory factory = object.getFactory();
    ObjectLayout layout = factory.getInstanceLayout();
    int fields = layout == null ? 0 : layout.getNumberOfFields();
    String name = factory.getClassName().getString();
    assert typeName == null || (typeName.equals(name) && numFields == fields);
    numFields = fields;
    typeName = name;
    inc();
  }

  public int getNumberOfObjectFields() {
    return numFields;
  }

  public String getTypeName() {
    return typeName;
  }
}
