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

import com.ginsberg.gatherers4j.dto.Pair;
import com.ginsberg.gatherers4j.dto.StatisticalSummary;
import com.ginsberg.gatherers4j.dto.WithCount;
import com.ginsberg.gatherers4j.dto.WithIndex;
import com.ginsberg.gatherers4j.dto.WithRank;
import com.ginsberg.gatherers4j.enums.Dataset;
import com.ginsberg.gatherers4j.enums.Frequency;
import com.ginsberg.gatherers4j.enums.Order;
import com.ginsberg.gatherers4j.enums.Rotate;
import com.ginsberg.gatherers4j.enums.Size;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;
import java.util.random.RandomGenerator;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

import static com.ginsberg.gatherers4j.util.GathererUtils.equalityOnlyComparator;
import static com.ginsberg.gatherers4j.util.GathererUtils.mustNotBeNull;

/// This is the main entry-point for the Gatherers4j library. All available gatherers
/// are created from static methods on this class.
public abstract class Gatherers4j {

    private Gatherers4j() {
        // No
    }

    /// Group consecutive elements of the input stream into `List` batches whose total weight does not exceed `maxWeight`.
    /// The `weigher` is called exactly once per element to determine its weight.
    ///
    /// When the next element would push the current batch over `maxWeight`, the current batch is emitted and a new batch
    /// is started with that element. An element that weighs more than `maxWeight` on its own is emitted in a batch of
    /// its own, unless `failOnOversize()` is called, in which case the stream fails. Elements with a weight of zero join
    /// the current batch. A negative weight is rejected with an `IllegalStateException`.
    ///
    /// Call `withMaxCount()` to also limit the number of elements in each batch.
    ///
    /// The lists emitted to the output stream are unmodifiable and never empty.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @param maxWeight The maximum total weight of a batch, must be greater than 0
    /// @param weigher A non-null function returning the weight of each element, which must not be negative
    /// @return A non-null `BatchByWeightGatherer`
    public static <INPUT extends @Nullable Object> BatchByWeightGatherer<INPUT> batchByWeight(
            final long maxWeight,
            final ToLongFunction<? super INPUT> weigher
    ) {
        return new BatchByWeightGatherer<>(maxWeight, weigher);
    }

    /// Cross every element of the input stream with every element of the given `Iterable`, emitting them
    /// to the output stream as a `Pair<INPUT, CROSS>`.
    ///
    /// @param <INPUT> Type of element in the input stream
    /// @param <CROSS> Type of element in the crossWith `Iterable`
    /// @param source The Iterable to source with
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object, CROSS extends @Nullable Object> Gatherer<INPUT, ?, Pair<INPUT, CROSS>> crossWith(
            final Iterable<? extends CROSS> source
    ) {
        return CrossGatherer.of(source);
    }

    /// Cross every element of the input stream with every element of the given `Iterator`, emitting them
    /// to the output stream as a `Pair<INPUT, CROSS>`.
    ///
    /// Note: the Iterator is consumed fully and stored as a List in memory.
    ///
    /// @param <INPUT> Type of element in the input stream
    /// @param <CROSS> Type of element in the crossWith `Iterator`
    /// @param source The Iterator to cross with
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object, CROSS extends @Nullable Object> Gatherer<INPUT, ?, Pair<INPUT, CROSS>> crossWith(
            final Iterator<? extends CROSS> source
    ) {
        return CrossGatherer.of(source);
    }

    /// Cross every element of the input stream with every element of the given `Stream`, emitting them
    /// to the output stream as a `Pair<INPUT, CROSS>`.
    ///
    /// Note: the Iterator is consumed fully and stored as a List in memory.
    /// Note: The Ghostbusters warned us about this and I hereby absolve myself of any responsibility if you cause some kind of cataclysm.
    ///
    /// @param <INPUT> Type of element in the input stream
    /// @param <CROSS> Type of element in the crossWith `Iterator`
    /// @param source The Stream to cross with
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object, CROSS extends @Nullable Object> Gatherer<INPUT, ?, Pair<INPUT, CROSS>> crossWith(
            final Stream<? extends CROSS> source
    ) {
        return CrossGatherer.of(source);
    }

    /// Cross every element of the input stream with every element provided, emitting them
    /// to the output stream as a `Pair<INPUT, CROSS>`.
    ///
    /// Note: the Iterator is consumed fully and stored as a List in memory.
    /// Note: The Ghostbusters warned us about this and I hereby absolve myself of any responsibility if you cause some kind of cataclysm.
    ///
    /// @param <INPUT> Type of element in the input stream
    /// @param <CROSS> Type of element in the crossWith `Iterator`
    /// @param source Elements to cross with the input stream
    /// @return A non-null Gatherer
    @SafeVarargs
    public static <INPUT extends @Nullable Object, CROSS extends @Nullable Object> Gatherer<INPUT, ?, Pair<INPUT, CROSS>> crossWith(
            final CROSS... source
    ) {
        return CrossGatherer.of(source);
    }

    /// Limit the number of elements in the stream to some number per period, dropping anything over the
    /// limit during the period.
    ///
    /// @param amount   A positive number of elements to allow per period
    /// @param duration A positive duration for the length of the period
    /// @param <INPUT>  Type of elements in both the input and output streams
    /// @return A non-null `ThrottlingGatherer`
    public static <INPUT extends @Nullable Object> ThrottlingGatherer<INPUT> debounce(
            final int amount,
            final Duration duration
    ) {
        return new ThrottlingGatherer<>(ThrottlingGatherer.LimitRule.Drop, amount, duration);
    }

