package som.interpreter.objectstorage;

import com.oracle.truffle.api.CompilerAsserts;
import com.oracle.truffle.api.CompilerDirectives.CompilationFinal;
import com.oracle.truffle.api.CompilerDirectives.TruffleBoundary;
import com.oracle.truffle.api.profiles.IntValueProfile;

import som.compiler.MixinDefinition.SlotDefinition;
import som.vmobjects.SObject;
import som.vmobjects.SObject.SImmutableObject;
import som.vmobjects.SObject.SMutableObject;


/**
 * StorageAccessors represent the concrete memory locations in the object
 * storage and provide access to them. Since the underlying storage is fixed,
 * there is only a fixed predetermined number of accessors at run time.
 * Furthermore, they are independent from the layout. {@link StorageLocation}
 * object create the connection between the {@link ObjectLayout} and a
 * {@link SlotDefinition slot's} mapping to a specific memory location.
 * The available memory locations are defined in {@link SImmutableObject} and
 * {@link SMutableObject}.
 */
public abstract class StorageAccessor {
  private static final int MAX_OBJECT_FIELDS = 50;
  private static final int MAX_PRIM_FIELDS   = 30;

  @CompilationFinal(
      dimensions = 1) private static final AbstractObjectAccessor[]                  objAccessors  =
          new AbstractObjectAccessor[MAX_OBJECT_FIELDS];
  @CompilationFinal(
      dimensions = 1) private static final AbstractPrimitiveAccessor[]               primAccessors =
          new AbstractPrimitiveAccessor[MAX_PRIM_FIELDS];

  public static AbstractObjectAccessor getObjectAccessor(final int idx) {
    assert idx < MAX_OBJECT_FIELDS
        : "Got a object slot allocated that goes beyond the currently supported. idx: "
            + idx;
    AbstractObjectAccessor result = objAccessors[idx];
    assert result != null : "Object accessors not yet initialized?";
    return result;
  }

  public static AbstractPrimitiveAccessor getPrimitiveAccessor(final int idx) {
    assert idx < MAX_OBJECT_FIELDS
        : "Got a primitive slot allocated that goes beyond the currently supported. idx: "
            + idx;
    AbstractPrimitiveAccessor result = primAccessors[idx];
    assert result != null : "Primitive accessors not yet initialized?";
    return result;
  }

  /**
   * Initialize field accessors for the mutable and immutable object classes.
   */
  @TruffleBoundary
  public static void initAccessors() {
    if (objAccessors[0] != null) {
      return;
    }

    initObjectAccessors();
    initPrimitiveAccessors();
  }

  private static void initObjectAccessors() {
    for (int i = 0; i < SObject.NUM_OBJECT_FIELDS; i++) {
      objAccessors[i] = new DirectObjectAccessor(i);
    }
    for (int i = SObject.NUM_OBJECT_FIELDS; i < MAX_OBJECT_FIELDS; i += 1) {
      objAccessors[i] = new ExtensionObjectAccessor(i);
    }
  }

  private static void initPrimitiveAccessors() {
    for (int i = 0; i < SObject.NUM_PRIMITIVE_FIELDS; i++) {
      primAccessors[i] = new DirectPrimitiveAccessor(i);
    }
    for (int i = SObject.NUM_PRIMITIVE_FIELDS; i < MAX_PRIM_FIELDS; i += 1) {
      primAccessors[i] = new ExtensionPrimitiveAccessor(i);
    }
  }

  public abstract static class AbstractObjectAccessor extends StorageAccessor {
    public abstract Object read(SObject obj);

    public abstract void write(SObject obj, Object value);
  }

  public static final class DirectObjectAccessor extends AbstractObjectAccessor {
    private final int index;

    private DirectObjectAccessor(final int index) {
      this.index = index;
    }

    @Override
    public Object read(final SObject obj) {
      return obj.readFixedObjectField(index);
    }

    @Override
    public void write(final SObject obj, final Object value) {
      assert value != null;
      obj.writeFixedObjectField(index, value);
    }
  }

  public static final class ExtensionObjectAccessor extends AbstractObjectAccessor {
    private final int extensionIndex;

    private ExtensionObjectAccessor(final int fieldIdx) {
      this.extensionIndex = fieldIdx - SObject.NUM_OBJECT_FIELDS;
    }

    @Override
    public Object read(final SObject obj) {
      return obj.getExtensionObjFields()[extensionIndex];
    }

    @Override
    public void write(final SObject obj, final Object value) {
      obj.getExtensionObjFields()[extensionIndex] = value;
    }
  }

  public abstract static class AbstractPrimitiveAccessor extends StorageAccessor {
    protected final int fieldIsSetMask;

    private AbstractPrimitiveAccessor(final int fieldIdx) {
      this.fieldIsSetMask = SObject.getPrimitiveFieldMask(fieldIdx);
    }

    public abstract long readLong(SObject obj);

    public abstract double readDouble(SObject obj);

    public abstract void write(SObject obj, long value);

    public abstract void write(SObject obj, double value);

    public final boolean isPrimitiveSet(final SObject obj) {
      CompilerAsserts.neverPartOfCompilation("should probably use the one with profile");
      return (obj.primitiveUsedMap & fieldIsSetMask) != 0;
    }

    public final boolean isPrimitiveSet(final SObject obj,
        final IntValueProfile markProfile) {
      return (markProfile.profile(obj.primitiveUsedMap) & fieldIsSetMask) != 0;
    }

    public final void markPrimAsSet(final SObject obj) {
      CompilerAsserts.neverPartOfCompilation("should probably use the one with profile");
      obj.primitiveUsedMap |= fieldIsSetMask;
    }

    public final void markPrimAsSet(final SObject obj,
        final IntValueProfile markProfile) {
      obj.primitiveUsedMap = markProfile.profile(obj.primitiveUsedMap) | fieldIsSetMask;
    }
  }

  public static final class DirectPrimitiveAccessor extends AbstractPrimitiveAccessor {
    private final int index;

    private DirectPrimitiveAccessor(final int index) {
      super(index);
      this.index = index;
    }

    @Override
    public long readLong(final SObject obj) {
      return obj.readFixedPrimitiveField(index);
    }

    @Override
    public double readDouble(final SObject obj) {
      return Double.longBitsToDouble(readLong(obj));
    }

    @Override
    public void write(final SObject obj, final long value) {
      obj.writeFixedPrimitiveField(index, value);
    }

    @Override
    public void write(final SObject obj, final double value) {
      write(obj, Double.doubleToRawLongBits(value));
    }
  }

  public static final class ExtensionPrimitiveAccessor extends AbstractPrimitiveAccessor {
    private final int extensionIndex;

    private ExtensionPrimitiveAccessor(final int fieldIdx) {
      super(fieldIdx);
      this.extensionIndex = fieldIdx - SObject.NUM_PRIMITIVE_FIELDS;
    }

    @Override
    public long readLong(final SObject obj) {
      return obj.getExtendedPrimFields()[extensionIndex];
    }

    @Override
    public double readDouble(final SObject obj) {
      return Double.longBitsToDouble(obj.getExtendedPrimFields()[extensionIndex]);
    }

    @Override
    public void write(final SObject obj, final long value) {
      obj.getExtendedPrimFields()[extensionIndex] = value;
    }

    @Override
    public void write(final SObject obj, final double value) {
      obj.getExtendedPrimFields()[extensionIndex] = Double.doubleToRawLongBits(value);
    }
  }
}
