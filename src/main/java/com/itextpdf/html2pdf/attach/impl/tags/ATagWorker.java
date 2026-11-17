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

import com.itextpdf.html2pdf.attach.ProcessorContext;
import com.itextpdf.html2pdf.attach.impl.layout.RunningElement;
import com.itextpdf.html2pdf.attach.impl.tags.util.ATagUtil;
import com.itextpdf.html2pdf.attach.util.LinkHelper;
import com.itextpdf.html2pdf.html.AttributeConstants;
import com.itextpdf.layout.IPropertyContainer;
import com.itextpdf.layout.element.Div;
import com.itextpdf.layout.element.IBlockElement;
import com.itextpdf.layout.element.IElement;
import com.itextpdf.layout.properties.FloatPropertyValue;
import com.itextpdf.layout.properties.Property;
import com.itextpdf.layout.properties.Transform;
import com.itextpdf.styledxmlparser.node.IElementNode;

import java.util.HashSet;
import java.util.List;
import java.util.Set;


/**
 * TagWorker class for the {@code a} element.
 */
public class ATagWorker extends SpanTagWorker {

    /**
     * Creates a new {@link ATagWorker} instance.
     *
     * @param element the element
     * @param context the context
     */
    public ATagWorker(IElementNode element, ProcessorContext context) {
        super(element, context);
    }

    /* (non-Javadoc)
     * @see com.itextpdf.html2pdf.attach.impl.tags.SpanTagWorker#processEnd(com.itextpdf.html2pdf.html.node.IElementNode, com.itextpdf.html2pdf.attach.ProcessorContext)
     */
    @Override
    public void processEnd(IElementNode element, ProcessorContext context) {
        super.processEnd(element, context);

        List<IPropertyContainer> elements = getAllElements();
        String url = element.getAttribute(AttributeConstants.HREF);
        if (url != null) {
            String anchorLink = element.getAttribute(AttributeConstants.HREF);
            String baseUri = context.getBaseUri();
            String modifiedUrl = ATagUtil.resolveAnchorLink(anchorLink, baseUri);

            for (IPropertyContainer containerElement : elements) {
                if (containerElement instanceof RunningElement) {
                    continue;
                }
                if (containerElement instanceof IBlockElement) {
                    Div simulatedDiv = new Div();
                    Transform cssTransform = containerElement.<Transform>getProperty(Property.TRANSFORM);
                    if (cssTransform != null) {
                        containerElement.deleteOwnProperty(Property.TRANSFORM);
                        simulatedDiv.setProperty(Property.TRANSFORM, cssTransform);
                    }
                    FloatPropertyValue floatPropVal = containerElement.<FloatPropertyValue>getProperty(Property.FLOAT);
                    if (floatPropVal != null) {
                        containerElement.deleteOwnProperty(Property.FLOAT);
                        simulatedDiv.setProperty(Property.FLOAT, floatPropVal);
                    }
                    simulatedDiv.add((IBlockElement) containerElement);
                    String display = childrenDisplayMap.remove(containerElement);
                    if (display != null) {
                        childrenDisplayMap.put(simulatedDiv, display);
                    }
                    getSpan().replaceChild((IElement) containerElement, simulatedDiv);
                }
                LinkHelper.applyLinkAnnotation(containerElement, modifiedUrl, context, element);
            }
        }

        if (!elements.isEmpty()) {
            String name = element.getAttribute(AttributeConstants.NAME);
            IPropertyContainer firstElement = elements.get(0);
            Set<Object> existingDestinations = firstElement.<Set<Object>>getProperty(Property.DESTINATION);
            if (existingDestinations == null) {
                existingDestinations = new HashSet<>();
            }
            existingDestinations.add(name);
            firstElement.setProperty(Property.DESTINATION, existingDestinations);
            firstElement.setProperty(Property.ID, name);
        }
    }
}
