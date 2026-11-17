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
package com.itextpdf.html2pdf.attach.impl.tags;

import com.itextpdf.html2pdf.attach.ITagWorker;
import com.itextpdf.html2pdf.attach.ProcessorContext;
import com.itextpdf.html2pdf.attach.impl.layout.Html2PdfProperty;
import com.itextpdf.html2pdf.attach.util.AccessiblePropHelper;
import com.itextpdf.html2pdf.attach.util.WaitingInlineElementsHelper;
import com.itextpdf.html2pdf.css.CssConstants;
import com.itextpdf.layout.IPropertyContainer;
import com.itextpdf.layout.element.IBlockElement;
import com.itextpdf.layout.element.IElement;
import com.itextpdf.layout.element.ILeafElement;
import com.itextpdf.html2pdf.attach.impl.layout.Span;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.tagging.IAccessibleElement;
import com.itextpdf.styledxmlparser.node.IElementNode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TagWorker class for the {@code span} tag.
 */
public class SpanTagWorker implements ITagWorker, IDisplayAware {

    /** The layout level span element that holds the children in tree form. */
    private final Span span;

    // TODO DEVSIX-2445. Ideally, this should be refactored. For now, I don't see a beautiful way
    //  of passing this information to other workers.
    // Also, we probably should wait a bit until the display support is more or less stable
    Map<IPropertyContainer, String> childrenDisplayMap = new HashMap<>();

    /** The helper object for waiting inline elements. */
    private WaitingInlineElementsHelper inlineHelper;

    /** The display value. */
    private final String display;

    /** The text-transform value. */
    private final String textTransform;

    /**
     * Creates a new {@link SpanTagWorker} instance.
     *
     * @param element the element
     * @param context the processor context
     */
    public SpanTagWorker(IElementNode element, ProcessorContext context) {
        span = new Span();
        Map<String, String> styles = element.getStyles();
        inlineHelper = new WaitingInlineElementsHelper(styles == null ? null : styles.get(CssConstants.WHITE_SPACE), styles == null ? null : styles.get(CssConstants.TEXT_TRANSFORM));
        display = styles == null ? null : styles.get(CssConstants.DISPLAY);
        textTransform = styles == null ? null : styles.get(CssConstants.TEXT_TRANSFORM);
    }

    /* (non-Javadoc)
     * @see com.itextpdf.html2pdf.attach.ITagWorker#processEnd(com.itextpdf.html2pdf.html.node.IElementNode, com.itextpdf.html2pdf.attach.ProcessorContext)
     */
    @Override
    public void processEnd(IElementNode element, ProcessorContext context) {
        if (inlineHelper.getWaitingLeaves().isEmpty() && span.getChildren().isEmpty()) {
            inlineHelper.add("");
        }
        flushInlineHelper();

        for (IPropertyContainer elem : span.getElements()) {
            if (elem instanceof IAccessibleElement) {
                AccessiblePropHelper.trySetLangAttribute((IAccessibleElement) elem, element);
            }
        }
    }

    /* (non-Javadoc)
     * @see com.itextpdf.html2pdf.attach.ITagWorker#processContent(java.lang.String, com.itextpdf.html2pdf.attach.ProcessorContext)
     */
    @Override
    public boolean processContent(String content, ProcessorContext context) {
        inlineHelper.add(content);
        return true;
    }

    /* (non-Javadoc)
     * @see com.itextpdf.html2pdf.attach.ITagWorker#processTagChild(com.itextpdf.html2pdf.attach.ITagWorker, com.itextpdf.html2pdf.attach.ProcessorContext)
     */
    @Override
    public boolean processTagChild(ITagWorker childTagWorker, ProcessorContext context) {
        IPropertyContainer element = childTagWorker.getElementResult();
        if (element instanceof ILeafElement) {
            flushInlineHelper();
            span.add((ILeafElement) element);
            return true;
        } else if (childTagWorker instanceof SpanTagWorker) {
            flushInlineHelper();
            span.add(((SpanTagWorker) childTagWorker).span);
            childrenDisplayMap.putAll(((SpanTagWorker) childTagWorker).childrenDisplayMap);
            return true;
        } else if (element instanceof IBlockElement) {
            if (childTagWorker instanceof IDisplayAware) {
                String display = ((IDisplayAware) childTagWorker).getDisplay();
                childrenDisplayMap.put(element, display);
                element.setProperty(Html2PdfProperty.INLINE_BLOCK, CssConstants.INLINE_BLOCK.equals(display));
            }
            flushInlineHelper();
            span.add((IBlockElement) element);
            return true;
        }

        return false;
    }

    /**
     * Gets all the elements in the span.
     *
     * @return a list of elements
     */
    public List<IPropertyContainer> getAllElements() {
        return span.getElements();
    }

    /**
     * Gets the span's own leaf elements.
     *
     * @return the own leaf elements
     *
     * @deprecated use {@link #getAllElements()} instead.
     */
    @Deprecated
    public List<IPropertyContainer> getOwnLeafElements() {
        List<IPropertyContainer> ownLeafElements = new ArrayList<>();
        for (IElement child : span.getChildren()) {
            if (child instanceof ILeafElement) {
                ownLeafElements.add(child);
            }
        }

        return ownLeafElements;
    }

    /**
     * Returns the {@link Span} layout element that this worker built.
     *
     * @return the span element
     */
    public Span getSpan() {
        return span;
    }

    /* (non-Javadoc)
     * @see com.itextpdf.html2pdf.attach.ITagWorker#getElementResult()
     */
    @Override
    public IPropertyContainer getElementResult() {
        return getSpan();
    }

    /* (non-Javadoc)
     * @see com.itextpdf.html2pdf.attach.impl.tags.IDisplayAware#getDisplay()
     */
    @Override
    public String getDisplay() {
        return display;
    }

    /**
     * The child shall be one from {@link #getAllElements()} list.
     */
    String getElementDisplay(IPropertyContainer child) {
        return childrenDisplayMap.get(child);
    }

    /**
     * Flushes the waiting leaf elements into the span tree.
     */
    private void flushInlineHelper() {
        Collection<IElement> waitingLeaves = inlineHelper.getWaitingLeaves();
        setCapitalizeProperty(waitingLeaves);
        for (IElement leaf : waitingLeaves) {
            if (leaf instanceof ILeafElement) {
                span.add((ILeafElement) leaf);
            } else if (leaf instanceof IBlockElement) {
                span.add((IBlockElement) leaf);
            }
        }
        inlineHelper.clearWaitingLeaves();
    }

    /**
     * Sets property that indicates whether the element should be capitalized, for {@link Text} elements only.
     *
     * @param elements elements to which properties will be added
     */
    private void setCapitalizeProperty(Collection<IElement> elements) {
        for (IElement iElement : elements) {
            if (iElement instanceof Text) {
                if (!iElement.hasOwnProperty(Html2PdfProperty.CAPITALIZE_ELEMENT)
                        && CssConstants.CAPITALIZE.equals(textTransform)) {
                    iElement.setProperty(Html2PdfProperty.CAPITALIZE_ELEMENT, true);
                } else {
                    iElement.setProperty(Html2PdfProperty.CAPITALIZE_ELEMENT, false);
                }
            }
        }
    }
}
