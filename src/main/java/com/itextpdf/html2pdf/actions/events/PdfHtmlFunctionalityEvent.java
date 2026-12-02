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
package com.itextpdf.html2pdf.actions.events;

import com.itextpdf.commons.actions.AbstractProductFunctionalityITextEvent;
import com.itextpdf.commons.actions.sequence.SequenceId;
import com.itextpdf.html2pdf.actions.data.PdfHtmlProductData;

/**
 * Class represents functionality events registered in iText pdfHTML module.
 */
public final class PdfHtmlFunctionalityEvent extends AbstractProductFunctionalityITextEvent {
    private static final String DISPLAY_FLEX_FUNCTIONALITY_NAME = "CSS 'flex' style";
    private static final String DISPLAY_GRID_FUNCTIONALITY_NAME = "CSS 'grid' style";
    private static final String TAG_STYLE_FUNCTIONALITY_NAME = "HTML 'style' tag";
    private static final String FUNCTIONALITIES_INFORMATION =
            "some HTML/CSS capabilities aren't available in markdown2pdf";

    private PdfHtmlFunctionalityEvent(SequenceId sequenceId, String functionalityName, String functionalityInfo) {
        super(sequenceId, PdfHtmlProductData.getInstance(), functionalityName, functionalityInfo);
    }

    /**
     * Creates a CSS 'flex' style event which is associated with a general identifier.
     *
     * @param sequenceId is an identifier associated with the event
     *
     * @return the CSS 'flex' style event
     */
    public static PdfHtmlFunctionalityEvent createDisplayFlexFunctionalityEvent(SequenceId sequenceId) {
        return new PdfHtmlFunctionalityEvent(sequenceId, DISPLAY_FLEX_FUNCTIONALITY_NAME, FUNCTIONALITIES_INFORMATION);
    }

    /**
     * Creates a CSS 'grid' style event which is associated with a general identifier.
     *
     * @param sequenceId is an identifier associated with the event
     *
     * @return the CSS 'grid' style event
     */
    public static PdfHtmlFunctionalityEvent createDisplayGridFunctionalityEvent(SequenceId sequenceId) {
        return new PdfHtmlFunctionalityEvent(sequenceId, DISPLAY_GRID_FUNCTIONALITY_NAME, FUNCTIONALITIES_INFORMATION);
    }

    /**
     * Creates an HTML 'style' tag event which is associated with a general identifier.
     *
     * @param sequenceId is an identifier associated with the event
     *
     * @return the HTML 'style' tag event
     */
    public static PdfHtmlFunctionalityEvent createTagStyleFunctionalityEvent(SequenceId sequenceId) {
        return new PdfHtmlFunctionalityEvent(sequenceId, TAG_STYLE_FUNCTIONALITY_NAME, FUNCTIONALITIES_INFORMATION);
    }
}
