/*
    This file is part of the iText (R) project.
    Copyright (c) 1998-2026 Apryse Group NV
    Authors: Apryse Software.

    This program is offered under a commercial and under the AGPL license.
    For commercial licensing, contact us at https://itextpdf.com/sales.  For AGPL licensing, see below.

    AGPL licensing:
    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.itextpdf.html2pdf.attach.impl.layout;

import com.itextpdf.layout.IPropertyContainer;
import com.itextpdf.layout.element.AbstractElement;
import com.itextpdf.layout.element.IBlockElement;
import com.itextpdf.layout.element.IElement;
import com.itextpdf.layout.element.ILeafElement;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.BorderRadius;
import com.itextpdf.layout.properties.FloatPropertyValue;
import com.itextpdf.layout.properties.Property;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.renderer.IRenderer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A {@link Span} is an inline container element that can hold {@link Text}, other {@link Span}s,
 * and {@link ILeafElement} children.
 *
 * <p>
 * Unlike {@link Text}, {@code Span} is not a leaf element. It is flattened
 * into its leaf descendants before they reach the layout tree.
 */
public class Span extends AbstractElement<Span> {

    private static final Set<Integer> SIDE_SPECIFIC_BOX_MODEL_PROPERTIES = new HashSet<>(Arrays.asList(
            Property.MARGIN_LEFT, Property.MARGIN_RIGHT,
            Property.PADDING_LEFT, Property.PADDING_RIGHT,
            Property.PADDING_TOP, Property.PADDING_BOTTOM,
            Property.BORDER_LEFT, Property.BORDER_RIGHT,
            Property.BORDER_TOP_LEFT_RADIUS, Property.BORDER_TOP_RIGHT_RADIUS,
            Property.BORDER_BOTTOM_LEFT_RADIUS, Property.BORDER_BOTTOM_RIGHT_RADIUS
    ));

    private static final Set<Integer> POSITION_PROPERTIES = new HashSet<>(Arrays.asList(
            Property.POSITION, Property.TOP, Property.BOTTOM, Property.LEFT, Property.RIGHT,
            Property.FLOAT, Property.CLEAR
    ));

    private static final Set<Integer> OUTER_OVERWRITE_PROPERTIES =  new HashSet<>(Arrays.asList(
            Property.PADDING_TOP, Property.PADDING_BOTTOM
    ));

    /**
     * Creates an empty {@link Span}.
     */
    public Span() {
        // Default constructor
    }

    /**
     * A span has no renderer. It is flattened into its leaf elements before layout.
     *
     * @throws UnsupportedOperationException always
     */
    @Override
    protected IRenderer makeNewRenderer() {
        throw new UnsupportedOperationException("Span has no renderer; it is flattened into its leaf elements.");
    }

    /**
     * Adds a {@link Text} child to this span.
     *
     * @param text the text element to add
     *
     * @return this {@link Span} element
     */
    public Span add(Text text) {
        childElements.add(text);
        return this;
    }

    /**
     * Adds an {@link ILeafElement} child to this span.
     *
     * @param element the leaf element to add
     *
     * @return this {@link Span} element
     */
    public Span add(ILeafElement element) {
        childElements.add(element);
        return this;
    }

    /**
     * Adds a nested {@link Span} child to this span.
     *
     * @param span the child span to add
     *
     * @return this {@link Span} element
     */
    public Span add(Span span) {
        childElements.add(span);
        return this;
    }

    /**
     * Adds an {@link IBlockElement} child to this span.
     *
     * @param element the block element to add
     *
     * @return this {@link Span} element
     */
    public Span add(IBlockElement element) {
        childElements.add(element);
        return this;
    }

