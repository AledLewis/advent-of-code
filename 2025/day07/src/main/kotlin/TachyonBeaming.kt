fun main() {
    println(test.parse().let { it.splitters.solve1(it.startingCol)})
    println(puzz.parse().let { it.splitters.solve1(it.startingCol)})

    println(test.parse().let { it.splitters.solve22(it.startingCol) })
    println(puzz.parse().let { it.splitters.solve22(it.startingCol) })
}

data class Splitter(val col: Int, val row: Int)


fun List<Splitter>.solve22(col: Int): Long {
    val streams = mutableMapOf(col to 1.toLong())

    val iter = this.toMutableList()
    while (iter.isNotEmpty()) {

        val next = iter.removeFirst()
//        println("Splitter $next")
        val streamComplexity = streams[next.col]
        if (streamComplexity != null) {
            println("$next in stream ${next.col} current complexity $streamComplexity")

            streams.remove(next.col)
            streams[next.col-1] = streams.getOrElse(next.col - 1, { 0 }) + streamComplexity
            streams[next.col+ 1] =  streams.getOrElse(next.col + 1, { 0 }) + streamComplexity
            println(streams)
        }

    }
    return streams.values.sum()

}


fun List<Splitter>.solve1(col: Int): Int {
    var streams = mapOf(col to null)
    var hitCount = 0
    val iter = this.toMutableList()
    while (iter.isNotEmpty()) {
        val next = iter.removeFirst()
        if (next.col in streams) {
            hitCount++
            streams = streams.minus(next.col)

        }

    }
    return hitCount

}


data class Problem(val startingCol: Int, val splitters: List<Splitter>)

fun String.parse(): Problem = split("\n").let { Problem(it.getStartingCol(), it.parseSplitters()) }

fun List<String>.getStartingCol(): Int = get(0).indexOf("S")

fun List<String>.parseSplitters(): List<Splitter> =
    drop(1).mapIndexed { rowI, row ->
        row.mapIndexed { colI, char ->
            when (char) {
                '^' -> Splitter(colI, rowI)
                else -> null
            }

        }
    }.flatten().filterNotNull()


val test = """.......S.......
...............
.......^.......
...............
......^.^......
...............
.....^.^.^.....
...............
....^.^...^....
...............
...^.^...^.^...
...............
..^...^.....^..
...............
.^.^.^.^.^...^.
..............."""


// `puzz` holds the personal puzzle input and lives in the gitignored Input.kt.
// See Input.kt.template to recreate it from your own Advent of Code account.
