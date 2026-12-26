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

import org.jspecify.annotations.Nullable;

import java.util.stream.Gatherer;

public class FillGatherers {

    static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> fillBackward() {
        return Gatherer.ofSequential(
                BackwardState::new,
                Gatherer.Integrator.ofGreedy((state, element, downstream) -> {
                    if (element == null) {
                        state.pendingNulls++;
                        return !downstream.isRejecting();
                    }
                    final long copies = state.pendingNulls + 1;
                    state.pendingNulls = 0;
                    return pushCopies(element, copies, downstream);
                }),
                (state, downstream) -> pushCopies(null, state.pendingNulls, downstream)
        );
    }

    static <INPUT extends @Nullable Object> Gatherer<INPUT, ?, INPUT> fillForward() {
        return Gatherer.ofSequential(
                ForwardState<INPUT>::new,
                Gatherer.Integrator.ofGreedy((state, element, downstream) -> {
                    if (element != null) {
                        state.lastSeen = element;
                    }
                    return downstream.push(state.lastSeen);
                })
        );
    }

    // Push the element the given number of times, stopping as soon as the downstream rejects.
    private static <INPUT extends @Nullable Object> boolean pushCopies(
            final @Nullable INPUT element,
            final long copies,
            final Gatherer.Downstream<? super INPUT> downstream
    ) {
        for (long i = 0; i < copies && !downstream.isRejecting(); i++) {
            downstream.push(element);
        }
        return !downstream.isRejecting();
    }

    private static class BackwardState {
        long pendingNulls;
    }

    private static class ForwardState<INPUT extends @Nullable Object> {
        @Nullable
        INPUT lastSeen;
    }
}
