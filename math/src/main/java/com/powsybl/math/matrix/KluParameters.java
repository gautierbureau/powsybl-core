/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.math.matrix;

import com.powsybl.math.AbstractMathNative;

import java.util.Objects;

/**
 * The parameters of the KLU decomposition of a {@link SparseMatrix}: see {@link SparseMatrix#setKluParameters}. A
 * matrix without parameters takes the defaults of the process, those of {@link #setDefaults}, or else those of the
 * native library, which are the ones of a new {@code KluParameters}.
 *
 * @author Gautier Bureau {@literal <gautier.bureau at rte-france.com>}
 */
public class KluParameters {

    /** The fill-reducing order of each block of the block triangular form. */
    public enum Ordering {
        /** Approximate minimum degree. */
        AMD,
        /** Column approximate minimum degree, an order of A^T A. */
        COLAMD,
        /**
         * The greedy minimum fill (Tinney's scheme 3) or AMD, the one whose factorization has the fewer operations: AMD
         * alone when a row is dense. It takes some 30 times longer to compute than AMD, which pays off for a pattern
         * factorized many times.
         */
        MINIMUM_FILL
    }

    /** The check of a refactorization on the pivots of the previous factorization, before a whole factorization. */
    public enum Check {
        /** The reciprocal pivot growth, against the rgrowth threshold of the matrix: a pass on all the values. */
        RGROWTH,
        /** The estimate of the reciprocal condition number of the diagonal of U, against the rcond threshold. */
        RCOND,
        /** None: a refactorization that does not fail is kept. */
        NONE
    }

    public static final Ordering DEFAULT_ORDERING = Ordering.AMD;
    public static final boolean DEFAULT_BTF = true;
    public static final int DEFAULT_SCALE = 2;
    public static final double DEFAULT_TOL = 0.001;
    public static final Check DEFAULT_CHECK = Check.RCOND;
    public static final double DEFAULT_RCOND_THRESHOLD = 1e-12;

    private Ordering ordering = DEFAULT_ORDERING;
    private boolean btf = DEFAULT_BTF;
    private int scale = DEFAULT_SCALE;
    private double tol = DEFAULT_TOL;
    private Check check = DEFAULT_CHECK;
    private double rcondThreshold = DEFAULT_RCOND_THRESHOLD;

    // the native library, loaded before the native method of the defaults is called
    private static final class NativeLibrary extends AbstractMathNative {
        private static void load() {
            new NativeLibrary();
        }
    }

    private static native void setDefaults(int ordering, boolean btf, int scale, double tol, int check, double rcondThreshold);

    public KluParameters() {
    }

    public KluParameters(KluParameters other) {
        Objects.requireNonNull(other);
        ordering = other.ordering;
        btf = other.btf;
        scale = other.scale;
        tol = other.tol;
        check = other.check;
        rcondThreshold = other.rcondThreshold;
    }

    /** Makes these parameters those of the decompositions created from now on of matrices without parameters. */
    public static void setDefaults(KluParameters parameters) {
        Objects.requireNonNull(parameters);
        NativeLibrary.load();
        setDefaults(parameters.ordering.ordinal(), parameters.btf, parameters.scale, parameters.tol, parameters.check.ordinal(),
                parameters.rcondThreshold);
    }

    public Ordering getOrdering() {
        return ordering;
    }

    public KluParameters setOrdering(Ordering ordering) {
        this.ordering = Objects.requireNonNull(ordering);
        return this;
    }

    /** True when the matrix is permuted to a block triangular form, each block factorized on its own. */
    public boolean isBtf() {
        return btf;
    }

    public KluParameters setBtf(boolean btf) {
        this.btf = btf;
        return this;
    }

    /** The scaling of the rows: -1 none and no check of the values, 0 none, 1 by their sum, 2 by their maximum. */
    public int getScale() {
        return scale;
    }

    public KluParameters setScale(int scale) {
        if (scale < -1 || scale > 2) {
            throw new IllegalArgumentException("Invalid KLU scaling: " + scale);
        }
        this.scale = scale;
        return this;
    }

    /** The partial pivoting tolerance of a whole factorization. */
    public double getTol() {
        return tol;
    }

    public KluParameters setTol(double tol) {
        if (!(tol > 0 && tol <= 1)) {
            throw new IllegalArgumentException("Invalid KLU pivoting tolerance: " + tol);
        }
        this.tol = tol;
        return this;
    }

    public Check getCheck() {
        return check;
    }

    public KluParameters setCheck(Check check) {
        this.check = Objects.requireNonNull(check);
        return this;
    }

    /** The smallest rcond of a refactorization kept, with the {@link Check#RCOND} check. */
    public double getRcondThreshold() {
        return rcondThreshold;
    }

    public KluParameters setRcondThreshold(double rcondThreshold) {
        if (!(rcondThreshold >= 0)) {
            throw new IllegalArgumentException("Invalid KLU rcond threshold: " + rcondThreshold);
        }
        this.rcondThreshold = rcondThreshold;
        return this;
    }

    @Override
    public String toString() {
        return "KluParameters(ordering=" + ordering + ", btf=" + btf + ", scale=" + scale + ", tol=" + tol
                + ", check=" + check + ", rcondThreshold=" + rcondThreshold + ")";
    }
}
