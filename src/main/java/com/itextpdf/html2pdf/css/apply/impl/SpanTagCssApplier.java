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
package com.itextpdf.html2pdf.css.apply.impl;

import com.itextpdf.html2pdf.attach.ITagWorker;
import com.itextpdf.html2pdf.attach.ProcessorContext;
import com.itextpdf.html2pdf.attach.impl.tags.SpanTagWorker;
import com.itextpdf.html2pdf.css.CssConstants;
import com.itextpdf.html2pdf.css.apply.ICssApplier;
import com.itextpdf.html2pdf.css.apply.util.BackgroundApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.BorderStyleApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.FloatApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.FontStyleApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.HyphenationApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.MarginApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.OpacityApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.OutlineApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.PaddingApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.PositionApplierUtil;
import com.itextpdf.html2pdf.css.apply.util.VerticalAlignmentApplierUtil;
import com.itextpdf.html2pdf.attach.impl.layout.Span;
import com.itextpdf.layout.IPropertyContainer;
import com.itextpdf.styledxmlparser.node.IStylesContainer;

import java.util.Map;

/**
 * {@link ICssApplier} implementation for Span elements.
 */
public class SpanTagCssApplier implements ICssApplier {

    @Override
    public void apply(ProcessorContext context, IStylesContainer stylesContainer, ITagWorker tagWorker) {
        SpanTagWorker spanTagWorker = (SpanTagWorker) tagWorker;
        Span span = spanTagWorker.getSpan();
        Map<String, String> cssStyles = stylesContainer.getStyles();

        boolean isDisplayContents = CssConstants.CONTENTS.equals(cssStyles.get(CssConstants.DISPLAY));

        applyChildElementStyles(span, cssStyles, context, stylesContainer);
        VerticalAlignmentApplierUtil.applyVerticalAlignmentForInlines(cssStyles, context, stylesContainer,
                spanTagWorker.getAllElements());

        // display:contents generates no box - skip all visual box properties.
        if (!isDisplayContents) {
            BackgroundApplierUtil.applyBackground(cssStyles, context, span);
            OutlineApplierUtil.applyOutlines(cssStyles, context, span);
            applyMarginsPaddingsBordersStyles(span, cssStyles, context);
        }

        // Cascade all applied properties to leaf descendants.
        span.resolve();
    }

    /**
     * Applies the text related styles to the element.
     *
     * @param element the element to apply the styles to
     * @param css the CSS mapping
     * @param context the processor context
     * @param stylesContainer the styles container
     */
    protected void applyChildElementStyles(IPropertyContainer element, Map<String, String> css,
                                           ProcessorContext context, IStylesContainer stylesContainer) {
        FontStyleApplierUtil.applyFontStyles(css, context, stylesContainer, element);
        HyphenationApplierUtil.applyHyphenation(css, context, stylesContainer, element);
        PositionApplierUtil.applyPosition(css, context, element);
        FloatApplierUtil.applyFloating(css, context, element);
        OpacityApplierUtil.applyOpacity(css, context, element);
    }

    /**
     * Applies margins, paddings and borders to the element. These are not applied when {@code display: contents}
     * is set.
     *
     * @param element the element to apply the styles to
     * @param css the CSS mapping
     * @param context the processor context
     */
    protected void applyMarginsPaddingsBordersStyles(IPropertyContainer element, Map<String, String> css,
                                                     ProcessorContext context) {
        MarginApplierUtil.applyMargins(css, context, element);
        PaddingApplierUtil.applyPaddings(css, context, element);
        BorderStyleApplierUtil.applyBorders(css, context, element);
    }
}
