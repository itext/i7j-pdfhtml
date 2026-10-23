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
package com.itextpdf.html2pdf.attach.impl;

import com.itextpdf.commons.actions.sequence.SequenceId;

/**
 * Handler for a general identifier.
 *
 * <p>
 * Only for internal usage.
 */
public final class SequenceIdHandler {
    private SequenceId sequenceId;

    /**
     * Instantiates a new {@link SequenceIdHandler} instance.
     */
    public SequenceIdHandler() {
        // do nothing
    }

    /**
     * Gets the stored general identifier.
     *
     * <p>
     * Only for internal usage.
     *
     * @return the stored general identifier
     */
    public SequenceId getSequenceId() {
        return sequenceId;
    }

    void setSequenceId(SequenceId sequenceId) {
        this.sequenceId = sequenceId;
    }
}
