/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.math.matrix;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @author Gautier Bureau {@literal <gautier.bureau at rte-france.com>}
 */
class KluParametersTest {

    private static final int SIZE = 200;

    @AfterEach
    void restoreDefaults() {
        KluParameters.setDefaults(new KluParameters());
    }

    /** A sparse matrix with a dominant diagonal and a few random entries per column, of a given seed. */
    private static SparseMatrix createMatrix(long seed) {
        Random random = new Random(seed);
        SparseMatrix matrix = (SparseMatrix) new SparseMatrixFactory().create(SIZE, SIZE, SIZE * 4);
        for (int j = 0; j < SIZE; j++) {
            for (int i = 0; i < SIZE; i++) {
                // the same pattern whatever the seed: a band and a few far entries
                if (i == j) {
                    matrix.set(i, j, 10 + random.nextDouble());
                } else if (Math.abs(i - j) == 1 || (i * 7 + j * 3) % 61 == 0) {
                    matrix.set(i, j, random.nextDouble() - 0.5);
                }
            }
        }
        return matrix;
    }

    private static double[] rightHandSide() {
        return new Random(1).doubles(SIZE).toArray();
    }

    /** The solutions of A x = b and A^T x = b, then of the same after an incremental update with other values. */
    private static double[][] solve(KluParameters parameters) {
        SparseMatrix matrix = createMatrix(0);
        matrix.setKluParameters(parameters);
        double[][] solutions = new double[4][];
        try (LUDecomposition lu = matrix.decomposeLU()) {
            solutions[0] = rightHandSide();
            lu.solve(solutions[0]);
            solutions[1] = rightHandSide();
            lu.solveTransposed(solutions[1]);
            SparseMatrix other = createMatrix(1);
            System.arraycopy(other.getValues(), 0, matrix.getValues(), 0, other.getValues().length);
            lu.update(true);
            solutions[2] = rightHandSide();
            lu.solve(solutions[2]);
            solutions[3] = rightHandSide();
            lu.solveTransposed(solutions[3]);
        }
        return solutions;
    }

    static Stream<KluParameters> variants() {
        return Stream.of(
                new KluParameters().setOrdering(KluParameters.Ordering.COLAMD),
                new KluParameters().setOrdering(KluParameters.Ordering.MINIMUM_FILL),
                new KluParameters().setBtf(false),
                new KluParameters().setScale(0),
                new KluParameters().setScale(-1),
                new KluParameters().setTol(0.1),
                new KluParameters().setCheck(KluParameters.Check.RGROWTH),
                new KluParameters().setCheck(KluParameters.Check.NONE),
                new KluParameters().setCheck(KluParameters.Check.RCOND).setRcondThreshold(0.5),
                new KluParameters().setOrdering(KluParameters.Ordering.MINIMUM_FILL).setBtf(false).setScale(0));
    }

    @ParameterizedTest
    @MethodSource("variants")
    void sameSolutions(KluParameters parameters) {
        double[][] expected = solve(null);
        double[][] actual = solve(parameters);
        for (int k = 0; k < expected.length; k++) {
            assertArrayEquals(expected[k], actual[k], 1e-10, parameters.toString());
        }
    }

    @ParameterizedTest
    @MethodSource("variants")
    void sameSolutionsWithDefaults(KluParameters parameters) {
        double[][] expected = solve(null);
        KluParameters.setDefaults(parameters);
        double[][] actual = solve(null);
        for (int k = 0; k < expected.length; k++) {
            assertArrayEquals(expected[k], actual[k], 1e-10, parameters.toString());
        }
    }

    @Test
    void copiesAndSerialization() {
        SparseMatrix matrix = createMatrix(0);
        assertNull(matrix.getKluParameters());
        KluParameters parameters = new KluParameters().setOrdering(KluParameters.Ordering.MINIMUM_FILL);
        matrix.setKluParameters(parameters);
        // a copy is kept: changing the given parameters afterwards does not change those of the matrix
        parameters.setOrdering(KluParameters.Ordering.COLAMD);
        assertEquals(KluParameters.Ordering.MINIMUM_FILL, matrix.getKluParameters().getOrdering());
        assertEquals(KluParameters.Ordering.MINIMUM_FILL, matrix.transpose().getKluParameters().getOrdering());
        assertEquals(KluParameters.Ordering.MINIMUM_FILL, matrix.times(matrix).getKluParameters().getOrdering());
        assertEquals(KluParameters.Ordering.MINIMUM_FILL, matrix.add(matrix, 1, 1).getKluParameters().getOrdering());
        // a setting of the decompositions: not serialized
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        matrix.write(out);
        SparseMatrix read = SparseMatrix.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(matrix, read);
        assertNull(read.getKluParameters());
        matrix.setKluParameters(null);
        assertNull(matrix.getKluParameters());
    }

    @Test
    void invalidParameters() {
        KluParameters parameters = new KluParameters();
        assertThrows(IllegalArgumentException.class, () -> parameters.setScale(3));
        assertThrows(IllegalArgumentException.class, () -> parameters.setTol(0));
        assertThrows(IllegalArgumentException.class, () -> parameters.setRcondThreshold(-1));
        assertThrows(NullPointerException.class, () -> parameters.setOrdering(null));
        assertEquals("KluParameters(ordering=AMD, btf=true, scale=2, tol=0.001, check=RCOND, rcondThreshold=1.0E-12)", parameters.toString());
    }
}
