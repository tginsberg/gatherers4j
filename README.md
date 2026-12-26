<h1 align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/gatherers4j/static/brand/gatherers4j-lockup-dark.svg">
    <img src="docs/gatherers4j/static/brand/gatherers4j-lockup.svg" alt="Gatherers4j" width="420">
  </picture>
</h1>

A library of useful [Stream Gatherers](https://openjdk.org/jeps/485) (custom intermediate operations) for Java 25+.

See [the full set of documentation](https://tginsberg.github.io/gatherers4j/) for information on how to use Gatherers4j.

# Installing

To use this library, add it as a dependency to your build. This library has one transitive
dependency - the [JSpecify](https://jspecify.dev/) set of annotations for static analysis tools.

**Maven**

Add the following dependency to `pom.xml`.

```xml

<dependency>
    <groupId>com.ginsberg</groupId>
    <artifactId>gatherers4j</artifactId>
    <version>0.16.0</version>
</dependency>
```

**Gradle**

Add the following dependency to `build.gradle` or `build.gradle.kts`

```groovy
implementation("com.ginsberg:gatherers4j:0.16.0")
```


# Gatherers In This Library

For convenience, the full list of gatherers in this library are broken into five categories:

1. [Sequence Operations](#sequence-operations)
2. [Filtering and Selection](#filtering-and-selection)
3. [Grouping and Windowing](#grouping-and-windowing)
4. [Validation and Constraints](#validation-and-constraints)
5. [Mathematical Operations](#mathematical-operations)

## Sequence Operations

Gatherers that reorder, combine, or manipulate the sequence of elements.

| Function                                                                                                        | Purpose                                                                                                                                             |
|-----------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------|
| [`crossWith(source)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/crosswith/)               | Emit each element of the source stream with each element of the given `iterable`, `iterator`, `stream`, or varargs as a `Pair` to the output stream |
| [`denseRank()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/denserank/)               | Rank a sorted stream with no gaps after ties                                                                                                        |
| [`denseRankBy(comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/denserankby/) | Rank a sorted stream with no gaps after ties, using a `Comparator`                                                                                  |
| [`fillBackward()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/fillbackward/)         | Replace each null element with the next non-null element after it                                                                                   |
| [`fillForward()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/fillforward/)           | Replace each null element with the most recent non-null element before it                                                                           |
| [`flatMapIndexed(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/flatmapindexed/)   | Replace each element with the elements of a `Stream` produced from the element and its zero-based index                                             |
| [`foldIndexed(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/foldindexed/)         | Perform a fold over the input stream where each element is included along with its zero-based index                                                 |
| [`interleaveWith(other)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/interleavewith/)     | Creates a stream of alternating objects from the input stream and the argument `iterable`, `iterator`, `stream`, or varargs                         |
| [`intersperse(element)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/intersperse/)    | Put `element` between each pair of adjacent elements in the stream                                                                                  |
| [`mapIndexed()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/mapindexed/)             | Perform a mapping operation given the element being mapped and its zero-based index.                                                                |
| [`orderByFrequency()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/orderbyfrequency/) | Returns a stream where elements are ordered in either ascending or descending frequency contained in `WithCount<T>` wrapper objects.                |
| [`peekIndexed()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/peekindexed/)           | Peek at each element of the stream along with its zero-based index                                                                                  |
| [`rank()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/rank/)                         | Rank a sorted stream, skipping ranks after ties                                                                                                     |
| [`rankBy(comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/rankby/)           | Rank a sorted stream, skipping ranks after ties, using a `Comparator`                                                                               |
| [`repeat(n)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/repeat/)                    | Repeat the input stream `n` times to the output stream                                                                                              |
| [`repeatInfinitely()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/repeatinfinitely/) | Repeat the input stream to the output stream forever (or until some downstream operation stops it)                                                  |
| [`reverse()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/reverse/)                   | Reverse the order of the stream                                                                                                                     |
| [`rotate(direction, n)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/rotate/)         | Rotate the stream `n` elements to direction specified. Stores entire stream into memory.                                                            |
| [`scanIndexed(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/scanindexed/)         | Performs a scan on the input stream using the given function, and includes the index of the elements                                                |
| [`shuffle()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/shuffle/)                   | Shuffle the stream into a random order, optionally taking a `RandomGenerator`                                                                       |
| [`throttle(amount, duration)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/throttle/) | Limit stream elements to `amount` elements over `duration`, pausing until a new `duration` period starts                                            |
| [`withIndex()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/withindex/)               | Maps all elements of the stream as-is along with their 0-based index                                                                                |
| [`zipWith(other)`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/zipwith/)                   | Creates a stream of `Pair` objects whose values come from the input stream and argument `iterable`, `iterator`, `stream`, or varargs                |
| [`zipWithNext()`](https://tginsberg.github.io/gatherers4j/gatherers/sequence-operations/zipwithnext/)           | Creates a stream of `List` objects via a sliding window of width 2 and stepping 1                                                                   |      

## Filtering and Selection

Gatherers that select or remove elements based on some criteria.

| Function                                                                                                                           | Purpose                                                                                                                        |
|------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------|
| [`debounce(amount, duration)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/debounce/)                | Limit stream elements to `amount` elements over `duration`, dropping any elements over the limit until a new `duration` starts |
| [`dedupeConsecutive()`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/dedupeconsecutive/)              | Remove consecutive duplicates from a stream                                                                                    |
| [`dedupeConsecutiveBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/dedupeconsecutiveby/)        | Remove consecutive duplicates from a stream as returned by `fn`                                                                |
| [`distinctBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/distinctby/)                          | Emit only distinct elements from the stream, as measured by `fn`                                                               |
| [`distinctLatestBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/distinctlatestby/)              | Emit only the latest of each distinct element from the stream, as measured by `fn`                                             |
| [`dropEveryNth(n)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/dropeverynth/)                       | Drop every `n`<sup>th</sup> element from the input stream                                                                       |
| [`dropLast(n)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/droplast/)                               | Keep all but the last `n` elements of the stream                                                                               |
| [`dropLastWhile(predicate)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/droplastwhile/)            | Drop the run of elements at the end of the stream that match the `predicate`                                                   |
| [`dropWhileIndexed(predicate)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/dropwhileindexed/)      | Drop elements while a predicate, which takes both the element and its zero-based index, holds, then emit the rest            |
| [`filterIndexed()`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/filterindexed/)                      | Filter a stream according to a given predicate, which takes both the item being examined and its zero-based index.             |
| [`filterInstanceOf(validTypes)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/filterinstanceof/)                  | Filter the elements in the stream to only include elements of the given types.                                                 |
| [`filterNotNull()`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/filternotnull/)                       | Remove null elements from a stream, narrowing the output type to non-null.                                                     |
| [`filterOrdered(order)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/filterordered/)                 | Filter the input stream of `Comparable` objects so that it is strictly in the given `order`                                       |                                                                                           |
| [`filterOrderedBy(order, comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/filterorderedby/) | Filter the input stream of objects so that it contains only elements in the given `order`, as measured by a given `Comparator` |
| [`largest(n)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/largest/)                                 | Emit the `n` largest elements, largest first                                                                                   |
| [`largestBy(n, comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/largestby/)                 | Emit the `n` largest elements as measured by the `comparator`, largest first                                                   |
| [`sampleFixedSize(n)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/samplefixedsize/)                 | Perform a fixed size sampling over the input stream, optionally taking a `RandomGenerator`.                                    |
| [`samplePercentage(d)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/samplepercentage/)               | Perform a percentage-based sampling over the input stream, optionally taking a `RandomGenerator`.                              |                                                                                                                               | 
| [`smallest(n)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/smallest/)                               | Emit the `n` smallest elements, smallest first                                                                                 |
| [`smallestBy(n, comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/smallestby/)               | Emit the `n` smallest elements as measured by the `comparator`, smallest first                                                 |
| [`takeEveryNth(n)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/takeeverynth/)                       | Keep every `n`<sup>th</sup> element from the input stream                                                                       |
| [`takeLast(n)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/takelast/)                               | Emit the last `n` values                                                                                                       |
| [`takeLastWhile(predicate)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/takelastwhile/)            | Keep only the run of elements at the end of the stream that match the `predicate`                                              |
| [`takeUntil(predicate)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/takeuntil/)                     | Take elements from the input stream until the `predicate` is met, including the first element that matches the `predicate`      |
| [`takeWhileIndexed(predicate)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/takewhileindexed/)      | Take elements while a predicate, which takes both the element and its zero-based index, holds                                  |
| [`uniquelyOccurring()`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/uniquelyoccurring/)              | Emit elements that occur a single time, dropping all others                                                                    |
| [`uniquelyOccurringBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/filtering-and-selection/uniquelyoccurringby/)        | Emit elements that occur a single time, as measured by `fn`, dropping all others                                                |

## Grouping and Windowing

Functions that group input elements by varying criteria.

| Function                                                                                                                        | Purpose                                                                                                                                                                                             |
|---------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [`batchByWeight(maxWeight, weigher)`](https://tginsberg.github.io/gatherers4j/gatherers/grouping-and-windowing/batchbyweight/)  | Group consecutive elements into `List` batches whose total weight, as measured by `weigher`, does not exceed `maxWeight`                                                                            |
| [`group()`](https://tginsberg.github.io/gatherers4j/gatherers/grouping-and-windowing/group/)                                    | Group adjacent equal elements into lists                                                                                                                                                            |
| [`groupBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/grouping-and-windowing/groupby/)                              | Group adjacent elements that are equal according to `fn` into lists                                                                                                                                 | 
| [`groupOrdered(order)`](https://tginsberg.github.io/gatherers4j/gatherers/grouping-and-windowing/groupordered/)                 | Group `Comparable` elements in the input stream to lists in the given order                                                                                                                         |
| [`groupOrderedBy(order, comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/grouping-and-windowing/grouporderedby/) | Group elements in the given `order` as measured by a `Comparator` to lists                                                                                                                          |
| [`window(windowSize, stepping, includePartials)`](https://tginsberg.github.io/gatherers4j/gatherers/grouping-and-windowing/window/)                                  | Create windows over the elements of the input stream that are `windowSize` in length, sliding over `stepping` number of elements and optionally including partial windows at the end of the stream. |

## Validation and Constraints

Functions that enforce conditions on the stream.

| Function                                                                                                                      | Purpose                                                                                                                                                                                            |
|-------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [`ensureAllMatch(predicate)`](https://tginsberg.github.io/gatherers4j/gatherers/validation-and-constraints/ensureallmatch/)   | Ensure that every element matches the `predicate`, and fail otherwise.                                                                                                                             |
| [`ensureAnyMatch(predicate)`](https://tginsberg.github.io/gatherers4j/gatherers/validation-and-constraints/ensureanymatch/)   | Ensure that at least one element matches the `predicate`, and fail otherwise.                                                                                                                      |
| [`ensureDistinct()`](https://tginsberg.github.io/gatherers4j/gatherers/validation-and-constraints/ensuredistinct/)            | Ensure that every element in the input stream is distinct, and fail otherwise.                                                                                                                     |
| [`ensureDistinctBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/validation-and-constraints/ensuredistinctby/)      | Ensure that every element in the input stream is distinct, as measured by `fn`, and fail otherwise.                                                                                                |
| [`ensureNoneMatch(predicate)`](https://tginsberg.github.io/gatherers4j/gatherers/validation-and-constraints/ensurenonematch/) | Ensure that no element matches the `predicate`, and fail otherwise.                                                                                                                                |
| [`ensureOrdered(order)`](https://tginsberg.github.io/gatherers4j/gatherers/validation-and-constraints/ensureordered/)     | Ensure that the input stream of `Comparable` objects is ordered according to the `order` (increasing, decreasing, non-increasing, non-decreasing), and fail otherwise.                         |                                                                                           |
| [`ensureOrderedBy(order, comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/validation-and-constraints/ensureorderedby/) | Ensure that the input stream of objects is ordered according to the `order` (increasing, decreasing, non-increasing, non-decreasing), as measured by a given `Comparator`, and fail otherwise. |
| [`ensureSize(sizeType, n)`](https://tginsberg.github.io/gatherers4j/gatherers/validation-and-constraints/ensuresize/)         | Ensure the stream is `n` elements long with reference to `sizeType` (equals, less/greater than, less/greater than or equal to), and fail otherwise.                                                |

## Mathematical Operations

Functions performing calculations over the stream.

| Function                                                                                                                                                    | Purpose                                                                                                                                                          |
|-------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [`exponentialMovingAverageWithAlpha(alpha)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/exponentialmovingaveragewithalpha/)             | Create an exponential average of `BigDecimal` values, with the given `alpha`.                                                                                    |
| [`exponentialMovingAverageWithAlphaBy(alpha, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/exponentialmovingaveragewithalphaby/)     | Create an exponential average of `BigDecimal` values with the given `alpha`, as mapped via `fn`.                                                                 |
| [`exponentialMovingAverageWithPeriod(periods)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/exponentialmovingaveragewithperiod/)         | Create an exponential average of `BigDecimal` values, with the given number of `periods`.                                                                        |
| [`exponentialMovingAverageWithPeriodBy(periods, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/exponentialmovingaveragewithperiodby/) | Create an exponential average of `BigDecimal` values with the given number of `periods`, as mapped via `fn`.                                                     |
| [`movingGeometricMean(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movinggeometricmean/)                                 | Create a moving geometric mean of `BigDecimal` objects over the previous `window` values.                                                                       |
| [`movingGeometricMeanBy(window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movinggeometricmeanby/)                             | Create a moving geometric mean of `BigDecimal` objects over the previous `window` values, as mapped via `fn`.                                                   |
| [`movingHarmonicMean(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingharmonicmean/)                                 | Create a moving harmonic mean of `BigDecimal` objects over the previous `window` values.                                                                       |
| [`movingHarmonicMeanBy(window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingharmonicmeanby/)                             | Create a moving harmonic mean of `BigDecimal` objects over the previous `window` values, as mapped via `fn`.                                                   |
| [`movingMax(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingmax/)                                                            | Create a `Stream<T>` representing the moving maximum over the previous `window` elements, where `T` implements `Comparable<T>`.                                  |
| [`movingMaxBy(window, comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingmaxby/)                                            | Create a `Stream<T>` representing the moving maximum over the previous `window` elements, according to the given `Comparator`.                                   |
| [`movingMean(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingmean/)                                                          | Create a moving mean of `BigDecimal` values over the previous `window` values.                                                                                   |
| [`movingMeanBy(window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingmeanby/)                                                  | Create a moving mean of `BigDecimal` values over the previous `window` values, as mapped via `fn`.                                                               |
| [`movingMedian(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingmedian/)                                                      | Create a Stream that represents the moving median of a `Stream<BigDecimal>` looking back `window` number of elements.                                            |
| [`movingMedianBy(window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingmedianby/)                                              | Create a Stream that represents the moving median of `BigDecimal` objects mapped from a `Stream<INPUT>` via a `fn` and looking back `window` number of elements. |
| [`movingMin(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingmin/)                                                            | Create a `Stream<T>` representing the moving minimum over the previous `window` elements, where `T` implements `Comparable<T>`.                                  |
| [`movingMinBy(window, comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingminby/)                                            | Create a `Stream<T>` representing the moving minimum over the previous `window` elements, according to the given `Comparator`.                                   |
| [`movingPercentile(percentile, window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingpercentile/)                                  | Create a Stream that represents the moving `percentile` of a `Stream<BigDecimal>` looking back `window` number of elements.                                      |
| [`movingPercentileBy(percentile, window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingpercentileby/)                          | Create a Stream that represents the moving `percentile` of `BigDecimal` objects mapped from a `Stream<INPUT>` via a `fn` and looking back `window` number of elements.|
| [`movingProduct(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingproduct/)                                                    | Create a moving product of `BigDecimal` objects over the previous `window` values.                                                                               |
| [`movingProductBy(window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingproductby/)                                            | Create a moving product of `BigDecimal` objects over the previous `window` values, as mapped via `fn`.                                                           |
| [`movingRootMeanSquare(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingrootmeansquare/)                               | Create a moving root mean square of `BigDecimal` objects over the previous `window` values.                                                                     |
| [`movingRootMeanSquareBy(window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingrootmeansquareby/)                           | Create a moving root mean square of `BigDecimal` objects over the previous `window` values, as mapped via `fn`.                                                 |
| [`movingStandardDeviation(dataset, window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingstandarddeviation/)                       | Create a moving standard deviation of `BigDecimal` objects over the previous `window` values, as either a population or a sample.                                |
| [`movingStandardDeviationBy(dataset, window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingstandarddeviationby/)               | Create a moving standard deviation of `BigDecimal` objects over the previous `window` values, as mapped via `fn`, as either a population or a sample.            |
| [`movingStatistics(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingstatistics/)                                              | Create a moving `StatisticalSummary` (count, sum, mean, min, max, variance, standard deviation) of `BigDecimal` objects over the previous `window` values.       |
| [`movingStatisticsBy(window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingstatisticsby/)                                      | Create a moving `StatisticalSummary` of `BigDecimal` objects over the previous `window` values, as mapped via `fn`.                                              |
| [`movingSum(window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingsum/)                                                            | Create a moving sum of `BigDecimal` objects over the previous `window` values.                                                                                   |
| [`movingSumBy(window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingsumby/)                                                    | Create a moving sum of `BigDecimal` objects over the previous `window` values, as mapped via `fn`.                                                               |
| [`movingVariance(dataset, window)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingvariance/)                                        | Create a moving variance of `BigDecimal` objects over the previous `window` values, as either a population or a sample.                                          |
| [`movingVarianceBy(dataset, window, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingvarianceby/)                                 | Create a moving variance of `BigDecimal` objects over the previous `window` values, as mapped via `fn`, as either a population or a sample.                      |
| [`movingWeightedMean(window or weights)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingweightedmean/)                               | Create a linearly weighted moving mean of `BigDecimal` objects over the previous `window` values, or a moving mean using custom `weights` ordered oldest to newest. |
| [`movingWeightedMeanBy(window or weights, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/movingweightedmeanby/)                       | Create a linearly weighted moving mean of `BigDecimal` objects over the previous `window` values, or a moving mean using custom `weights` ordered oldest to newest, as mapped via `fn`. |
| [`runningGeometricMean()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runninggeometricmean/)                                         | Create a running geometric mean of `BigDecimal` values.                                                                                                          |
| [`runningGeometricMeanBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runninggeometricmeanby/)                                   | Create a running geometric mean of `BigDecimal` values as mapped via `fn`.                                                                                       |
| [`runningHarmonicMean()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningharmonicmean/)                                         | Create a running harmonic mean of `BigDecimal` values.                                                                                                          |
| [`runningHarmonicMeanBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningharmonicmeanby/)                                   | Create a running harmonic mean of `BigDecimal` values as mapped via `fn`.                                                                                       |
| [`runningMax()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningmax/)                                                                | Create a `Stream<T>` representing the running maximum of the input stream, where `T` implements `Comparable<T>`.                                                 |
| [`runningMaxBy(comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningmaxby/)                                                  | Create a `Stream<T>` representing the running maximum of the input stream, according to the given `Comparator`.                                                  |
| [`runningMean()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningmean/)                                                              | Create a running mean of `BigDecimal` values.                                                                                                                    |
| [`runningMeanBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningmeanby/)                                                        | Create a running mean of `BigDecimal` values as mapped via `fn`.                                                                                                 |
| [`runningMedian()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningmedian/)                                                          | Create a `Stream<BigDecimal>` that represents the running median of a `Stream<BigDecimal>`.                                                                      |
| [`runningMedianBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningmedianby/)                                                    | Create a `Stream<BigDecimal>` that represents the running median of `BigDecimal` objects mapped from a `Stream<INPUT>` via a `fn`.                               |
| [`runningMin()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningmin/)                                                                | Create a `Stream<T>` representing the running minimum of the input stream, where `T` implements `Comparable<T>`.                                                 |
| [`runningMinBy(comparator)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningminby/)                                                  | Create a `Stream<T>` representing the running minimum of the input stream, according to the given `Comparator`.                                                  |
| [`runningPercentile(percentile)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningpercentile/)                                        | Create a `Stream<BigDecimal>` that represents the running `percentile` of a `Stream<BigDecimal>`.                                                                |
| [`runningPercentileBy(percentile, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningpercentileby/)                                | Create a `Stream<BigDecimal>` that represents the running `percentile` of `BigDecimal` objects mapped from a `Stream<INPUT>` via a `fn`.                         |
| [`runningProduct()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningproduct/)                                                        | Create a stream of `BigDecimal` objects representing the running product.                                                                                        |                                                          |
| [`runningProductBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningproductby/)                                                  | Create a stream of `BigDecimal` objects as mapped from the input via `fn`, representing the running product.                                                     |
| [`runningRootMeanSquare()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningrootmeansquare/)                                     | Create a stream of `BigDecimal` objects representing the running root mean square.                                                                              |
| [`runningRootMeanSquareBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningrootmeansquareby/)                                 | Create a stream of `BigDecimal` objects as mapped from the input via `fn`, representing the running root mean square.                                            |
| [`runningStandardDeviation(dataset)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningstandarddeviation/)                             | Create a stream of `BigDecimal` objects representing the running standard deviation, as either a population or a sample.                                         |
| [`runningStandardDeviationBy(dataset, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningstandarddeviationby/)                     | Create a stream of `BigDecimal` objects as mapped from the input via `fn`, representing the running standard deviation, as either a population or a sample.      |
| [`runningStatistics()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningstatistics/)                                                  | Create a stream of `StatisticalSummary` objects (count, sum, mean, min, max, variance, standard deviation) describing the values seen so far.                    |
| [`runningStatisticsBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningstatisticsby/)                                            | Create a stream of `StatisticalSummary` objects describing the values seen so far, as mapped via `fn`.                                                           |
| [`runningSum()`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningsum/)                                                                | Create a stream of `BigDecimal` objects representing the running sum.                                                                                            |
| [`runningSumBy(fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningsumby/)                                                          | Create a stream of `BigDecimal` objects as mapped from the input via `fn`, representing the running sum.                                                         |
| [`runningVariance(dataset)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningvariance/)                                               | Create a stream of `BigDecimal` objects representing the running variance, as either a population or a sample.                                                   |
| [`runningVarianceBy(dataset, fn)`](https://tginsberg.github.io/gatherers4j/gatherers/mathematical/runningvarianceby/)                                       | Create a stream of `BigDecimal` objects as mapped from the input via `fn`, representing the running variance, as either a population or a sample.                |

# Contributing

Please feel free to file issues for change requests or bugs. If you would like to contribute new functionality, please
contact me before starting work!

Copyright © 2024-2026 by Todd Ginsberg
