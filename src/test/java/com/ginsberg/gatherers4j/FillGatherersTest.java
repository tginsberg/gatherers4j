/*
 * Copyright 2026 Todd Ginsberg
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

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class FillGatherersTest {

    @Nested
    class FillForward {

        @Test
        void emptyStreamShouldBeEmpty() {
            // Arrange
            final Stream<Integer> input = Stream.empty();

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).isEmpty();
        }

        @Test
        void singleNonNullShouldPassThrough() {
            // Arrange
            final Stream<Integer> input = Stream.of(1);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).containsExactly(1);
        }

        @Test
        void singleNullShouldPassThroughAsNull() {
            // Arrange
            final Stream<Integer> input = Stream.of((Integer) null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).containsExactly((Integer) null);
        }

        @Test
        void allNullsShouldStayNull() {
            // Arrange
            final Stream<Integer> input = Stream.of(null, null, null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).containsExactly(null, null, null);
        }

        @Test
        void noNullsShouldBeUnchanged() {
            // Arrange
            final Stream<Integer> input = Stream.of(1, 2, 3);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).containsExactly(1, 2, 3);
        }

        @Test
        void leadingNullsShouldRemainNull() {
            // Arrange
            final Stream<Integer> input = Stream.of(null, null, 1, null, 2);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).containsExactly(null, null, 1, 1, 2);
        }

        @Test
        void trailingNullsShouldBeFilled() {
            // Arrange
            final Stream<Integer> input = Stream.of(1, null, null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).containsExactly(1, 1, 1);
        }

        @Test
        void runsOfNullsInTheMiddleShouldBeFilled() {
            // Arrange
            final Stream<Integer> input = Stream.of(10, null, null, 13, null, 15);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).containsExactly(10, 10, 10, 13, 13, 15);
        }

        @Test
        void alternatingNullsShouldBeFilled() {
            // Arrange
            final Stream<Integer> input = Stream.of(1, null, 2, null, 3, null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).toList();

            // Assert
            assertThat(output).containsExactly(1, 1, 2, 2, 3, 3);
        }

        @Test
        void downstreamStoppingEarlyShouldStopOutput() {
            // Arrange
            final Stream<Integer> input = Stream.of(1, null, null, 4, null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).limit(3).toList();

            // Assert
            assertThat(output).containsExactly(1, 1, 1);
        }

        @Test
        void downstreamStoppingShouldStopReadingInfiniteStream() {
            // Arrange
            final AtomicInteger consumed = new AtomicInteger();
            final Stream<Integer> input = Stream.iterate(1, i -> i + 1).peek(_ -> consumed.incrementAndGet());

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillForward()).limit(3).toList();

            // Assert
            assertThat(output).containsExactly(1, 2, 3);
            assertThat(consumed.get()).isEqualTo(3);
        }

        @Test
        void gathererReusedOnAnotherStreamShouldNotLeakState() {
            // Arrange
            final Gatherer<Integer, ?, Integer> gatherer = Gatherers4j.fillForward();

            // Act
            final List<Integer> first = Stream.of(1, null).gather(gatherer).toList();
            final List<Integer> second = Stream.of((Integer) null).gather(gatherer).toList();

            // Assert
            assertThat(first).containsExactly(1, 1);
            assertThat(second).containsExactly((Integer) null);
        }
    }

    @Nested
    class FillBackward {

        @Test
        void emptyStreamShouldBeEmpty() {
            // Arrange
            final Stream<Integer> input = Stream.empty();

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).isEmpty();
        }

        @Test
        void singleNonNullShouldPassThrough() {
            // Arrange
            final Stream<Integer> input = Stream.of(1);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).containsExactly(1);
        }

        @Test
        void singleNullShouldPassThroughAsNull() {
            // Arrange
            final Stream<Integer> input = Stream.of((Integer) null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).containsExactly((Integer) null);
        }

        @Test
        void allNullsShouldStayNull() {
            // Arrange
            final Stream<Integer> input = Stream.of(null, null, null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).containsExactly(null, null, null);
        }

        @Test
        void noNullsShouldBeUnchanged() {
            // Arrange
            final Stream<Integer> input = Stream.of(1, 2, 3);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).containsExactly(1, 2, 3);
        }

        @Test
        void leadingNullsShouldBeFilled() {
            // Arrange
            final Stream<Integer> input = Stream.of(null, null, 1);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).containsExactly(1, 1, 1);
        }

        @Test
        void trailingNullsShouldRemainNull() {
            // Arrange
            final Stream<Integer> input = Stream.of(1, null, null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).containsExactly(1, null, null);
        }

        @Test
        void runsOfNullsInTheMiddleShouldBeFilled() {
            // Arrange
            final Stream<Integer> input = Stream.of(10, null, null, 13, null, 15);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).containsExactly(10, 13, 13, 13, 15, 15);
        }

        @Test
        void alternatingNullsShouldBeFilled() {
            // Arrange
            final Stream<Integer> input = Stream.of(1, null, 2, null, 3, null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).toList();

            // Assert
            assertThat(output).containsExactly(1, 2, 2, 3, 3, null);
        }

        @Test
        void downstreamStoppingInsideFlushedRunShouldStopOutput() {
            // Arrange
            final Stream<Integer> input = Stream.of(null, null, null, 4, 5);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).limit(2).toList();

            // Assert
            assertThat(output).containsExactly(4, 4);
        }

        @Test
        void downstreamStoppingInsideFlushedRunShouldStopReadingUpstream() {
            // Arrange
            final AtomicInteger consumed = new AtomicInteger();
            final Stream<Integer> input = Stream.of(null, null, null, 4, 5)
                    .peek(_ -> consumed.incrementAndGet());

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).limit(2).toList();

            // Assert
            assertThat(output).containsExactly(4, 4);
            assertThat(consumed.get()).isEqualTo(4);
        }

        @Test
        void downstreamStoppingShouldStopReadingInfiniteStream() {
            // Arrange
            final AtomicInteger consumed = new AtomicInteger();
            final Stream<Integer> input = Stream.iterate(1, i -> i + 1).peek(_ -> consumed.incrementAndGet());

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).limit(3).toList();

            // Assert
            assertThat(output).containsExactly(1, 2, 3);
            assertThat(consumed.get()).isEqualTo(3);
        }

        @Test
        void downstreamStoppingInsideTrailingRunShouldStopOutput() {
            // Arrange
            final Stream<Integer> input = Stream.of(1, null, null, null);

            // Act
            final List<Integer> output = input.gather(Gatherers4j.fillBackward()).limit(2).toList();

            // Assert
            assertThat(output).containsExactly(1, null);
        }

        @Test
        void gathererReusedOnAnotherStreamShouldNotLeakState() {
            // Arrange
            final Gatherer<Integer, ?, Integer> gatherer = Gatherers4j.fillBackward();

            // Act
            final List<Integer> first = Stream.of(null, 2).gather(gatherer).toList();
            final List<Integer> second = Stream.of((Integer) null).gather(gatherer).toList();

            // Assert
            assertThat(first).containsExactly(2, 2);
            assertThat(second).containsExactly((Integer) null);
        }
    }
}
