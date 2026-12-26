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

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class BatchByWeightGathererTest {

    @Test
    void emptyStream() {
        // Arrange
        final Stream<String> input = Stream.empty();

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(3, String::length)
        ).toList();

        // Assert
        assertThat(output).isEmpty();
    }

    @Test
    void singleElement() {
        // Arrange
        final Stream<String> input = Stream.of("A");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(3, String::length)
        ).toList();

        // Assert
        assertThat(output).containsExactly(List.of("A"));
    }

    @Test
    void nullElementsAreWeighedAsIs() {
        // Arrange
        final Stream<String> input = Stream.of("A", null, "BB");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(3, element -> element == null ? 1 : element.length())
        ).toList();

        // Assert
        assertThat(output).containsExactly(
                Arrays.asList("A", null),
                List.of("BB")
        );
    }

    @Test
    void exactFitStaysInOneBatch() {
        // Arrange
        final Stream<String> input = Stream.of("A", "BB");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(3, String::length)
        ).toList();

        // Assert
        assertThat(output).containsExactly(List.of("A", "BB"));
    }

    @Test
    void overflowByOneStartsNewBatch() {
        // Arrange
        final Stream<String> input = Stream.of("A", "BB", "C");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(3, String::length)
        ).toList();

        // Assert
        assertThat(output).containsExactly(
                List.of("A", "BB"),
                List.of("C")
        );
    }

    @Test
    void oversizeElementInTheMiddleIsEmittedAlone() {
        // Arrange
        final Stream<String> input = Stream.of("A", "BBBB", "C");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(2, String::length)
        ).toList();

        // Assert
        assertThat(output).containsExactly(
                List.of("A"),
                List.of("BBBB"),
                List.of("C")
        );
    }

    @Test
    void oversizeElementAtTheStartIsEmittedAlone() {
        // Arrange
        final Stream<String> input = Stream.of("BBBB", "A", "B");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(2, String::length)
        ).toList();

        // Assert
        assertThat(output).containsExactly(
                List.of("BBBB"),
                List.of("A", "B")
        );
    }

    @Test
    void oversizeElementAtTheEndIsEmittedAlone() {
        // Arrange
        final Stream<String> input = Stream.of("A", "B", "BBBB");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(2, String::length)
        ).toList();

        // Assert
        assertThat(output).containsExactly(
                List.of("A", "B"),
                List.of("BBBB")
        );
    }

    @Test
    void zeroWeightElementsJoinTheCurrentBatchEvenWhenFull() {
        // Arrange
        final Stream<String> input = Stream.of("AAA", "Z", "B");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(3, element -> element.equals("Z") ? 0 : element.length())
        ).toList();

        // Assert
        assertThat(output).containsExactly(
                List.of("AAA", "Z"),
                List.of("B")
        );
    }

    @Test
    void negativeWeightThrows() {
        // Arrange
        final Stream<String> input = Stream.of("A", "N", "B");

        // Act / Assert
        assertThatIllegalStateException().isThrownBy(() -> input.gather(
                Gatherers4j.batchByWeight(5, element -> element.equals("N") ? -1 : 1)
        ).toList()).withMessage("Weight must not be negative, got -1");
    }

    @Test
    void weigherIsCalledOncePerElementInOrder() {
        // Arrange
        final List<String> calls = new ArrayList<>();
        final Stream<String> input = Stream.of("A", "BB", "C", "DDD");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(3, element -> {
                    calls.add(element);
                    return element.length();
                })
        ).toList();

        // Assert
        assertThat(calls).containsExactly("A", "BB", "C", "DDD");
        assertThat(output).containsExactly(
                List.of("A", "BB"),
                List.of("C"),
                List.of("DDD")
        );
    }

    @Test
    void downstreamStoppingEarlyEndsTheStream() {
        // Arrange
        final Stream<String> input = Stream.of("A", "B", "C", "D");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(1, String::length)
        ).limit(1).toList();

        // Assert
        assertThat(output).containsExactly(List.of("A"));
    }

    @Test
    void stopsPullingOnceDownstreamRejects() {
        // Arrange
        final List<String> pulled = new ArrayList<>();
        final List<List<String>> seen = new ArrayList<>();
        final Stream<String> input = Stream.of("A", "BB", "C", "DD", "E");

        // Act
        final List<List<String>> output = input
                .peek(pulled::add)
                .gather(Gatherers4j.batchByWeight(2, String::length))
                .peek(seen::add)
                .limit(1)
                .toList();

        // Assert
        assertThat(output).containsExactly(List.of("A"));
        assertThat(seen).containsExactly(List.of("A"));
        assertThat(pulled).containsExactly("A", "BB");
    }

    @Test
    void integratorReportsWhenDownstreamStopsAccepting() {
        // Arrange
        final BatchByWeightGatherer<String> gatherer = Gatherers4j.batchByWeight(2, String::length);
        final BatchByWeightGatherer.State<String> state = gatherer.initializer().get();
        final RecordingDownstream downstream = new RecordingDownstream();

        // Act
        final boolean fitsAndAccepts = gatherer.integrator().integrate(state, "A", downstream);
        final boolean overflowsAndStops = gatherer.integrator().integrate(state, "BB", downstream);

        // Assert
        assertThat(fitsAndAccepts).isTrue();
        assertThat(overflowsAndStops).isFalse();
        assertThat(downstream.pushed).containsExactly(List.of("A"));
    }

    @Test
    void oversizeElementReportsWhenDownstreamStopsAcceptingIt() {
        // Arrange
        final BatchByWeightGatherer<String> gatherer = Gatherers4j.batchByWeight(2, String::length);
        final RecordingDownstream downstream = new RecordingDownstream();

        // Act
        final boolean oversizeAndStops = gatherer.integrator().integrate(gatherer.initializer().get(), "BBBB", downstream);

        // Assert
        assertThat(oversizeAndStops).isFalse();
        assertThat(downstream.pushed).containsExactly(List.of("BBBB"));
    }

    @Test
    void oversizeElementIsNotPushedWhenFlushingTheBatchStopsDownstream() {
        // Arrange
        final BatchByWeightGatherer<String> gatherer = Gatherers4j.batchByWeight(2, String::length);
        final BatchByWeightGatherer.State<String> state = gatherer.initializer().get();
        final RecordingDownstream downstream = new RecordingDownstream();
        gatherer.integrator().integrate(state, "A", downstream);

        // Act
        final boolean oversizeAndStops = gatherer.integrator().integrate(state, "BBBB", downstream);

        // Assert
        assertThat(oversizeAndStops).isFalse();
        assertThat(downstream.pushed).containsExactly(List.of("A"));
    }

    @Test
    void integratorPushesNothingWhenDownstreamAlreadyRejects() {
        // Arrange
        final BatchByWeightGatherer<String> gatherer = Gatherers4j.batchByWeight(2, String::length);
        final RecordingDownstream downstream = new RecordingDownstream();
        downstream.rejecting = true;

        // Act
        final boolean fitsAndStops = gatherer.integrator().integrate(gatherer.initializer().get(), "A", downstream);
        final boolean oversizeAndStops = gatherer.integrator().integrate(gatherer.initializer().get(), "BBBB", downstream);

        // Assert
        assertThat(fitsAndStops).isFalse();
        assertThat(oversizeAndStops).isFalse();
        assertThat(downstream.pushed).isEmpty();
    }

    @Test
    void infiniteStreamIsBoundedByWeight() {
        // Arrange
        final Stream<String> input = Stream.generate(() -> "A");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(2, String::length)
        ).limit(3).toList();

        // Assert
        assertThat(output).containsExactly(
                List.of("A", "A"),
                List.of("A", "A"),
                List.of("A", "A")
        );
    }

    @Test
    void emittedBatchesAreUnmodifiable() {
        // Arrange
        final Stream<String> input = Stream.of("A");

        // Act
        final List<List<String>> output = input.gather(
                Gatherers4j.batchByWeight(3, String::length)
        ).toList();

        // Assert
        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> output.getFirst().add("B"));
    }

    @Test
    void gathererInstanceCanBeReusedAcrossStreams() {
        // Arrange
        final BatchByWeightGatherer<String> gatherer = Gatherers4j.batchByWeight(2, String::length);

        // Act
        final List<List<String>> first = Stream.of("A", "B").gather(gatherer).toList();
        final List<List<String>> second = Stream.of("C", "DD", "E").gather(gatherer).toList();

        // Assert
        assertThat(first).containsExactly(List.of("A", "B"));
        assertThat(second).containsExactly(
                List.of("C"),
                List.of("DD"),
                List.of("E")
        );
    }

    @Test
    void nullWeigherMustNotBeNull() {
        // Arrange / Act / Assert
        assertThatIllegalArgumentException().isThrownBy(() ->
                Gatherers4j.<String>batchByWeight(1, null)
        ).withMessage("Weigher must not be null");
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void maxWeightMustBeGreaterThanZero(final long maxWeight) {
        // Arrange / Act / Assert
        assertThatIllegalArgumentException().isThrownBy(() ->
                Gatherers4j.batchByWeight(maxWeight, String::length)
        ).withMessage("Max weight must be greater than 0");
    }

    @Nested
    class FailOnOversize {

        @Test
        void oversizeElementThrows() {
            // Arrange
            final Stream<String> input = Stream.of("A", "BBBB", "C");

            // Act / Assert
            assertThatIllegalStateException().isThrownBy(() -> input.gather(
                    Gatherers4j.batchByWeight(2, String::length).failOnOversize()
            ).toList()).withMessage("Element weight 4 exceeds max weight 2");
        }

        @Test
        void oversizeElementAtTheStartThrows() {
            // Arrange
            final Stream<String> input = Stream.of("BBBB");

            // Act / Assert
            assertThatIllegalStateException().isThrownBy(() -> input.gather(
                    Gatherers4j.batchByWeight(2, String::length).failOnOversize()
            ).toList()).withMessage("Element weight 4 exceeds max weight 2");
        }

        @Test
        void elementWeighingExactlyMaxWeightDoesNotThrow() {
            // Arrange
            final Stream<String> input = Stream.of("A", "BB");

            // Act
            final List<List<String>> output = input.gather(
                    Gatherers4j.batchByWeight(2, String::length).failOnOversize()
            ).toList();

            // Assert
            assertThat(output).containsExactly(List.of("A"), List.of("BB"));
        }
    }

    @Nested
    class WithMaxCount {

        @Test
        void countLimitClosesBatchBeforeWeightLimit() {
            // Arrange
            final Stream<String> input = Stream.of("A", "B", "C", "D", "E");

            // Act
            final List<List<String>> output = input.gather(
                    Gatherers4j.batchByWeight(10, String::length).withMaxCount(2)
            ).toList();

            // Assert
            assertThat(output).containsExactly(
                    List.of("A", "B"),
                    List.of("C", "D"),
                    List.of("E")
            );
        }

        @Test
        void weightLimitClosesBatchBeforeCountLimit() {
            // Arrange
            final Stream<String> input = Stream.of("AA", "BB", "C", "D", "E");

            // Act
            final List<List<String>> output = input.gather(
                    Gatherers4j.batchByWeight(3, String::length).withMaxCount(3)
            ).toList();

            // Assert
            assertThat(output).containsExactly(
                    List.of("AA"),
                    List.of("BB", "C"),
                    List.of("D", "E")
            );
        }

        @Test
        void weightIsResetWhenCountLimitClosesBatch() {
            // Arrange
            final Stream<String> input = Stream.of("A", "B", "CC", "D");

            // Act
            final List<List<String>> output = input.gather(
                    Gatherers4j.batchByWeight(3, String::length).withMaxCount(2)
            ).toList();

            // Assert
            assertThat(output).containsExactly(
                    List.of("A", "B"),
                    List.of("CC", "D")
            );
        }

        @Test
        void maxCountOfOneEmitsEveryElementAlone() {
            // Arrange
            final Stream<String> input = Stream.of("A", "BBBB", "C");

            // Act
            final List<List<String>> output = input.gather(
                    Gatherers4j.batchByWeight(2, String::length).withMaxCount(1)
            ).toList();

            // Assert
            assertThat(output).containsExactly(
                    List.of("A"),
                    List.of("BBBB"),
                    List.of("C")
            );
        }

        @Test
        void oversizeElementIsStillEmittedAlone() {
            // Arrange
            final Stream<String> input = Stream.of("A", "BBBB", "C", "D", "E");

            // Act
            final List<List<String>> output = input.gather(
                    Gatherers4j.batchByWeight(3, String::length).withMaxCount(2)
            ).toList();

            // Assert
            assertThat(output).containsExactly(
                    List.of("A"),
                    List.of("BBBB"),
                    List.of("C", "D"),
                    List.of("E")
            );
        }

        @Test
        void combinesWithFailOnOversize() {
            // Arrange
            final Stream<String> input = Stream.of("A", "B", "CCCC");

            // Act / Assert
            assertThatIllegalStateException().isThrownBy(() -> input.gather(
                    Gatherers4j.batchByWeight(3, String::length).withMaxCount(2).failOnOversize()
            ).toList()).withMessage("Element weight 4 exceeds max weight 3");
        }

        @Test
        void nullElementsCountTowardsTheLimit() {
            // Arrange
            final Stream<String> input = Stream.of("A", null, null);

            // Act
            final List<List<String>> output = input.gather(
                    Gatherers4j.<String>batchByWeight(3, element -> element == null ? 0 : 1).withMaxCount(2)
            ).toList();

            // Assert
            assertThat(output).containsExactly(
                    Arrays.asList("A", null),
                    Arrays.asList((String) null)
            );
        }

        @Test
        void boundsAnInfiniteRunOfZeroWeightElements() {
            // Arrange
            final Stream<String> input = Stream.generate(() -> "Z");

            // Act
            final List<List<String>> output = input.gather(
                    Gatherers4j.<String>batchByWeight(1, _ -> 0).withMaxCount(2)
            ).limit(2).toList();

            // Assert
            assertThat(output).containsExactly(
                    List.of("Z", "Z"),
                    List.of("Z", "Z")
            );
        }

        @Test
        void fullBatchIsEmittedWithoutWaitingForTheNextElement() {
            // Arrange
            final List<String> pulled = new ArrayList<>();
            final Stream<String> input = Stream.of("A", "B", "C");

            // Act
            final List<List<String>> output = input
                    .peek(pulled::add)
                    .gather(Gatherers4j.batchByWeight(10, String::length).withMaxCount(2))
                    .limit(1)
                    .toList();

            // Assert
            assertThat(output).containsExactly(List.of("A", "B"));
            assertThat(pulled).containsExactly("A", "B");
        }

        @Test
        void fullBatchIsNotPushedWhenFlushingThePreviousOneStopsDownstream() {
            // Arrange
            final BatchByWeightGatherer.State<String> state = new BatchByWeightGatherer.State<>();
            state.add("A", 1);
            final RecordingDownstream downstream = new RecordingDownstream();

            // Act
            final boolean accepts = Gatherers4j.batchByWeight(2, String::length).withMaxCount(1)
                    .integrator().integrate(state, "BB", downstream);

            // Assert
            assertThat(accepts).isFalse();
            assertThat(downstream.pushed).containsExactly(List.of("A"));
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        void maxCountMustBeGreaterThanZero(final int maxCount) {
            // Arrange / Act / Assert
            assertThatIllegalArgumentException().isThrownBy(() ->
                    Gatherers4j.batchByWeight(1, String::length).withMaxCount(maxCount)
            ).withMessage("Max count must be greater than 0");
        }
    }

    private static class RecordingDownstream implements Gatherer.Downstream<List<String>> {
        private final List<List<String>> pushed = new ArrayList<>();
        private boolean rejecting = false;

        @Override
        public boolean push(final List<String> element) {
            pushed.add(element);
            rejecting = true;
            return false;
        }

        @Override
        public boolean isRejecting() {
            return rejecting;
        }
    }
}
