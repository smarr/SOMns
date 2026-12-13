/**
 * Copyright (c) 2013 Stefan Marr, stefan.marr@vub.ac.be
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package som.interpreter.nodes;

import java.lang.reflect.Field;
import java.util.Arrays;

import com.oracle.truffle.api.CompilerDirectives.CompilationFinal;
import com.oracle.truffle.api.TruffleOptions;
import com.oracle.truffle.api.dsl.TypeSystemReference;
import com.oracle.truffle.api.frame.FrameDescriptor;
import com.oracle.truffle.api.instrumentation.InstrumentableNode.WrapperNode;
import com.oracle.truffle.api.instrumentation.Tag;
import com.oracle.truffle.api.nodes.Node;
import com.oracle.truffle.api.source.SourceSection;

import bd.inlining.ScopeAdaptationVisitor;
import bd.inlining.nodes.ScopeReference;
import bd.inlining.nodes.WithSource;
import som.interpreter.Types;
import tools.dym.Tags;


@TypeSystemReference(Types.class)
public abstract class SOMNode extends Node implements ScopeReference, WithSource {

  @CompilationFinal protected SourceSection sourceSection;

  @Override
  @SuppressWarnings("unchecked")
  public final <T extends Node> T initialize(final SourceSection sourceSection) {
    assert sourceSection != null;
    assert this.sourceSection == null : "sourceSection should only be set once";
    this.sourceSection = sourceSection;
    onInitialize(sourceSection);
    return (T) this;
  }

  protected void onInitialize(final SourceSection sourceSection) {}

  @Override
  public SourceSection getSourceSection() {
    return sourceSection;
  }

  /**
   * A work around for restrictions in Truffle's guard DSL.
   */
  public SOMNode getThis() {
    return this;
  }

  /**
   * This method is called by a visitor to adjust nodes that access lexical
   * elements such as locals or arguments. This is necessary after changes in
   * the scope tree. This can be caused by method splitting to obtain
   * independent copies, or inlining of blocks to adjust context levels.
   *
   * <p>
   * When such changes occurred, all blocks within that tree need to be adjusted.
   */
  @Override
  public void replaceAfterScopeChange(final ScopeAdaptationVisitor inliner) {
    // do nothing!
    // only a small subset of nodes needs to implement this method.
    // Most notably, nodes using FrameSlots, and block nodes with method
    // nodes.
    assert assertNodeHasNoFrameSlots();
  }

  private static Field[] getAllFields(final Class<? extends Object> clazz) {
    Field[] declaredFields = clazz.getDeclaredFields();
    if (clazz.getSuperclass() != null) {
      return concatArrays(getAllFields(clazz.getSuperclass()), declaredFields);
    }
    return declaredFields;
  }

  private static <T> T[] concatArrays(final T[] first, final T[] second) {
    T[] result = Arrays.copyOf(first, first.length + second.length);
    System.arraycopy(second, 0, result, first.length, second.length);
    return result;
  }

  private boolean assertNodeHasNoFrameSlots() {
    if (TruffleOptions.AOT) {
      return true;
    }

    if (this.getClass().desiredAssertionStatus()) {
      for (Field f : getAllFields(getClass())) {
        // This used to check for the use of FrameSlot,
        // but it's gone now from Truffle, so use FrameDescriptor as a proxy
        assert f.getType() != FrameDescriptor.class;
        if (f.getType() == FrameDescriptor.class) {
          return false;
        }
      }
    }
    return true;
  }

  @SuppressWarnings("unchecked")
  public static <T extends Node> T unwrapIfNecessary(final T node) {
    if (node instanceof WrapperNode) {
      return (T) ((WrapperNode) node).getDelegateNode();
    } else {
      return node;
    }
  }

  public static Node getParentIgnoringWrapper(final Node node) {
    assert !(node instanceof WrapperNode)
        : "A correct usage will not see nodes that are wrappers. This is to detect bugs";

    Node parent = node.getParent();
    if (parent instanceof WrapperNode) {
      return parent.getParent();
    } else {
      return parent;
    }
  }

  public boolean hasTag(final Class<? extends Tag> tag) {
    return tag == Tags.AnyNode.class;
  }
}