    /// Remove consecutive duplicate elements from a stream as measured by `Object.equals(Object)`
    ///
    /// @param <INPUT> Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> dedupeConsecutive() {
        return new DedupeConsecutiveGatherer<>();
    }

    /// Remove consecutive duplicates from a stream where duplication is measured by the given `function`.
    ///
    /// @param mappingFunction A non-null function, the results of which will be used to check for consecutive duplication. It may return `null`.
    /// @param <INPUT>         Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> dedupeConsecutiveBy(
            final Function<? super INPUT, ? extends @Nullable Object> mappingFunction
    ) {
        mustNotBeNull(mappingFunction, "Mapping function must not be null");
        return new DedupeConsecutiveGatherer<>(mappingFunction);
    }

    /// Emit each element of an already sorted stream along with its dense rank, one-based, with no gaps after ties.
    /// Adjacent elements that compare as equal share a rank, so `10, 20, 20, 30` is ranked `1, 2, 2, 3`.
    /// The stream must already be sorted in either direction. Input that is not sorted is not detected, and
    /// produces ranks that are not meaningful.
    ///
    /// @param <INPUT> Type of elements in the input stream, which must be comparable to itself
    /// @return A non-null `Gatherer`
    public static <INPUT extends Comparable<? super INPUT>> Gatherer<INPUT, ?, WithRank<INPUT>> denseRank() {
        return RankGatherer.dense(Comparator.naturalOrder());
    }

    /// Emit each element of an already sorted stream along with its dense rank, one-based, with no gaps after ties.
    /// Adjacent elements for which the `comparator` returns 0 share a rank, so `10, 20, 20, 30` is ranked `1, 2, 2, 3`.
    /// The stream must already be sorted in either direction as measured by the `comparator`. Input that is not
    /// sorted is not detected, and produces ranks that are not meaningful.
    ///
    /// @param comparator The non-null comparator used to decide whether two adjacent elements tie
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, WithRank<INPUT>> denseRankBy(final Comparator<? super INPUT> comparator) {
        return RankGatherer.dense(comparator);
    }

    /// Filter a stream such that it only contains distinct elements measured by the given `function`.
    ///
    /// @param mappingFunction A non-null mapping function, the results of which will be used to check for distinct elements. It may return `null`.
    /// @param <INPUT>         Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> distinctBy(
            final Function<? super INPUT, ? extends @Nullable Object> mappingFunction
    ) {
        return new DistinctGatherer<>(mappingFunction);
    }

    /// Filter a stream such that it only contains distinct elements measured by the given `function`, returning
    /// the latest element rather than the first.
    ///
    /// @param mappingFunction A non-null mapping function, the results of which will be used to check for distinct elements. It may return `null`.
    /// @param <INPUT>         Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> distinctLatestBy(
            final Function<? super INPUT, ? extends @Nullable Object> mappingFunction
    ) {
        return new DistinctKeyGatherer<>(mappingFunction, DistinctKeyGatherer.OnRepeat.KeepLatest);
    }

    /// Drop every nth element of the stream.
    ///
    /// @param count   The number of the elements to drop, must be at least 2
    /// @param <INPUT> Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> dropEveryNth(final int count) {
        if (count < 2) {
            throw new IllegalArgumentException("Count must be a minimum of 2");
        }
        return filterIndexed((index, _) -> index % count != 0);
    }

    /// Keep all elements except the last `count` elements of the stream.
    ///
    /// @param count   Number of elements to drop from the end of the stream, must not be negative. 0 emits every element
    /// @param <INPUT> Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> dropLast(final int count) {
        return DropLastGatherer.of(count);
    }

    /// Drop the run of elements at the end of the stream that match the `predicate`, and keep everything before it.
    /// Elements are emitted as they arrive, except for the current run of matching elements, which is held until
    /// a non-matching element shows that it is not at the end.
    ///
    /// @param predicate A non-null `Predicate`, called once for each element in encounter order
    /// @param <INPUT>   Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> dropLastWhile(
            final Predicate<? super INPUT> predicate
    ) {
        return LastWhileGatherers.dropLastWhile(predicate);
    }

    /// Drop elements from the input stream while the `predicate` holds, then emit the first element that fails it
    /// and every element after that. The `predicate` takes both the element and its zero-based index, and is not
    /// called again once it has failed.
    ///
    /// @param predicate A non-null `BiPredicate<? super Long, ? super INPUT>` where the `Long` is the zero-based index
    ///                  of the element being tested, and the `INPUT` is the element itself.
    /// @param <INPUT>   Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> dropWhileIndexed(
            final BiPredicate<? super Long, ? super INPUT> predicate
    ) {
        return SimpleIndexingGatherers.dropWhileIndexed(predicate);
    }

    /// Ensure that every element in the input stream matches the given `predicate`, and fail with an
    /// `IllegalStateException` as soon as one does not. Nothing is emitted until the input stream ends.
    /// An empty stream passes.
    ///
    /// @param predicate A non-null `Predicate` that every element must match
    /// @param <INPUT>   Type of elements in both the input and output streams
    /// @return A non-null `EnsureMatchGatherer`
    public static <INPUT extends @Nullable Object> EnsureMatchGatherer<INPUT> ensureAllMatch(final Predicate<? super INPUT> predicate) {
        return new EnsureMatchGatherer<>(EnsureMatchGatherer.Mode.All, predicate);
    }

    /// Ensure that at least one element in the input stream matches the given `predicate`, and fail with an
    /// `IllegalStateException` at the end of the stream if none does. Elements are held back until the first match,
    /// then emitted along with the rest of the stream as it arrives. An empty stream fails.
    ///
    /// @param predicate A non-null `Predicate` that at least one element must match
    /// @param <INPUT>   Type of elements in both the input and output streams
    /// @return A non-null `EnsureMatchGatherer`
    public static <INPUT extends @Nullable Object> EnsureMatchGatherer<INPUT> ensureAnyMatch(final Predicate<? super INPUT> predicate) {
        return new EnsureMatchGatherer<>(EnsureMatchGatherer.Mode.Any, predicate);
    }

    /// Ensure that every element in the input stream is distinct, as measured by `Object.equals(Object)`, and fail
    /// with an `IllegalStateException` as soon as one repeats. Nothing is emitted until the input stream ends.
    ///
    /// @param <INPUT> Type of elements in both the input and output streams
    /// @return A non-null `EnsureDistinctGatherer`
    public static <INPUT extends @Nullable Object> EnsureDistinctGatherer<INPUT> ensureDistinct() {
        return new EnsureDistinctGatherer<>(Function.identity());
    }

    /// Ensure that every element in the input stream is distinct, as measured by the given `mappingFunction`, and
    /// fail with an `IllegalStateException` as soon as a mapped value repeats. Nothing is emitted until the input
    /// stream ends.
    ///
    /// @param mappingFunction A non-null mapping function, the results of which will be used to check for distinct elements. It may return `null`.
    /// @param <INPUT>         Type of elements in both the input and output streams
    /// @return A non-null `EnsureDistinctGatherer`
    public static <INPUT extends @Nullable Object> EnsureDistinctGatherer<INPUT> ensureDistinctBy(
            final Function<? super INPUT, ? extends @Nullable Object> mappingFunction
    ) {
        return new EnsureDistinctGatherer<>(mappingFunction);
    }

    /// Ensure that no element in the input stream matches the given `predicate`, and fail with an
    /// `IllegalStateException` as soon as one does. Nothing is emitted until the input stream ends.
    /// An empty stream passes.
    ///
    /// @param predicate A non-null `Predicate` that no element may match
    /// @param <INPUT>   Type of elements in both the input and output streams
    /// @return A non-null `EnsureMatchGatherer`
    public static <INPUT extends @Nullable Object> EnsureMatchGatherer<INPUT> ensureNoneMatch(final Predicate<? super INPUT> predicate) {
        return new EnsureMatchGatherer<>(EnsureMatchGatherer.Mode.None, predicate);
    }

    /// Ensure that the `Comparable` elements in the input stream are in the given `Order`, and fail exceptionally if they are not.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @param order The non-null order the stream must be in.
    /// @return A non-null Gatherer
    public static <INPUT extends Comparable<? super INPUT>> Gatherer<INPUT, ?, INPUT> ensureOrdered(final Order order) {
        final Gatherer<INPUT, ?, List<INPUT>> generic = GroupChangingGatherer.usingComparable(order);
        return generic.andThen(new FlattenSingleOrFail<>("Elements not in proper order: " + order.name()));
    }

    /// Ensure that the elements in the input stream are in the given `Order` as measured by the given `Comparator`, and fail exceptionally if they are not.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @param order The non-null order the stream must be in.
    /// @param comparator The non-null comparator used to compare stream elements
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> ensureOrderedBy(final Order order, final Comparator<? super INPUT> comparator) {
        return GroupChangingGatherer.<INPUT>usingComparator(order, comparator)
                .andThen(new FlattenSingleOrFail<>("Elements not in proper order: " + order.name()));
    }

    /// Ensure the input stream meets the given `size` criteria, and emit all elements if so.
    /// If not, throw an `IllegalStateException`.
    ///
    /// @param size The Size to measure the stream length against
    /// @param length    Number to compare stream length against
    /// @param <INPUT> Type of elements in both the input and output streams
    /// @return A non-null `SizeGatherer`
    /// @throws IllegalStateException when the length of the input stream does not satisfy `size` compared to `length`
    public static <INPUT extends @Nullable Object> SizeGatherer<INPUT> ensureSize(final Size size, final long length) {
        return new SizeGatherer<>(size, length);
    }

    /// Create a Stream that represents the exponential moving average of a `Stream<BigDecimal>`, with the given `alpha`.
    ///
    /// @param alpha The alpha value to use in the EMA calculation.
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> exponentialMovingAverageWithAlpha(final double alpha) {
        if (!(alpha > 0 && alpha < 1.0)) {
            throw new IllegalArgumentException("alpha must be between 0.0 and 1.0, exclusive, got " + alpha);
        }
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                () -> new StatisticAccumulators.EmaAccumulator(alpha)
        );
    }

    /// Create a Stream that represents the exponential moving average of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` and using the given `alpha`.
    ///
    /// @param alpha The alpha value to use in the EMA calculation.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the exponential average calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> exponentialMovingAverageWithAlphaBy(
            final double alpha,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        if (!(alpha > 0 && alpha < 1.0)) {
            throw new IllegalArgumentException("alpha must be between 0.0 and 1.0, exclusive, got " + alpha);
        }
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                () -> new StatisticAccumulators.EmaAccumulator(alpha)
        );
    }

    /// Create a Stream that represents the exponential moving average of a `Stream<BigDecimal>`, over the given number of `periods`.
    ///
    /// @param periods The number of periods to use in the EMA calculation.
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> exponentialMovingAverageWithPeriod(final int periods) {
        if (periods <= 1) {
            throw new IllegalArgumentException("periods must be greater than 1");
        }
        final double alpha = 2.0 / (((long) periods) + 1);
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                () -> new StatisticAccumulators.EmaAccumulator(alpha)
        );
    }

    /// Create a Stream that represents the exponential moving average of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` over the given number of `periods`.
    ///
    /// @param periods The number of periods to use in the EMA calculation.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the exponential average calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> exponentialMovingAverageWithPeriodBy(
            final int periods,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        if (periods <= 1) {
            throw new IllegalArgumentException("periods must be greater than 1");
        }
        final double alpha = 2.0 / (((long) periods) + 1);
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                () -> new StatisticAccumulators.EmaAccumulator(alpha)
        );
    }

    /// Replace each null element with the next non-null element after it. Trailing nulls, which have no later non-null
    /// element to copy, pass through as null, so the output is the same length as the input. A run of nulls is held
    /// until the next non-null element arrives, so on an infinite stream that becomes all nulls, nothing more is emitted.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> fillBackward() {
        return FillGatherers.fillBackward();
    }

    /// Replace each null element with the most recent non-null element before it. Leading nulls, which have no earlier
    /// non-null element to copy, pass through as null, so the output is the same length as the input. To replace the
    /// leading nulls with a default, follow this gatherer with `map(e -> e == null ? defaultValue : e)`.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> fillForward() {
        return FillGatherers.fillForward();
    }

    /// Filter a stream according to the given `predicate`, which takes both the item being examined,
    /// and its index.
    ///
    /// @param predicate A non-null `BiPredicate<? super Long, ? super INPUT>` where the `Long` is the zero-based index
    ///                  of the element being filtered, and the `INPUT` is the element itself.
    /// @param <INPUT>   Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> filterIndexed(
            final BiPredicate<? super Long, ? super INPUT> predicate
    ) {
        return SimpleIndexingGatherers.filterIndexed(predicate);
    }

    /// Filter the elements in the stream to only include elements of the given types.
    /// Note, due to how generics work you may end up with some... interesting stream types as a result
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @param <OUTPUT> Type of elements in the output stream
    /// @param validTypes A non-empty array of types to filter for
    /// @return A non-null `Gatherer`
    @SafeVarargs
    public static <INPUT extends @Nullable Object, OUTPUT> Gatherer<INPUT, ?, OUTPUT> filterInstanceOf(
            final Class<? extends OUTPUT>... validTypes
    ) {
        return TypeFilteringGatherer.of(validTypes);
    }

    /// Filter null elements from the stream, emitting only non-null elements. This is useful
    /// to line up the nullability annotations.
    ///
    /// @param <TYPE> The type of elements in the stream
    /// @return A non-null gatherer
    public static <TYPE> Gatherer<@Nullable TYPE, ?, TYPE> filterNotNull() {
        return SimpleFilteringGatherers.filterNotNull();
    }

    /// Filter the input stream so that it contains `Comparable` elements in the `order` specified. Anything not matching
    /// that order is removed as it is encountered.
    ///
    /// @param order A non-null `Order`, the direction the elements must be in
    /// @param <INPUT> Type of elements in the input and output stream
    /// @return A non-null gatherer
    public static <INPUT extends Comparable<? super INPUT>> Gatherer<INPUT, ?, INPUT> filterOrdered(final Order order) {
        return FilterChangingGatherer.usingComparable(order);
    }

    /// Filter the input stream so that it contains elements in the `order` specified as measured by the given `Comparator`.
    /// Anything not matching that order is removed as it is encountered.
    ///
    /// @param order A non-null `Order`, the direction the elements must be in
    /// @param <INPUT> Type of elements in the input and output stream
    /// @param comparator A non-null `Comparator` to compare stream elements
    /// @return A non-null gatherer
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> filterOrderedBy(final Order order, final Comparator<? super INPUT> comparator) {
        return FilterChangingGatherer.usingComparator(order, comparator);
    }

    /// Replace each element with the elements of the `Stream` that the `mappingFunction` returns for it and its
    /// zero-based index. As with `Stream.flatMap()`, a `null` result is treated as an empty stream, and each
    /// mapped stream is closed once its elements have been emitted.
    ///
    /// @param mappingFunction A non-null function that maps an element and its zero-based index to a `Stream` of
    ///                        output elements. It may return `null`, which emits nothing for that element.
    /// @param <INPUT>         Type of elements in the input stream
    /// @param <OUTPUT>        Type of elements in the output stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object, OUTPUT extends @Nullable Object> Gatherer<INPUT, ?, OUTPUT> flatMapIndexed(
            final BiFunction<? super Long, ? super INPUT, ? extends @Nullable Stream<? extends OUTPUT>> mappingFunction
    ) {
        return SimpleIndexingGatherers.flatMapIndexed(mappingFunction);
    }

    ///  Perform a fold over every element in the input stream along with its index
    ///
    /// @param <INPUT>      Type of elements in the input stream
    /// @param <OUTPUT>     Type elements are folded to (the accumulated value)
    /// @param initialValue Initial value of the fold
    /// @param foldFunction Function that performs the fold given an element, its index, and the carry value
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object, OUTPUT extends @Nullable Object> Gatherer<INPUT, ?, OUTPUT> foldIndexed(
            final Supplier<? extends OUTPUT> initialValue,
            final IndexedAccumulatorFunction<? super OUTPUT, ? super INPUT, ? extends OUTPUT> foldFunction
    ) {
        return new AccumulatingGatherer<>(false, initialValue, foldFunction);
    }

    /// Turn a `Stream<INPUT>` into a `Stream<List<INPUT>>` where adjacent equal elements are in the same `List`
    /// and equality is measured by `Object.equals(Object)`. The lists emitted to the output stream are unmodifiable.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `GroupingByGatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, List<INPUT>> group() {
        return GroupChangingGatherer.usingComparator(Order.Equal, equalityOnlyComparator());
    }

    /// Turn a `Stream<INPUT>` into a `Stream<List<INPUT>>` where adjacent equal elements are in the same `List`
    /// and equality is measured by the given `mappingFunction`. The lists emitted to the output stream are unmodifiable.
    ///
    /// @param mappingFunction A non-null function, the results of which are used to measure equality of consecutive elements. It may return `null`.
    /// @param <INPUT>         Type of elements in the input stream
    /// @return A non-null `GroupingByGatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, List<INPUT>> groupBy(
            final Function<? super INPUT, ? extends @Nullable Object> mappingFunction
    ) {
        mustNotBeNull(mappingFunction, "mappingFunction must not be null");
        return GroupChangingGatherer.usingComparator(Order.Equal, equalityOnlyComparator(mappingFunction));
    }

    /// Turn a `Stream<Comparable>` into a `Stream<List<>>` where adjacent equal elements are in the same `List`
    /// and order is measured by the order imposed by the `Comparable`. The lists emitted to the output stream are unmodifiable.
    ///
    /// @param order A non-null `Order`, the direction adjacent elements must be in to be grouped together
    /// @param <INPUT> Type of elements in the input stream, implementing `Comparable`
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Comparable<? super INPUT>> Gatherer<INPUT, ?, List<INPUT>> groupOrdered(final Order order) {
        return GroupChangingGatherer.usingComparable(order);
    }

    /// Turn a `Stream<INPUT>` into a `Stream<List<INPUT>>` where adjacent equal elements are in the same `List`
    /// and order is measured by the given `Comparator`. The lists emitted to the output stream are unmodifiable.
    ///
    /// @param order A non-null `Order`, the direction adjacent elements must be in to be grouped together
    /// @param comparator A non-null function, the results of which are used to measure equality of consecutive elements.
    /// @param <INPUT>         Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, List<INPUT>> groupOrderedBy(
            final Order order,
            final Comparator<? super INPUT> comparator
    ) {
        return GroupChangingGatherer.usingComparator(order, comparator);
    }

    /// Creates a stream of alternating objects from the input stream and the argument iterable
    ///
    /// @param other   A non-null Iterable to interleave
    /// @param <INPUT> Type of elements in both the input stream and argument iterable
    /// @return A non-null `InterleavingGatherer`
    public static <INPUT extends @Nullable Object> InterleavingGatherer<INPUT> interleaveWith(final Iterable<? extends INPUT> other) {
        return new InterleavingGatherer<>(other);
    }

    /// Creates a stream of alternating objects from the input stream and the argument iterator
    ///
    /// @param other   A non-null Iterator to interleave
    /// @param <INPUT> Type of elements in both the input stream and argument iterator
    /// @return A non-null `InterleavingGatherer`
    public static <INPUT extends @Nullable Object> InterleavingGatherer<INPUT> interleaveWith(final Iterator<? extends INPUT> other) {
        return new InterleavingGatherer<>(other);
    }

    /// Creates a stream of alternating objects from the input stream and the argument stream
    ///
    /// @param other   A non-null stream to interleave
    /// @param <INPUT> Type of elements in both the input and argument streams
    /// @return A non-null `InterleavingGatherer`
    public static <INPUT extends @Nullable Object> InterleavingGatherer<INPUT> interleaveWith(final Stream<? extends INPUT> other) {
        return new InterleavingGatherer<>(other);
    }

    /// Creates a stream of alternating objects from the input stream and the provided elements
    ///
    /// @param other   Non-null elements to interleave
    /// @param <INPUT> Type of elements in both the input stream and argument iterator
    /// @return A non-null `InterleavingGatherer`
    @SafeVarargs
    public static <INPUT extends @Nullable Object> InterleavingGatherer<INPUT> interleaveWith(final INPUT... other) {
        return new InterleavingGatherer<>(other);
    }

    /// Intersperse the given `intersperseElement` between each element of the input stream.
    ///
    /// @param intersperseElement The element to intersperse, which may be null
    /// @param <INPUT> The type of elements in the stream and the element to intersperse
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> intersperse(final INPUT intersperseElement) {
        return new IntersperseGatherer<>(intersperseElement);
    }

    /// Emit the `count` largest `Comparable` elements of the input stream, largest first. Elements that compare as
    /// equal are emitted in encounter order, and when they tie for the last place the earliest is kept, so the result
    /// matches `sorted(Comparator.reverseOrder()).limit(count)`. Null elements are ignored.
    ///
    /// Holds at most `count` elements and emits them once the input stream is exhausted, so it does not work on
    /// infinite streams.
    ///
    /// @param count   Number of elements to emit, must not be negative.
    /// @param <INPUT> Type of elements in the input and output stream; must implement `Comparable`
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Comparable<? super INPUT>> Gatherer<INPUT, ?, INPUT> largest(final int count) {
        return SmallestLargestGatherer.largest(count);
    }

    /// Emit the `count` largest elements of the input stream according to the given `Comparator`, largest first.
    /// Elements that compare as equal are emitted in encounter order, and when they tie for the last place the
    /// earliest is kept, so the result matches `sorted(comparator.reversed()).limit(count)`. Null elements are passed
    /// to the `comparator`.
    ///
    /// Holds at most `count` elements and emits them once the input stream is exhausted, so it does not work on
    /// infinite streams.
    ///
    /// @param count      Number of elements to emit, must not be negative.
    /// @param comparator A non-null `Comparator` that orders the elements
    /// @param <INPUT>    Type of elements in the input and output stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> largestBy(
            final int count,
            final Comparator<? super INPUT> comparator
    ) {
        return SmallestLargestGatherer.largestBy(count, comparator);
    }

    /// Perform a mapping operation given the element being mapped and its zero-based index.
    ///
    /// @param mappingFunction A non-null function to map input to output, given an input and its zero-based index
    /// @param <INPUT>         Type of elements in the input stream
    /// @param <OUTPUT>        Type of elements in the output stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object, OUTPUT extends @Nullable Object> Gatherer<INPUT, ?, OUTPUT> mapIndexed(
            final BiFunction<? super Long, ? super INPUT, ? extends OUTPUT> mappingFunction) {
        return SimpleIndexingGatherers.mapIndexed(mappingFunction);
    }

    /// Create a Stream that represents the moving geometric mean of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// @param windowSize The trailing number of elements to include in the geometric mean, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingGeometricMean(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                StatisticAccumulators.GeometricMeanAccumulator::moving
        );
    }

    /// Create a Stream that represents the moving geometric mean of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// @param windowSize      The trailing number of elements to include in the geometric mean, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving geometric mean calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingGeometricMeanBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                StatisticAccumulators.GeometricMeanAccumulator::moving
        );
    }

    /// Create a Stream that represents the moving harmonic mean of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// If the reciprocals of the values cancel out to zero (for example `1` and `-1`), the harmonic mean is undefined
    /// and nothing is emitted for that element. A value of `0` throws an `ArithmeticException`.
    ///
    /// @param windowSize The trailing number of elements to include in the harmonic mean, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingHarmonicMean(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                StatisticAccumulators.HarmonicMeanAccumulator::new
        );
    }

    /// Create a Stream that represents the moving harmonic mean of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// If the reciprocals of the values cancel out to zero (for example `1` and `-1`), the harmonic mean is undefined
    /// and nothing is emitted for that element. A value of `0` throws an `ArithmeticException`.
    ///
    /// @param windowSize      The trailing number of elements to include in the harmonic mean, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving harmonic mean calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingHarmonicMeanBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                StatisticAccumulators.HarmonicMeanAccumulator::new
        );
    }

    /// Create a stream that represents the moving maximum value over the previous `windowSize` elements.
    ///
    /// @param <INPUT> Type of elements in the input and output stream; must implement `Comparable`
    /// @param windowSize How large the lookback window is, must be at least 2
    /// @return A non-null `MinMaxGatherer`
    public static <INPUT extends @Nullable Comparable<? super INPUT>> MinMaxGatherer<INPUT> movingMax(final int windowSize) {
        return MinMaxGatherer.movingUsingComparable(windowSize, false);
    }

    /// Create a stream that represents the moving maximum value over the previous `windowSize` elements,
    /// as calculated by the given `Comparator`.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @param windowSize How large the lookback window is, must be at least 2
    /// @param comparator A non-null comparator to use to compare stream elements
    /// @return A non-null `MinMaxGatherer`
    public static <INPUT extends @Nullable Object> MinMaxGatherer<INPUT> movingMaxBy(
            final int windowSize,
            final Comparator<? super INPUT> comparator
    ) {
        return MinMaxGatherer.movingUsingComparator(windowSize, false, comparator);
    }

    /// Create a Stream that represents the simple moving mean of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// @param windowSize The number of elements to average, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingMean(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                StatisticAccumulators.MeanAccumulator::new
        );
    }

    /// Create a Stream that represents the simple moving mean of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// @param windowSize      The number of elements to average, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving average calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingMeanBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                StatisticAccumulators.MeanAccumulator::new
        );
    }

    /// Create a Stream that represents the moving median of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// @param windowSize The trailing number of elements to calculate the median over, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingMedian(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                () -> new StatisticAccumulators.PercentileAccumulator(StatisticAccumulators.PercentileAccumulator.MEDIAN)
        );
    }

    /// Create a Stream that represents the moving median of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// @param windowSize      The trailing number of elements to calculate the median from. Must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving median calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingMedianBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                () -> new StatisticAccumulators.PercentileAccumulator(StatisticAccumulators.PercentileAccumulator.MEDIAN)
        );
    }

    /// Create a stream that represents the moving minimum value over the previous `windowSize` elements.
    ///
    /// @param <INPUT> Type of elements in the input and output stream; must implement `Comparable`
    /// @param windowSize How large the lookback window is, must be at least 2
    /// @return A non-null `MinMaxGatherer`
    public static <INPUT extends @Nullable Comparable<? super INPUT>> MinMaxGatherer<INPUT> movingMin(final int windowSize) {
        return MinMaxGatherer.movingUsingComparable(windowSize, true);
    }

    /// Create a stream that represents the moving minimum value over the previous `windowSize` elements,
    /// as calculated by the given `Comparator`.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @param windowSize How large the lookback window is, must be at least 2
    /// @param comparator A non-null comparator to use to compare stream elements
    /// @return A non-null `MinMaxGatherer`
    public static <INPUT extends @Nullable Object> MinMaxGatherer<INPUT> movingMinBy(
            final int windowSize,
            final Comparator<? super INPUT> comparator
    ) {
        return MinMaxGatherer.movingUsingComparator(windowSize, true, comparator);
    }

    /// Create a Stream that represents the moving `percentile` of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements. Values between ranks are linearly interpolated (R-7).
    ///
    /// @param percentile The percentile to calculate, between 0 and 100, inclusive.
    /// @param windowSize The trailing number of elements to calculate the percentile over, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingPercentile(
            final double percentile,
            final int windowSize
    ) {
        final BigDecimal validPercentile = StatisticAccumulators.PercentileAccumulator.percentileOf(percentile);
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                () -> new StatisticAccumulators.PercentileAccumulator(validPercentile)
        );
    }

    /// Create a Stream that represents the moving `percentile` of `BigDecimal` objects mapped from a
    /// `Stream<INPUT>` via a `mappingFunction` and looking back `windowSize` number of elements. Values between
    /// ranks are linearly interpolated (R-7).
    ///
    /// @param percentile      The percentile to calculate, between 0 and 100, inclusive.
    /// @param windowSize      The trailing number of elements to calculate the percentile over, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving percentile calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingPercentileBy(
            final double percentile,
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        final BigDecimal validPercentile = StatisticAccumulators.PercentileAccumulator.percentileOf(percentile);
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                () -> new StatisticAccumulators.PercentileAccumulator(validPercentile)
        );
    }

    /// Create a Stream that represents the moving product of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// @param windowSize The trailing number of elements to multiply, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingProduct(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize, Function.identity(),
                StatisticAccumulators.ProductAccumulator::moving
        );
    }

    /// Create a Stream that represents the moving product of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// @param windowSize      The trailing number of elements to multiply, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving product calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingProductBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                StatisticAccumulators.ProductAccumulator::moving
        );
    }

    /// Create a Stream that represents the moving root mean square of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// @param windowSize The trailing number of elements to calculate the root mean square over, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingRootMeanSquare(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                StatisticAccumulators.RootMeanSquareAccumulator::new
        );
    }

    /// Create a Stream that represents the moving root mean square of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// @param windowSize      The trailing number of elements to calculate the root mean square over, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving root mean square calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingRootMeanSquareBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                StatisticAccumulators.RootMeanSquareAccumulator::new
        );
    }

    /// Create a Stream that represents the moving standard deviation of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// @param dataset    Whether to treat the elements in the window as a `Population` or a `Sample` of a larger population
    /// @param windowSize The trailing number of elements to calculate the standard deviation over, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingStandardDeviation(
            final Dataset dataset,
            final int windowSize
    ) {
        mustNotBeNull(dataset, "Dataset must not be null");
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                () -> new StatisticAccumulators.StdDevAccumulator(dataset)
        );
    }

    /// Create a Stream that represents the moving standard deviation of `BigDecimal` objects mapped from a
    /// `Stream<INPUT>` via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// @param dataset         Whether to treat the elements in the window as a `Population` or a `Sample` of a larger population
    /// @param windowSize      The trailing number of elements to calculate the standard deviation over, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving standard deviation calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingStandardDeviationBy(
            final Dataset dataset,
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        mustNotBeNull(dataset, "Dataset must not be null");
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                () -> new StatisticAccumulators.StdDevAccumulator(dataset)
        );
    }

    /// Create a Stream of `StatisticalSummary` objects describing a `Stream<BigDecimal>`, looking back
    /// `windowSize` number of elements. The sample variance and sample standard deviation are `null` until
    /// the window holds at least two values.
    ///
    /// @param windowSize The trailing number of elements to summarize, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, StatisticalSummary> movingStatistics(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                () -> new StatisticAccumulators.StatisticalSummaryAccumulator(true)
        );
    }

    /// Create a Stream of `StatisticalSummary` objects describing `BigDecimal` objects mapped from a
    /// `Stream<INPUT>` via a `mappingFunction`, looking back `windowSize` number of elements. The sample variance
    /// and sample standard deviation are `null` until the window holds at least two values.
    ///
    /// @param windowSize      The trailing number of elements to summarize, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be
    ///                        summarized
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, StatisticalSummary> movingStatisticsBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                () -> new StatisticAccumulators.StatisticalSummaryAccumulator(true)
        );
    }

    /// Create a Stream that represents the moving sum of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// @param windowSize The trailing number of elements to add, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingSum(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                StatisticAccumulators.SumAccumulator::new
        );
    }

    /// Create a Stream that represents the moving sum of `BigDecimal` objects mapped from a `Stream<INPUT>`
    /// via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// @param windowSize      The trailing number of elements to multiply, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving sum calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingSumBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize, mappingFunction,
                StatisticAccumulators.SumAccumulator::new
        );
    }

    /// Create a Stream that represents the moving variance of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements.
    ///
    /// @param dataset    Whether to treat the elements in the window as a `Population` or a `Sample` of a larger population
    /// @param windowSize The trailing number of elements to calculate the variance over, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingVariance(
            final Dataset dataset,
            final int windowSize
    ) {
        mustNotBeNull(dataset, "Dataset must not be null");
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                () -> new StatisticAccumulators.VarianceAccumulator(dataset)
        );
    }

    /// Create a Stream that represents the moving variance of `BigDecimal` objects mapped from a
    /// `Stream<INPUT>` via a `mappingFunction` and looking back `windowSize` number of elements.
    ///
    /// @param dataset         Whether to treat the elements in the window as a `Population` or a `Sample` of a larger population
    /// @param windowSize      The trailing number of elements to calculate the variance over, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the moving variance calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingVarianceBy(
            final Dataset dataset,
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        mustNotBeNull(dataset, "Dataset must not be null");
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                () -> new StatisticAccumulators.VarianceAccumulator(dataset)
        );
    }

    /// Create a Stream that represents the linearly weighted moving mean of a `Stream<BigDecimal>` looking
    /// back `windowSize` number of elements. The oldest element in the window has weight 1, and each element after
    /// it has a weight one higher, so the newest element has the highest weight, `windowSize`. This is the same as
    /// calling [#movingWeightedMean(List)] with the weights 1 through `windowSize`. While the window is not yet full,
    /// the newest weights are used.
    ///
    /// @param windowSize The number of elements to average, must be greater than 1.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingWeightedMean(final int windowSize) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                Function.identity(),
                () -> new StatisticAccumulators.WeightedMeanAccumulator(windowSize)
        );
    }

    /// Create a Stream that represents the weighted moving mean of a `Stream<BigDecimal>` using the given `weights`.
    /// The window size is the number of weights. The result is the sum of each element multiplied by its weight,
    /// divided by the sum of the weights, so the weights do not need to add up to 1.
    ///
    /// Weights are ordered from oldest to newest: the first weight applies to the oldest element in the window and
    /// the last weight applies to the newest. While the window is not yet full, the newest weights are used.
    ///
    /// Weights of zero are allowed, but if the newest weights used for a partial window sum to zero, the mean is
    /// undefined and nothing is emitted for that element. For example, weights `[1, 1, 0]` emit nothing for the
    /// first element. A list whose weights all sum to zero is rejected.
    ///
    /// @param weights One weight per element in the window, oldest to newest. Must contain at least 2 non-null,
    ///                non-negative values that do not sum to zero.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingWeightedMean(final List<? extends BigDecimal> weights) {
        final List<BigDecimal> validWeights = StatisticAccumulators.CustomWeightedMeanAccumulator.validatedWeights(weights);
        return new BigDecimalMovingStatGatherer<>(
                validWeights.size(),
                Function.identity(),
                () -> new StatisticAccumulators.CustomWeightedMeanAccumulator(validWeights)
        );
    }

    /// Create a Stream that represents the weighted moving mean of a `Stream<BigDecimal>` using the given `weights`.
    /// This is the same as calling [#movingWeightedMean(List)] with the `weights` as a list; see that method for how
    /// the weights are applied.
    ///
    /// @param weights One weight per element in the window, oldest to newest. Must contain at least 2 non-null,
    ///                non-negative values that do not sum to zero.
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static BigDecimalMovingStatGatherer<@Nullable BigDecimal, BigDecimal> movingWeightedMean(final BigDecimal... weights) {
        mustNotBeNull(weights, "Weights must not be null");
        return movingWeightedMean(Arrays.asList(weights));
    }

    /// Create a Stream that represents the linearly weighted moving mean of `BigDecimal` objects mapped from a
    /// `Stream<INPUT>` via a `mappingFunction` and looking back `windowSize` number of elements. The oldest element
    /// in the window has weight 1, and each element after it has a weight one higher, so the newest element has the
    /// highest weight, `windowSize`. This is the same as calling [#movingWeightedMeanBy(List, Function)] with the
    /// weights 1 through `windowSize`. While the window is not yet full, the newest weights are used.
    ///
    /// @param windowSize      The number of elements to average, must be greater than 1.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the weighted moving mean calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingWeightedMeanBy(
            final int windowSize,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalMovingStatGatherer<>(
                windowSize,
                mappingFunction,
                () -> new StatisticAccumulators.WeightedMeanAccumulator(windowSize)
        );
    }

    /// Create a Stream that represents the weighted moving mean of `BigDecimal` objects mapped from a
    /// `Stream<INPUT>` via a `mappingFunction`, using the given `weights`. The window size is the number of weights.
    /// The result is the sum of each element multiplied by its weight, divided by the sum of the weights, so the
    /// weights do not need to add up to 1.
    ///
    /// Weights are ordered from oldest to newest: the first weight applies to the oldest element in the window and
    /// the last weight applies to the newest. While the window is not yet full, the newest weights are used.
    ///
    /// Weights of zero are allowed, but if the newest weights used for a partial window sum to zero, the mean is
    /// undefined and nothing is emitted for that element. For example, weights `[1, 1, 0]` emit nothing for the
    /// first element. A list whose weights all sum to zero is rejected.
    ///
    /// @param weights         One weight per element in the window, oldest to newest. Must contain at least 2
    ///                        non-null, non-negative values that do not sum to zero.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the weighted moving mean calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalMovingStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalMovingStatGatherer<INPUT, BigDecimal> movingWeightedMeanBy(
            final List<? extends BigDecimal> weights,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        final List<BigDecimal> validWeights = StatisticAccumulators.CustomWeightedMeanAccumulator.validatedWeights(weights);
        return new BigDecimalMovingStatGatherer<>(
                validWeights.size(),
                mappingFunction,
                () -> new StatisticAccumulators.CustomWeightedMeanAccumulator(validWeights)
        );
    }

    /// Emit elements in the input stream ordered by frequency in the direction specified. Elements are emitted wrapped
    /// in `WithCount<INPUT>` objects that carry the element and the number of occurrences.
    ///
    /// Note: This consumes the entire stream and holds it in memory, so it will not work on infinite
    /// streams and may cause memory pressure on very large streams.
    ///
    /// @param order A non-null `Frequency`, whether the most or least frequent elements are emitted first
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, WithCount<INPUT>> orderByFrequency(final Frequency order) {
        return new FrequencyGatherer<>(order);
    }

    /// Peek at each element along with its zero-based index.
    ///
    /// @param <INPUT> The type of elements in the input stream
    /// @param peekingConsumer A non-null consumer to peek at each element and its index
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> peekIndexed(
            final BiConsumer<? super Long, ? super INPUT> peekingConsumer) {
        return SimpleIndexingGatherers.peekIndexed(peekingConsumer);
    }

    /// Emit each element of an already sorted stream along with its rank, one-based, with a gap after ties.
    /// Adjacent elements that compare as equal share a rank, and the next rank skips by the size of the tie,
    /// so `10, 20, 20, 30` is ranked `1, 2, 2, 4`.
    /// The stream must already be sorted in either direction. Input that is not sorted is not detected, and
    /// produces ranks that are not meaningful.
    ///
    /// @param <INPUT> Type of elements in the input stream, which must be comparable to itself
    /// @return A non-null `Gatherer`
    public static <INPUT extends Comparable<? super INPUT>> Gatherer<INPUT, ?, WithRank<INPUT>> rank() {
        return RankGatherer.standard(Comparator.naturalOrder());
    }

    /// Emit each element of an already sorted stream along with its rank, one-based, with a gap after ties.
    /// Adjacent elements for which the `comparator` returns 0 share a rank, and the next rank skips by the size
    /// of the tie, so `10, 20, 20, 30` is ranked `1, 2, 2, 4`.
    /// The stream must already be sorted in either direction as measured by the `comparator`. Input that is not
    /// sorted is not detected, and produces ranks that are not meaningful.
    ///
    /// @param comparator The non-null comparator used to decide whether two adjacent elements tie
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, WithRank<INPUT>> rankBy(final Comparator<? super INPUT> comparator) {
        return RankGatherer.standard(comparator);
    }

    /// Repeatedly emit the input stream to the output stream a given number of times.
    /// Note: This implementation consumes the entire input stream into memory, so it must be used on finite streams.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @param repeats Number of times to emit the input stream, must not be negative. 0 emits nothing and stops reading the input
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> repeat(final int repeats) {
        return RepeatingGatherer.ofFinite(repeats);
    }

    /// Repeatedly emit the input stream to the output stream infinitely.
    /// Note: This implementation consumes the entire input stream into memory, so it must be used on finite streams.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> repeatInfinitely() {
        return RepeatingGatherer.ofInfinite();
    }

    /// Reverse the order of the input Stream.
    ///
    /// Note: This consumes the entire stream and holds it in memory, so it will not work on infinite
    /// streams and may cause memory pressure on very large streams.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> reverse() {
        return new ReversingGatherer<>();
    }

    /// Consume the entire stream and emit its elements rotated in the direction specified `distance` number of spaces
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @param direction Which direction to rotate the stream in
    /// @param distance Distance to rotate elements
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> rotate(final Rotate direction, final int distance) {
        return new RotateGatherer<>(direction, distance);
    }

    /// Create a Stream that is the running geometric mean of `Stream<BigDecimal>`
    ///
    /// @return BigDecimalRunningStatGatherer
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningGeometricMean() {
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                StatisticAccumulators.GeometricMeanAccumulator::running
        );
    }

    /// Create a Stream that is the running geometric mean of `BigDecimal` objects as mapped by
    /// the given function. This is useful when paired with the `withOriginal` function.
    ///
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the running geometric mean calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningGeometricMeanBy(
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                StatisticAccumulators.GeometricMeanAccumulator::running
        );
    }

    /// Create a Stream that is the running harmonic mean of `Stream<BigDecimal>`
    ///
    /// If the reciprocals of the values cancel out to zero (for example `1` and `-1`), the harmonic mean is undefined
    /// and nothing is emitted for that element. A value of `0` throws an `ArithmeticException`.
    ///
    /// @return BigDecimalRunningStatGatherer
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningHarmonicMean() {
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                StatisticAccumulators.HarmonicMeanAccumulator::new
        );
    }

    /// Create a Stream that is the running harmonic mean of `BigDecimal` objects as mapped by
    /// the given function. This is useful when paired with the `withOriginal` function.
    ///
    /// If the reciprocals of the values cancel out to zero (for example `1` and `-1`), the harmonic mean is undefined
    /// and nothing is emitted for that element. A value of `0` throws an `ArithmeticException`.
    ///
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the running harmonic mean calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningHarmonicMeanBy(
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                StatisticAccumulators.HarmonicMeanAccumulator::new
        );
    }

    /// Emit the running maximum value of `Comparable` elements in the input stream.
    ///
    /// @param <INPUT> Type of elements in the input and output stream; must implement `Comparable`
    /// @return A non-null `MinMaxGatherer`
    public static <INPUT extends @Nullable Comparable<? super INPUT>> MinMaxGatherer<INPUT> runningMax() {
        return MinMaxGatherer.runningUsingComparable(false);
    }

    /// Emit the running maximum value element in the input stream, according to the given `Comparator`.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @param comparator A non-null `Comparator<? super INPUT>` to base the calculation on
    /// @return A non-null `MinMaxGatherer`
    public static <INPUT extends @Nullable Object> MinMaxGatherer<INPUT> runningMaxBy(
            final Comparator<? super INPUT> comparator
    ) {
        return MinMaxGatherer.runningUsingComparator(false, comparator);
    }

    /// Create a Stream that is the running mean of `Stream<BigDecimal>`
    ///
    /// @return BigDecimalRunningStatGatherer
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningMean() {
        return new BigDecimalRunningStatGatherer<>(Function.identity(), StatisticAccumulators.MeanAccumulator::new);
    }

    /// Create a Stream that is the running mean of `BigDecimal` objects as mapped by
    /// the given function. This is useful when paired with the `withOriginal` function.
    ///
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the running mean calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningMeanBy(
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalRunningStatGatherer<>(mappingFunction, StatisticAccumulators.MeanAccumulator::new);
    }

    /// Create a `Stream<BigDecimal>` that represents the running median of a `Stream<BigDecimal>`.
    ///
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningMedian() {
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                () -> new StatisticAccumulators.PercentileAccumulator(StatisticAccumulators.PercentileAccumulator.MEDIAN)
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running mediation of `BigDecimal`
    /// objects mapped from a `Stream<INPUT>` via a `mappingFunction`.
    ///
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the median calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningMedianBy(
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                () -> new StatisticAccumulators.PercentileAccumulator(StatisticAccumulators.PercentileAccumulator.MEDIAN)
        );
    }

    /// Emit the running minimum value of `Comparable` elements in the input stream.
    ///
    /// @param <INPUT> Type of elements in the input and output stream; must implement `Comparable`
    /// @return A non-null `MinMaxGatherer`
    public static <INPUT extends @Nullable Comparable<? super INPUT>> MinMaxGatherer<INPUT> runningMin() {
        return MinMaxGatherer.runningUsingComparable(true);
    }

    /// Emit the running minimum value element in the input stream, according to the given `Comparator`.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @param comparator A non-null `Comparator<? super INPUT>` to base the calculation on
    /// @return A non-null `MinMaxGatherer`
    public static <INPUT extends @Nullable Object> MinMaxGatherer<INPUT> runningMinBy(
            final Comparator<? super INPUT> comparator
    ) {
        return MinMaxGatherer.runningUsingComparator(true, comparator);
    }

    /// Create a `Stream<BigDecimal>` that represents the running `percentile` of a `Stream<BigDecimal>`. Values
    /// between ranks are linearly interpolated (R-7). Every value seen is retained, so memory grows with the length
    /// of the stream.
    ///
    /// @param percentile The percentile to calculate, between 0 and 100, inclusive.
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningPercentile(
            final double percentile
    ) {
        final BigDecimal validPercentile = StatisticAccumulators.PercentileAccumulator.percentileOf(percentile);
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                () -> new StatisticAccumulators.PercentileAccumulator(validPercentile)
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running `percentile` of `BigDecimal` objects mapped
    /// from a `Stream<INPUT>` via a `mappingFunction`. Values between ranks are linearly interpolated (R-7). Every
    /// value seen is retained, so memory grows with the length of the stream.
    ///
    /// @param percentile      The percentile to calculate, between 0 and 100, inclusive.
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the percentile calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningPercentileBy(
            final double percentile,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        final BigDecimal validPercentile = StatisticAccumulators.PercentileAccumulator.percentileOf(percentile);
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                () -> new StatisticAccumulators.PercentileAccumulator(validPercentile)
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running product of a `Stream<BigDecimal>`.
    ///
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningProduct() {
        return new BigDecimalRunningStatGatherer<>(Function.identity(), StatisticAccumulators.ProductAccumulator::running);
    }

    /// Create a `Stream<BigDecimal>` that represents the running product of `BigDecimal` objects mapped
    /// from a `Stream<INPUT>` via a `mappingFunction`.
    ///
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the product calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningProductBy(
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalRunningStatGatherer<>(mappingFunction, StatisticAccumulators.ProductAccumulator::running);
    }

    /// Create a `Stream<BigDecimal>` that represents the running root mean square of a `Stream<BigDecimal>`.
    ///
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningRootMeanSquare() {
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                StatisticAccumulators.RootMeanSquareAccumulator::new
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running root mean square of `BigDecimal` objects mapped
    /// from a `Stream<INPUT>` via a `mappingFunction`.
    ///
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the running root mean square calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningRootMeanSquareBy(
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                StatisticAccumulators.RootMeanSquareAccumulator::new
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running standard deviation of a `Stream<BigDecimal>`.
    ///
    /// @param dataset Whether to treat the elements seen so far as a `Population` or a `Sample` of a larger population
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningStandardDeviation(
            final Dataset dataset
    ) {
        mustNotBeNull(dataset, "Dataset must not be null");
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                () -> new StatisticAccumulators.StdDevAccumulator(dataset)
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running standard deviation of `BigDecimal` objects mapped
    /// from a `Stream<INPUT>` via a `mappingFunction`.
    ///
    /// @param dataset         Whether to treat the elements seen so far as a `Population` or a `Sample` of a larger population
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the standard deviation calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningStandardDeviationBy(
            final Dataset dataset,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        mustNotBeNull(dataset, "Dataset must not be null");
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                () -> new StatisticAccumulators.StdDevAccumulator(dataset)
        );
    }

    /// Create a Stream of `StatisticalSummary` objects describing a `Stream<BigDecimal>` so far. The sample
    /// variance and sample standard deviation are `null` until at least two values have been seen.
    ///
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, StatisticalSummary> runningStatistics() {
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                () -> new StatisticAccumulators.StatisticalSummaryAccumulator(false)
        );
    }

    /// Create a Stream of `StatisticalSummary` objects describing `BigDecimal` objects mapped from a
    /// `Stream<INPUT>` via a `mappingFunction` so far. The sample variance and sample standard deviation are
    /// `null` until at least two values have been seen.
    ///
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be
    ///                        summarized
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, StatisticalSummary> runningStatisticsBy(
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                () -> new StatisticAccumulators.StatisticalSummaryAccumulator(false)
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running sum of a `Stream<BigDecimal>`.
    ///
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningSum() {
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                StatisticAccumulators.SumAccumulator::new
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running sum of `BigDecimal` objects mapped
    /// from a `Stream<INPUT>` via a `mappingFunction`.
    ///
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the running sum calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningSumBy(
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                StatisticAccumulators.SumAccumulator::new
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running variance of a `Stream<BigDecimal>`.
    ///
    /// @param dataset Whether to treat the elements seen so far as a `Population` or a `Sample` of a larger population
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static BigDecimalRunningStatGatherer<@Nullable BigDecimal, BigDecimal> runningVariance(
            final Dataset dataset
    ) {
        mustNotBeNull(dataset, "Dataset must not be null");
        return new BigDecimalRunningStatGatherer<>(
                Function.identity(),
                () -> new StatisticAccumulators.VarianceAccumulator(dataset)
        );
    }

    /// Create a `Stream<BigDecimal>` that represents the running variance of `BigDecimal` objects mapped
    /// from a `Stream<INPUT>` via a `mappingFunction`.
    ///
    /// @param dataset         Whether to treat the elements seen so far as a `Population` or a `Sample` of a larger population
    /// @param mappingFunction A function to map `<INPUT>` objects to `BigDecimal`, the results of which will be used
    ///                        in the variance calculation
    ///                        It may return `null`, which is skipped unless `treatNullAs*()` replaces it.
    /// @param <INPUT>         Type of elements in the input stream, to be remapped to `BigDecimal` by the `mappingFunction`
    /// @return A non-null `BigDecimalRunningStatGatherer`
    public static <INPUT extends @Nullable Object> BigDecimalRunningStatGatherer<INPUT, BigDecimal> runningVarianceBy(
            final Dataset dataset,
            final Function<? super INPUT, ? extends @Nullable BigDecimal> mappingFunction
    ) {
        mustNotBeNull(dataset, "Dataset must not be null");
        return new BigDecimalRunningStatGatherer<>(
                mappingFunction,
                () -> new StatisticAccumulators.VarianceAccumulator(dataset)
        );
    }

    /// Perform a fixed size sampling over the input stream. This method uses the Reservoir method internally, which
    /// should guarantee the correct number of elements returned. If the stream is shorter than the specified `sampleSize`
    /// then all elements are emitted. Elements will be emitted in the order in which they are encountered.
    /// This implementation reads the entire stream before emitting any results making it inappropriate for infinite streams.
    ///
    /// Each run of the returned Gatherer creates its own `RandomGenerator` via `RandomGenerator.getDefault()`.
    ///
    /// @param sampleSize Number of elements to sample, must not be negative. 0 emits nothing and stops reading the input
    /// @param <INPUT> Type of elements in the input and output stream
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> sampleFixedSize(final int sampleSize) {
        return SampleFixedSizeGatherer.of(sampleSize, RandomGenerator::getDefault);
    }

    /// Perform a fixed size sampling over the input stream. This method uses the Reservoir method internally, which
    /// should guarantee the correct number of elements returned. If the stream is shorter than the specified `sampleSize`
    /// then all elements are emitted. Elements will be emitted in the order in which they are encountered.
    /// This implementation reads the entire stream before emitting any results making it inappropriate for infinite streams.
    ///
    /// Note: The given `randomGenerator` is used by every run of the returned Gatherer. Most `RandomGenerator`
    /// implementations are not thread-safe, so do not use the returned Gatherer from multiple threads at the same time.
    ///
    /// @param sampleSize Number of elements to sample, must not be negative. 0 emits nothing and stops reading the input
    /// @param randomGenerator A non-null `RandomGenerator` to use as a random source for the sampling
    /// @param <INPUT> Type of elements in the input and output stream
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> sampleFixedSize(
            final int sampleSize,
            final RandomGenerator randomGenerator
    ) {
        mustNotBeNull(randomGenerator, "RandomGenerator must not be null");
        return SampleFixedSizeGatherer.of(sampleSize, () -> randomGenerator);
    }

    /// Perform a percentage-based sampling over the input stream. This method uses Bernoulli sampling internally
    /// (each element is kept independently with a probability of `percentage`), so the number of elements emitted
    /// to the downstream may not be strictly in line with the given `percentage`.
    /// Elements will be emitted in the order in which they are encountered.
    ///
    /// Each run of the returned Gatherer creates its own `RandomGenerator` via `RandomGenerator.getDefault()`.
    ///
    /// @param percentage Percentage of elements that should be sampled, on average, between 0.0 and 1.0 inclusive. 0.0 emits nothing and stops reading the input
    /// @param <INPUT> Type of elements in the input and output stream
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> samplePercentage(final double percentage) {
        return SamplePercentageGatherers.bernoulli(percentage, RandomGenerator::getDefault);
    }

    /// Perform a percentage-based sampling over the input stream. This method uses Bernoulli sampling internally
    /// (each element is kept independently with a probability of `percentage`), so the number of elements emitted
    /// to the downstream may not be strictly in line with the given `percentage`.
    /// Elements will be emitted in the order in which they are encountered.
    ///
    /// Note: The given `randomGenerator` is used by every run of the returned Gatherer. Most `RandomGenerator`
    /// implementations are not thread-safe, so do not use the returned Gatherer from multiple threads at the same time.
    ///
    /// @param percentage Percentage of elements that should be sampled, on average, between 0.0 and 1.0 inclusive. 0.0 emits nothing and stops reading the input
    /// @param randomGenerator A non-null `RandomGenerator` to use as a random source for the sampling
    /// @param <INPUT> Type of elements in the input and output stream
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> samplePercentage(
            final double percentage,
            final RandomGenerator randomGenerator
    ) {
        mustNotBeNull(randomGenerator, "RandomGenerator must not be null");
        return SamplePercentageGatherers.bernoulli(percentage, () -> randomGenerator);
    }

    ///  Perform a scan over every element in the input stream along with its index
    ///
    /// @param <INPUT>      Type of elements in the input stream
    /// @param <OUTPUT>     Type elements are accumulated to
    /// @param initialValue Initial value of the scan
    /// @param scanFunction Function that performs the accumulation given an element, its index, and the carry value
    /// @return A non-null Gatherer
    public static <INPUT extends @Nullable Object, OUTPUT extends @Nullable Object> Gatherer<INPUT, ?, OUTPUT> scanIndexed(
            final Supplier<? extends OUTPUT> initialValue,
            final IndexedAccumulatorFunction<? super OUTPUT, ? super INPUT, ? extends OUTPUT> scanFunction
    ) {
        return new AccumulatingGatherer<>(true, initialValue, scanFunction);
    }

    /// Shuffle the input stream into a random order.
    ///
    /// Note: This consumes the entire stream and holds it in memory, so it will not work on infinite
    /// streams and may cause memory pressure on very large streams.
    ///
    /// Note: The returned Gatherer uses a single `RandomGenerator` from `RandomGenerator.getDefault()`, which is not
    /// guaranteed to be thread-safe. Do not use the returned Gatherer from multiple threads at the same time.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> shuffle() {
        return new ShufflingGatherer<>(RandomGenerator.getDefault());
    }

    /// Shuffle the input stream into a random order.
    ///
    /// Note: This consumes the entire stream and holds it in memory, so it will not work on infinite
    /// streams and may cause memory pressure on very large streams.
    ///
    /// Note: The given `randomGenerator` is used by every run of the returned Gatherer. Most `RandomGenerator`
    /// implementations are not thread-safe, so do not use the returned Gatherer from multiple threads at the same time.
    ///
    /// @param randomGenerator A non-null `RandomGenerator` to use as a random source for the shuffle
    /// @param <INPUT>         Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> shuffle(final RandomGenerator randomGenerator) {
        return new ShufflingGatherer<>(randomGenerator);
    }

    /// Emit the `count` smallest `Comparable` elements of the input stream, smallest first. Elements that compare as
    /// equal are emitted in encounter order, and when they tie for the last place the earliest is kept, so the result
    /// matches `sorted().limit(count)`. Null elements are ignored.
    ///
    /// Holds at most `count` elements and emits them once the input stream is exhausted, so it does not work on
    /// infinite streams.
    ///
    /// @param count   Number of elements to emit, must not be negative.
    /// @param <INPUT> Type of elements in the input and output stream; must implement `Comparable`
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Comparable<? super INPUT>> Gatherer<INPUT, ?, INPUT> smallest(final int count) {
        return SmallestLargestGatherer.smallest(count);
    }

    /// Emit the `count` smallest elements of the input stream according to the given `Comparator`, smallest first.
    /// Elements that compare as equal are emitted in encounter order, and when they tie for the last place the
    /// earliest is kept, so the result matches `sorted(comparator).limit(count)`. Null elements are passed
    /// to the `comparator`.
    ///
    /// Holds at most `count` elements and emits them once the input stream is exhausted, so it does not work on
    /// infinite streams.
    ///
    /// @param count      Number of elements to emit, must not be negative.
    /// @param comparator A non-null `Comparator` that orders the elements
    /// @param <INPUT>    Type of elements in the input and output stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> smallestBy(
            final int count,
            final Comparator<? super INPUT> comparator
    ) {
        return SmallestLargestGatherer.smallestBy(count, comparator);
    }

    /// Take every nth element of the stream.
    ///
    /// @param count   The number of the elements to keep, must be at least 2
    /// @param <INPUT> Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> takeEveryNth(final int count) {
        if (count < 2) {
            throw new IllegalArgumentException("Count must be a minimum of 2");
        }
        return filterIndexed((index, _) -> index % count == 0);
    }

    /// Emit the last `count` elements from the stream. If there are fewer than `count` elements they are all emitted.
    ///
    /// @param count   Number of elements to return, must not be negative. 0 emits nothing and stops reading the input
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> takeLast(final int count) {
        return LastGatherer.of(count);
    }

    /// Keep only the run of elements at the end of the stream that match the `predicate`, emitted in their original
    /// order once the input stream ends. Only the current run of matching elements is held in memory.
    ///
    /// @param predicate A non-null `Predicate`, called once for each element
    /// @param <INPUT>   Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> takeLastWhile(
            final Predicate<? super INPUT> predicate
    ) {
        return LastWhileGatherers.takeLastWhile(predicate);
    }

    /// Take elements from the input stream until the `predicate` is met, including the first element that
    /// matches the `predicate`.
    ///
    /// @param predicate A non-null predicate function
    /// @param <INPUT>   Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> takeUntil(
            final Predicate<? super INPUT> predicate
    ) {
        return new TakeUntilGatherer<>(predicate);
    }

    /// Take elements from the input stream while the `predicate` holds, and stop at the first element that fails
    /// it, which is not emitted. The `predicate` takes both the element and its zero-based index.
    ///
    /// @param predicate A non-null `BiPredicate<? super Long, ? super INPUT>` where the `Long` is the zero-based index
    ///                  of the element being tested, and the `INPUT` is the element itself.
    /// @param <INPUT>   Type of elements in both the input and output streams
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> takeWhileIndexed(
            final BiPredicate<? super Long, ? super INPUT> predicate
    ) {
        return SimpleIndexingGatherers.takeWhileIndexed(predicate);
    }

    /// Limit the number of elements in the stream to some number per period. When the limit is reached,
    /// consumption is paused until a new period starts and the count resets.
    ///
    /// @param amount   A positive number of elements to allow per period
    /// @param duration A positive duration for the length of the period
    /// @param <INPUT>  Type of elements in the input stream
    /// @return A non-null `ThrottlingGatherer`
    public static <INPUT extends @Nullable Object> ThrottlingGatherer<INPUT> throttle(
            final int amount,
            final Duration duration
    ) {
        return new ThrottlingGatherer<>(ThrottlingGatherer.LimitRule.Pause, amount, duration);
    }

    /// Emit only those elements that occur in the input stream a single time.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> uniquelyOccurring() {
        return new DistinctKeyGatherer<>(Function.identity(), DistinctKeyGatherer.OnRepeat.RemoveAll);
    }

    /// Emit only those elements that occur in the input stream a single time, as identified by the given `mappingFunction`.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @param mappingFunction A non-null function, the results of which will be used to check for consecutive duplication. It may return `null`.
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> uniquelyOccurringBy(
            final Function<? super INPUT, ? extends @Nullable Object> mappingFunction
    ) {
        return new DistinctKeyGatherer<>(mappingFunction, DistinctKeyGatherer.OnRepeat.RemoveAll);
    }

    /// Create windows over the elements of the input stream that are `windowSize` in length, sliding over `stepping` number of elements
    /// and optionally including partial windows at the end of the stream.
    ///
    /// @param <INPUT> Type of elements in the input and output stream
    /// @param windowSize Size of the window, must be greater than 0
    /// @param stepping Number of elements to slide over each time a window has filled, must be greater than 0
    /// @param includePartials To include left-over partial windows at the end of the stream or not
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, List<INPUT>> window(int windowSize, int stepping, boolean includePartials) {
        return new WindowGatherer<>(windowSize, stepping, includePartials);
    }

    /// Maps all elements of the stream as-is along with their 0-based index.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `SimpleIndexingGatherers`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, WithIndex<INPUT>> withIndex() {
        return SimpleIndexingGatherers.withIndex();
    }

    /// Creates a stream of `Pair<FIRST,SECOND>` objects whose values come from the stream this is called on
    /// and the argument collection
    ///
    /// @param other    A non-null iterable to zip with
    /// @param <FIRST>  Type of object in the source stream
    /// @param <SECOND> Type of object in the argument `Iterable`
    /// @return A non-null `ZipWithGatherer`
    public static <FIRST extends @Nullable Object, SECOND extends @Nullable Object> ZipWithGatherer<FIRST, SECOND> zipWith(
            final Iterable<? extends SECOND> other
    ) {
        return new ZipWithGatherer<>(other);
    }

    /// Creates a stream of `Pair<FIRST,SECOND>` objects whose values come from the stream this is called on
    /// and the argument iterator
    ///
    /// @param other    A non-null iterator to zip with
    /// @param <FIRST>  Type of object in the source stream
    /// @param <SECOND> Type of object in the argument `Iterator`
    /// @return A non-null `ZipWithGatherer`
    public static <FIRST extends @Nullable Object, SECOND extends @Nullable Object> ZipWithGatherer<FIRST, SECOND> zipWith(
            final Iterator<? extends SECOND> other
    ) {
        return new ZipWithGatherer<>(other);
    }

    /// Creates a stream of `Pair<FIRST,SECOND>` objects whose values come from the stream this is called on
    /// and the argument stream
    ///
    /// @param other    A non-null stream to zip with
    /// @param <FIRST>  Type of object in the source stream
    /// @param <SECOND> Type of object in the argument `Stream`
    /// @return A non-null `ZipWithGatherer`
    public static <FIRST extends @Nullable Object, SECOND extends @Nullable Object> ZipWithGatherer<FIRST, SECOND> zipWith(
            final Stream<? extends SECOND> other
    ) {
        return new ZipWithGatherer<>(other);
    }

    /// Creates a stream of `Pair<FIRST,SECOND>` objects whose values come from the stream this is called on
    /// and the argument elements provide as a varargs
    ///
    /// @param other    A non-zero number of elements to zip with
    /// @param <FIRST>  Type of object in the source stream
    /// @param <SECOND> Type of object in the argument `Stream`
    /// @return A non-null `ZipWithGatherer`
    @SafeVarargs
    public static <FIRST extends @Nullable Object, SECOND extends @Nullable Object> ZipWithGatherer<FIRST, SECOND> zipWith(
            final SECOND... other
    ) {
        return new ZipWithGatherer<>(other);
    }

    /// Creates a stream of `List` objects which contain each two adjacent elements in the input stream.
    ///
    /// @param <INPUT> Type of elements in the input stream
    /// @return A non-null `Gatherer`
    public static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, List<INPUT>> zipWithNext() {
        return window(2, 1, false);
    }
}
