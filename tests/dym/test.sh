#!/bin/bash
set -euo pipefail

SCRIPT_PATH=$(cd "$(dirname "$0")" && pwd)
SOM_DIR=$(cd "$SCRIPT_PATH/../.." && pwd)
ARCHIVE=$SCRIPT_PATH/expected-results.tar.bz2
UPDATE=false
NEEDS_UPDATE=false
case ${1:-} in
  "") ;;
  update) UPDATE=true ;;
  --coverage) echo "Java coverage tracking is disabled." ;;
  *) echo "Usage: $0 [update|--coverage]" >&2; exit 2 ;;
esac

WORK_DIR=$(mktemp -d)
trap 'rm -rf "$WORK_DIR"' EXIT
RESULTS=$WORK_DIR/results
mkdir "$RESULTS"
tar --exclude='._*' -xf "$ARCHIVE" -C "$WORK_DIR"

function runMetrics {
  local report=$1
  shift
  echo "$@"
  if ! "$SOM_DIR/som" -dm "-Ddm.metrics=$report" "-Ddm.output=$WORK_DIR/metrics.json" "$@" \
      > "$WORK_DIR/run.log" 2>&1; then
    cat "$WORK_DIR/run.log" >&2
    return 1
  fi
  cat "$WORK_DIR/run.log"
  # Worker failures can be logged even when the guest exits successfully.
  if grep -Eq 'failed for instrument class|Uncaught exception' "$WORK_DIR/run.log"; then
    return 1
  fi
  test -s "$report/method-activations.csv"
}

function compareFixture {
  local workload=$1
  if diff -r "$WORK_DIR/expected-results/$workload" "$RESULTS/$workload"; then
    return 0
  else
    local status=$?
    if $UPDATE && [[ $status == 1 ]]; then
      NEEDS_UPDATE=true
    else
      return "$status"
    fi
  fi
}

function runBenchmark {
  local bench=$1
  runMetrics "$RESULTS/$bench" --coverage "$WORK_DIR/all.gcov" \
    -G "$SOM_DIR/core-lib/Benchmarks/Harness.ns" "$@"
  compareFixture "$bench"
}

function runActorBenchmark {
  local bench=$1
  shift
  runMetrics "$RESULTS/$bench" --coverage "$WORK_DIR/all.gcov" \
    -G "$SOM_DIR/core-lib/Benchmarks/AsyncHarness.ns" "Savina.$bench" "$@"
  compareFixture "$bench"
}

function runTest {
  local test=$1
  runMetrics "$RESULTS/$test" -G "$SCRIPT_PATH/$test.ns" "$@"
  compareFixture "$test"
}

runTest ActorDynamicMetricsTests

runBenchmark LanguageFeatures.Fibonacci    1 0 2
runBenchmark LanguageFeatures.Dispatch     1 0 2
runBenchmark LanguageFeatures.Loop         1 0 2
runBenchmark LanguageFeatures.Recurse      1 0 2
runBenchmark LanguageFeatures.IntegerLoop  1 0 2
runBenchmark LanguageFeatures.FieldLoop    1 0 1

runBenchmark Sort.QuickSort  1 0 2
runBenchmark Sort.TreeSort   1 0 2
runBenchmark Sort.BubbleSort 1 0 2

runBenchmark Richards    1 0 1
runBenchmark DeltaBlue   1 0 2
runBenchmark Mandelbrot  1 0 3
runBenchmark NBody       1 0 3
runBenchmark Json        1 0 1
runBenchmark GraphSearch 1 0 1
# runBenchmark PageRank    1 0 1   # takes too long
runBenchmark Fannkuch    1 0 4
runBenchmark List        1 0 1
runBenchmark Bounce      1 0 1
runBenchmark Permute     1 0 5
runBenchmark Queens      1 0 5
runBenchmark Storage     1 0 2
runBenchmark Sieve       1 0 2
runBenchmark Towers      1 0 2

# Micro
runActorBenchmark PingPong                1 0 40000
runActorBenchmark Counting                1 0 300000
runActorBenchmark ForkJoinThroughput      1 0 3000:60
runActorBenchmark ForkJoinActorCreation   1 0 20000
runActorBenchmark ThreadRing              1 0 100:50000
runActorBenchmark Chameneos               1 0 100:20000
runActorBenchmark BigContention           1 0 500:120

# Concurrency
runActorBenchmark ConcurrentDictionary           1 0 20:600:20
runActorBenchmark ConcurrentSortedLinkedList     1 0 10:500:10:1
runActorBenchmark ProducerConsumerBoundedBuffer  1 0 40:5:5:10
runActorBenchmark Philosophers                   1 0 20:2000
runActorBenchmark SleepingBarber                 1 0 800:500:500:200
runActorBenchmark CigaretteSmokers               1 0 1000:200
runActorBenchmark LogisticsMapSeries             1 0 10000:10:346
runActorBenchmark BankTransaction                1 0 1000:10000

# Parallelism
runActorBenchmark RadixSort                1 0 10000:65536:74755
runActorBenchmark UnbalancedCobwebbedTree  1 0 10000:10:0:1
runActorBenchmark TrapezoidalApproximation 1 0 100:100000:1:5
runActorBenchmark AStarSearch              1 0 100:10
runActorBenchmark NQueens                  1 0 20:8:4


if $UPDATE && $NEEDS_UPDATE; then
  mv "$WORK_DIR/expected-results" "$WORK_DIR/previous-results"
  mv "$RESULTS" "$WORK_DIR/expected-results"
  # Stage next to the original so a failed run cannot replace the archive.
  archive_tmp=$(mktemp "$SCRIPT_PATH/.expected-results.XXXXXXXX")
  trap 'rm -rf "$WORK_DIR"; rm -f "$archive_tmp"' EXIT
  tar --exclude='._*' -cjf "$archive_tmp" -C "$WORK_DIR" expected-results
  chmod 644 "$archive_tmp"
  mv "$archive_tmp" "$ARCHIVE"
fi