    /**
     * Replaces a child element in {@link #childElements}, searching nested spans as well.
     *
     * @param old         the child to replace
     * @param replacement the element to replace with
     *
     * @return {@code true} if {@code old} was found and replaced; {@code false} otherwise
     */
    public boolean replaceChild(IElement old, IElement replacement) {
        int idx = childElements.indexOf(old);
        if (idx >= 0) {
            childElements.set(idx, replacement);
            return true;
        }

        for (IElement child : childElements) {
            if (child instanceof Span && ((Span) child).replaceChild(old, replacement)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Resolves this span's own properties to all leaf elements.
     */
    public void resolve() {
        insertEmptyPlaceholders();

        List<IElement> leaves = new ArrayList<>();
        final boolean hasText = collectLeafElements(childElements, leaves);

        if (leaves.isEmpty()) {
            return;
        }

        // Build the cascade property maps
        Map<Integer, Object> cascadeProps = new LinkedHashMap<>();
        // These also apply to inline blocks
        Map<Integer, Object> notInheritedCascadeProps = new LinkedHashMap<>();
        Map<Integer, Object> backgroundProps = new LinkedHashMap<>();
        Map<Integer, Object> positionProps = new LinkedHashMap<>();
        for (Map.Entry<Integer, Object> entry : properties.entrySet()) {
            int key = entry.getKey();
            if (SIDE_SPECIFIC_BOX_MODEL_PROPERTIES.contains(key)) {
                continue;
            }
            if (POSITION_PROPERTIES.contains(key)) {
                positionProps.put(key, entry.getValue());
            } else if (key == Property.BACKGROUND || key == Property.BACKGROUND_IMAGE) {
                backgroundProps.put(key, entry.getValue());
            } else {
                cascadeProps.put(key, entry.getValue());
                if (!Property.isPropertyInherited(key)) {
                    notInheritedCascadeProps.put(key, entry.getValue());
                }
            }
        }

        FloatPropertyValue isFloat = this.<FloatPropertyValue>getProperty(Property.FLOAT);
        final boolean thisSpanIsFloating = isFloat != null && !FloatPropertyValue.NONE.equals(isFloat);
        // Apply properties to leaves
        for (IElement leaf : leaves) {
            // Apply position/float/etc. to all leaves that don't already carry a POSITION
            // value from an inner span. If an inner span declared its own position:relative
            // (with its own top/bottom/left/right), those offsets take priority and the outer
            // span's offsets must not mix in — leaving the axis unspecified by the inner span
            // would let the outer's value reach the inner leaf for that axis (e.g. outer has
            // top:10px and inner has bottom:20px → outer's top must not reach the inner leaf).
            // Leaves with no POSITION set inherit the outer span's position normally.
            if (!leaf.hasProperty(Property.POSITION)) {
                applyIfAbsent(leaf, positionProps);
            }

            // 1. Other blocks manage all their own styles.
            // 2. Inline blocks get the span's decorations, but not the inherited ones,
            // since they manage their own inherited styles.
            // 3. Decorations of a span with text stay with its text. Its inline box is text sized,
            // so it must not paint over an inline block's whole box.
            // Only a span without text passes them to its inline blocks.
            final boolean inlineBlock = isInlineBlock(leaf);
            if (!(leaf instanceof ILeafElement) && (!inlineBlock || hasText)) {
                continue;
            }

            applyIfAbsent(leaf, inlineBlock ? notInheritedCascadeProps : cascadeProps);

            // Apply background to leaves, respecting inline vs block/float outer-span semantics:
            //   - If this span is itself floating, it creates a block-level box whose background
            //     covers all content, including contained inner floats → apply to all leaves.
            //   - If this span is inline, its background only paints its own inline boxes and
            //     must not reach floated children → skip leaves that are themselves floating.
            if (thisSpanIsFloating) {
                applyIfAbsent(leaf, backgroundProps);
            } else {
                FloatPropertyValue leafFloat = leaf.<FloatPropertyValue>getProperty(Property.FLOAT);
                boolean leafIsFloating = leafFloat != null && !FloatPropertyValue.NONE.equals(leafFloat);
                if (!leafIsFloating) {
                    applyIfAbsent(leaf, backgroundProps);
                }
            }

            // OUTER_OVERWRITE_PROPERTIES (padding top/bottom): apply outer's value only when
            // the leaf has no padding set, or when the existing value is exactly 0pt.
            for (int prop : OUTER_OVERWRITE_PROPERTIES) {
                UnitValue outerValue = this.<UnitValue>getOwnProperty(prop);
                if (outerValue == null) {
                    continue;
                }
                UnitValue existingValue = leaf.<UnitValue>getProperty(prop);
                boolean leafHasNoPadding = existingValue == null
                        || (existingValue.isPointValue() && existingValue.getValue() == 0f);
                if (leafHasNoPadding) {
                    leaf.setProperty(prop, outerValue);
                }
            }
        }

        // The side properties go to the first and last inline element (text or inline block).
        // Skip trailing line break Text nodes when choosing the
        // last leaf, so PADDING_RIGHT / BORDER_RIGHT land on the last real content leaf
        // rather than on a line break element that renders on the next line.
        // The first leaf is NOT adjusted: when a span begins with <br> the left padding
        // and border belong on that line break element, not on the next content
        // element.
        IElement first = null;
        IElement last = null;
        for (IElement leaf : leaves) {
            if (isInlineContent(leaf)) {
                if (first == null) {
                    first = leaf;
                }
                if (!isLineBreakText(leaf)) {
                    last = leaf;
                }
            }
        }
        if (first == null) {
            return;
        }
        if (last == null) {
            last = first;
        }

        // Additive left/right margin and padding on first and last leaves
        accumulateUnitValue(first, Property.MARGIN_LEFT);
        accumulateUnitValue(last, Property.MARGIN_RIGHT);
        accumulateUnitValue(first, Property.PADDING_LEFT);
        accumulateUnitValue(last, Property.PADDING_RIGHT);

        // Apply side borders on first and last leaves.
        applyOwnIfAbsent(first, Property.BORDER_LEFT);
        applyOwnIfAbsent(first, Property.BORDER_TOP_LEFT_RADIUS);
        applyOwnIfAbsent(first, Property.BORDER_BOTTOM_LEFT_RADIUS);

        applyOwnIfAbsent(last, Property.BORDER_RIGHT);
        applyOwnIfAbsent(last, Property.BORDER_TOP_RIGHT_RADIUS);
        applyOwnIfAbsent(last, Property.BORDER_BOTTOM_RIGHT_RADIUS);
    }

    /**
     * Returns a flat ordered list of all direct and nested element children including blocks.
     *
     * @return all contained elements, flattened
     */
    public List<IPropertyContainer> getElements() {
        List<IPropertyContainer> result = new ArrayList<>();
        for (IElement child : childElements) {
            if (child instanceof Span) {
                result.addAll(((Span) child).getElements());
            } else {
                result.add(child);
            }
        }

        FloatPropertyValue floatVal = this.<FloatPropertyValue>getOwnProperty(Property.FLOAT);
        if (FloatPropertyValue.RIGHT.equals(floatVal)) {
            Collections.reverse(result);
        }
        return result;
    }

    /**
     * Inserts placeholder {@link Text} nodes at the start and/or end of this span's child list.
     */
    private void insertEmptyPlaceholders() {
        final boolean firstIsSpan = !childElements.isEmpty() && childElements.get(0) instanceof Span;

        int lastNonBreakIdx = getLastNonBreak(childElements);
        final boolean lastNonBreakIsSpan = lastNonBreakIdx >= 0
                && childElements.get(lastNonBreakIdx) instanceof Span;

        // A placeholder is needed when the outer span has a side-specific box-model property
        // that would land wrongly on the inner span's first/last leaf:
        final boolean placeholderInBeginning =
                (firstIsSpan && hasNonZeroPadding(Property.PADDING_LEFT))
                        || (firstIsSpan && borderConflict(Property.BORDER_LEFT, (Span) childElements.get(0)));
        final boolean placeholderInEnd = lastNonBreakIsSpan
                && (hasNonZeroPadding(Property.PADDING_RIGHT)
                        || borderConflict(Property.BORDER_RIGHT, (Span) childElements.get(lastNonBreakIdx)));

        // Empty Text elements would take the wrong width and make an inherited border radius look wrong,
        // so no placeholder is created when the outer span has a border radius. It's a compromise.
        final boolean outerHasLeftBorderRadius =
                this.<BorderRadius>getOwnProperty(Property.BORDER_TOP_LEFT_RADIUS) != null
                        || this.<BorderRadius>getOwnProperty(Property.BORDER_TOP_RIGHT_RADIUS) != null;
        final boolean outerHasRightBorderRadius =
                this.<BorderRadius>getOwnProperty(Property.BORDER_BOTTOM_LEFT_RADIUS) != null
                        || this.<BorderRadius>getOwnProperty(Property.BORDER_BOTTOM_RIGHT_RADIUS) != null;
        if (firstIsSpan && placeholderInBeginning && !outerHasLeftBorderRadius) {
            childElements.add(0, new Text(""));
        }
        if (lastNonBreakIsSpan && placeholderInEnd && !outerHasRightBorderRadius) {
            insertRightPlaceholderInto(childElements, new Text(""));
        }
    }

    private boolean hasNonZeroPadding(int property) {
        UnitValue val = this.<UnitValue>getOwnProperty(property);
        return val != null && val.getValue() != 0f;
    }

    private boolean borderConflict(int borderProp, Span childSpan) {
        return this.<Object>getOwnProperty(borderProp) != null && childSpan.<Object>getOwnProperty(borderProp) != null;
    }

    private static void applyIfAbsent(IPropertyContainer target, Map<Integer, Object> props) {
        for (Map.Entry<Integer, Object> entry : props.entrySet()) {
            if (!target.hasProperty(entry.getKey())) {
                target.setProperty(entry.getKey(), entry.getValue());
            }
        }
    }

    private void accumulateUnitValue(IPropertyContainer target, int property) {
        UnitValue contribution = this.<UnitValue>getOwnProperty(property);
        if (contribution == null || contribution.isPercentValue()) {
            // Percent values cannot be safely summed; keep existing.
            return;
        }
        UnitValue existing = target.<UnitValue>getProperty(property);
        if (existing != null && existing.isPercentValue()) {
            // Percent values cannot be safely summed; keep existing.
            return;
        }

        final float base = existing != null ? existing.getValue() : 0f;
        target.setProperty(property, UnitValue.createPointValue(base + contribution.getValue()));
    }

    private void applyOwnIfAbsent(IPropertyContainer target, int property) {
        if (!target.hasProperty(property)) {
            Object value = this.<Object>getOwnProperty(property);
            if (value != null) {
                target.setProperty(property, value);
            }
        }
    }

    private static void insertRightPlaceholderInto(List<IElement> children, Text placeholder) {
        final int lastNonBreak = getLastNonBreak(children);

        // If that element is a Span, recurse into it
        // so the placeholder ends up on the correct line in the renderer output.
        if (lastNonBreak >= 0 && children.get(lastNonBreak) instanceof Span) {
            Span lastSpan = (Span) children.get(lastNonBreak);
            insertRightPlaceholderInto(lastSpan.childElements, placeholder);
        } else {
            children.add(lastNonBreak + 1, placeholder);
        }
    }

    private static int getLastNonBreak(List<IElement> children) {
        int lastNonBreak = children.size() - 1;
        while (lastNonBreak >= 0 && isLineBreakText(children.get(lastNonBreak))) {
            lastNonBreak--;
        }
        return lastNonBreak;
    }

    private static boolean isLineBreakText(IElement element) {
        if (!(element instanceof Text)) {
            return false;
        }
        String text = ((Text) element).getText();
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '\n' && c != '\r') {
                return false;
            }
        }
        return true;
    }

    private static boolean isInlineContent(IElement element) {
        return !(element instanceof IBlockElement) || isInlineBlock(element);
    }

    private static boolean isInlineBlock(IElement element) {
        return element instanceof IBlockElement
                && Boolean.TRUE.equals(element.<Boolean>getProperty(Html2PdfProperty.INLINE_BLOCK));
    }

    private static boolean collectLeafElements(List<IElement> children, List<IElement> result) {
        boolean hasText = false;
        for (IElement child : children) {
            if (child instanceof Span) {
                hasText |= collectLeafElements(((Span) child).childElements, result);
            } else if (child instanceof ILeafElement || child instanceof IBlockElement) {
                result.add(child);
                hasText |= child instanceof ILeafElement;
            }
        }

        return hasText;
    }

}
