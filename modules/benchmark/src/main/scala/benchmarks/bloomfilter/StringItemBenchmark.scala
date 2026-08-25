package benchmarks.bloomfilter

import bloomfilter.mutable.BloomFilter as LegacyBloomFilter
import org.openjdk.jmh.annotations.{ Benchmark, Fork, Level, Param, Scope, Setup, State, TearDown }
import org.openjdk.jmh.infra.Blackhole
import se.thanh.pds.bloomfilter.{
  BloomFilter as CurrentBloomFilter,
  OffHeapBloomFilter as CurrentOffHeapBloomFilter
}

import scala.util.Random

@Fork(
  value = 1,
  jvmArgsAppend = Array("-Xmx1G", "--add-opens=java.base/java.lang=ALL-UNNAMED")
)
@State(Scope.Benchmark)
class StringItemBenchmark:

  private val itemsExpected     = 100000000L
  private val falsePositiveRate = 0.01

  @Param(Array("8", "32", "257", "1024"))
  var length: Int = compiletime.uninitialized

  @Param(Array("latin1", "utf16"))
  var charset: String = compiletime.uninitialized

  @Param(Array("10", "100", "1000"))
  var batchSize: Int = compiletime.uninitialized

  private var items: Array[String]                              = compiletime.uninitialized
  private var currentOnHeap: CurrentBloomFilter[String]         = compiletime.uninitialized
  private var currentOffHeap: CurrentOffHeapBloomFilter[String] = compiletime.uninitialized
  private var legacy: LegacyBloomFilter[String]                 = compiletime.uninitialized

  @Setup(Level.Trial)
  def setup(): Unit =
    val distinctPrefixLength = 3
    val random = new Random(0L)
    items = Array.tabulate(batchSize) { itemIndex =>
      val chars = Array.tabulate(length)(_ =>
        if charset == "latin1" then ('a' + random.nextInt(26)).toChar
        else (0x4e00 + random.nextInt(1000)).toChar
      )
      var remaining = itemIndex
      var charIndex = 0
      while charIndex < distinctPrefixLength do
        chars(charIndex) =
          if charset == "latin1" then ('a' + remaining % 26).toChar
          else (0x4e00 + remaining                     % 26).toChar
        remaining /= 26
        charIndex += 1
      new String(chars)
    }

    currentOnHeap = CurrentBloomFilter[String](itemsExpected, falsePositiveRate)
    currentOffHeap = CurrentBloomFilter.offHeap[String](itemsExpected, falsePositiveRate)
    legacy = LegacyBloomFilter[String](itemsExpected, falsePositiveRate)

    // Enforce the intended benchmark contract: every get measures a positive lookup.
    var index = 0
    while index < items.length do
      val item = items(index)
      currentOnHeap.add(item)
      currentOffHeap.add(item)
      legacy.add(item)
      index += 1

  @TearDown(Level.Trial)
  def tearDown(): Unit =
    try currentOffHeap.close()
    finally legacy.dispose()

  @Benchmark
  def currentOnHeapAdd(blackhole: Blackhole): Unit =
    var index = 0
    while index < items.length do
      currentOnHeap.add(items(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def currentOnHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < items.length do
      if currentOnHeap.mightContain(items(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def currentOffHeapAdd(blackhole: Blackhole): Unit =
    var index = 0
    while index < items.length do
      currentOffHeap.add(items(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def currentOffHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < items.length do
      if currentOffHeap.mightContain(items(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def legacyAdd(blackhole: Blackhole): Unit =
    var index = 0
    while index < items.length do
      legacy.add(items(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def legacyGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < items.length do
      if legacy.mightContain(items(index)) then hits += 1
      index += 1
    blackhole.consume(hits)
