/*
 * Copyright 2024-2026 Todd Ginsberg
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.ginsberg.gatherers4j;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;
import java.util.stream.Gatherer;

import static com.ginsberg.gatherers4j.util.GathererUtils.mustNotBeNull;

public class BatchByWeightGatherer<INPUT extends @Nullable Object>
        implements Gatherer<INPUT, BatchByWeightGatherer.State<INPUT>, List<INPUT>> {

    private final long maxWeight;
    private final ToLongFunction<? super INPUT> weigher;
    private boolean failOnOversize = false;
    private int maxCount = Integer.MAX_VALUE;

    BatchByWeightGatherer(final long maxWeight, final ToLongFunction<? super INPUT> weigher) {
        this.weigher = mustNotBeNull(weigher, "Weigher must not be null");
        if (maxWeight <= 0) {
            throw new IllegalArgumentException("Max weight must be greater than 0");
        }
        this.maxWeight = maxWeight;
    }

    /// When an element weighs more than the `maxWeight` on its own, throw an `IllegalStateException` instead of
    /// emitting it in a batch of its own.
    ///
    /// @return This gatherer, for chaining
    public BatchByWeightGatherer<INPUT> failOnOversize() {
        failOnOversize = true;
        return this;
    }

    /// Limit the number of elements in each batch, in addition to its weight. A batch is emitted as soon as it holds
    /// `maxCount` elements.
    ///
    /// @param maxCount The maximum number of elements in a batch, must be greater than 0
    /// @return This gatherer, for chaining
    public BatchByWeightGatherer<INPUT> withMaxCount(final int maxCount) {
        if (maxCount <= 0) {
            throw new IllegalArgumentException("Max count must be greater than 0");
        }
        this.maxCount = maxCount;
        return this;
    }

    @Override
    public Supplier<State<INPUT>> initializer() {
        return State::new;
    }

    @Override
    public Integrator<State<INPUT>, INPUT, List<INPUT>> integrator() {
        final boolean failOnOversizeWhenIntegrating = failOnOversize;
        final int maxCountWhenIntegrating = maxCount;
        return Integrator.ofGreedy((state, element, downstream) -> {
            final long weight = weigher.applyAsLong(element);
            if (weight < 0) {
                throw new IllegalStateException("Weight must not be negative, got " + weight);
            }
            if (weight > maxWeight) {
                if (failOnOversizeWhenIntegrating) {
                    throw new IllegalStateException("Element weight " + weight + " exceeds max weight " + maxWeight);
                }
                return flush(state, downstream) && downstream.push(Collections.singletonList(element));
            }
            final boolean open = weight > maxWeight - state.total
                    ? flush(state, downstream)
                    : !downstream.isRejecting();
            state.add(element, weight);
            if (open && state.batch.size() >= maxCountWhenIntegrating) {
                return flush(state, downstream);
            }
            return open;
        });
    }

    @Override
    public BiConsumer<State<INPUT>, Downstream<? super List<INPUT>>> finisher() {
        return BatchByWeightGatherer::flush;
    }

    // Emits the current batch, if any, and starts an empty one. Returns true if the downstream wants more elements.
    private static <INPUT extends @Nullable Object> boolean flush(
            final State<INPUT> state,
            final Downstream<? super List<INPUT>> downstream
    ) {
        if (state.batch.isEmpty()) {
            return !downstream.isRejecting();
        }
        final List<INPUT> batch = Collections.unmodifiableList(state.batch);
        state.reset();
        return downstream.push(batch);
    }

    public static class State<INPUT extends @Nullable Object> {
        long total = 0;
        List<INPUT> batch = new ArrayList<>();

        void add(final INPUT element, final long weight) {
            batch.add(element);
            total += weight;
        }

        void reset() {
            batch = new ArrayList<>();
            total = 0;
        }
    }
}
