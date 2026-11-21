import Edge.Companion.fromCorners
import java.nio.file.Files
import java.time.Instant
import kotlin.io.path.Path
import kotlin.math.absoluteValue


enum class WalkDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT


}

fun List<Edge>.write(filename: String, second: Corner, third: Corner) {
    Files.writeString(
        Path(filename),
        """<svg height="100000" width="100000" xmlns="http://www.w3.org/2000/svg">
        ${
            joinToString("\n") { """  <line x1="${it.x1}" y1="${it.y1}" x2="${it.x2}" y2="${it.y2}" style="stroke:red;stroke-width:200" />""" }
        }
        <line x1="${second.x}" y1="${third.y}" x2="${third.x}" y2="${third.y}" style="stroke:blue;stroke-width:200" />
        <line x1="${second.x}" y1="${second.y}" x2="${third.x}" y2="${second.y}" style="stroke:blue;stroke-width:200" />
        <line x1="${second.x}" y1="${second.y}" x2="${second.x}" y2="${third.y}" style="stroke:blue;stroke-width:200" />
        <line x1="${third.x}" y1="${third.y}" x2="${third.x}" y2="${second.y}" style="stroke:blue;stroke-width:200" />
        
        </svg>
    """
    )
}

data class Edge(val x1: Long, val y1: Long, val x2: Long, val y2: Long) : Iterable<Triple<Long, Long, Direction>> {
    val direction: Direction = if (x1 == x2) Direction.VERTICAL else Direction.HORIZONTAL


    override fun iterator(): Iterator<Triple<Long, Long, Direction>> =
        when (direction) {
            Direction.HORIZONTAL -> (if (x1 < x2) (x1..x2) else x1.downTo(x2)).map { Triple(it, y1, direction) }
                .iterator()

            Direction.VERTICAL -> (if (y1 < y2) (y1..y2) else y1.downTo(y2)).map { Triple(x1, it, direction) }
                .iterator()
        }

    fun crossesAt(other: Edge): Corner? {
        if (other.direction == direction) return null

        val a = this.sorted()
        val b = other.sorted()

        return when (a.direction) {
            Direction.HORIZONTAL ->
                if (b.x1 in a.x1..a.x2 && a.y1 in b.y1..b.y2)
                    Corner(b.x1, a.y1)
                else null

            Direction.VERTICAL ->
                if (b.y1 in a.y1..a.y2 && a.x1 in b.x1..b.x2)
                    Corner(a.x1, b.y1)
                else null
        }
    }

    fun sorted(): Edge =
        when (direction) {
            Direction.HORIZONTAL -> Edge(x1.coerceAtMost(x2), y1, x2.coerceAtLeast(x1), y1)
            Direction.VERTICAL -> Edge(x1, y1.coerceAtMost(y2), x1, y2.coerceAtLeast(y1))
        }


    companion object {
        fun fromCorners(corner: Corner, corner2: Corner): Edge =
            Edge(corner2.x, corner2.y, corner.x, corner.y)

        fun fromPairs(corner: Pair<Long, Long>, corner2: Pair<Long, Long>): Edge =
            Edge(corner2.first, corner2.second, corner.first, corner.second)

    }
}

fun List<Corner>.toLines(): List<Edge> = (0..<size).map { i ->
    val one = get(i)
    val two = get((i + 1) % size)
    fromCorners(one, two)
}


fun main() {

    val h1 = Edge(0, 5, 10, 5)      // horizontal
    val v1 = Edge(7, 0, 7, 10)      // vertical
    val v2 = Edge(12, 0, 12, 10)    // vertical not crossing h1
    val h2 = Edge(7, 0, 15, 0)      // horizontal

    println(h1.crossesAt(v1)) // works: 7
    println(h1.crossesAt(v2)) // should be null, check fails if your code uses endpoints incorrectly
    println(v2.crossesAt(h2)) // should be 12
    println("Day 9:")
//    println(test.parse().solve1())
//    println(puzz.parse().solve1())

//    println(test.parse().toLines().groupBy { it.length })
//    println(test.parse().solve2())
//    val v1v = Edge(0,0,0,2)
//    val v2h = Edge(0,0,2,0)
//    val v3h = Edge(1,1,-1,1)
//    val v4h = Edge(80,99,81,99)
//    val v5v = Edge(80,100,80,99)
//
//    println(" $v1v should cross $v2h as they end at a corner ${v1v.crossesAt(v2h)}")
//    println(" $v2h should cross $v1v as they end at a corner ${v2h.crossesAt(v1v)}")
//    println(" $v3h should cross $v1v at 1 ${v3h.crossesAt(v1v)}")
//    println( "$v4h should not cross $v1v as they don't interact ${v1v.crossesAt(v4h)}")
//    println( "$v1v should not cross $v4h as they don't interact ${v1v.crossesAt(v4h)}")
//    println( "$v4h should not cross $v4h as they don't interact ${v1v.crossesAt(v4h)}")
//    println( "$v4h should  cross $v5v as they interact ${v4h.crossesAt(v5v)}")
//    println( "$v5v should  cross $v4h as they interact ${v5v.crossesAt(v4h)}")

//    test.parse().solve22().also { println(it)}
    puzz.parse().solve22().also { println(it)}
}

fun List<Corner>.detectPockets(): Boolean =
    (0..<size).any {
        val x = get(it)
        drop(it).any { inner ->
            (x.x - inner.x).absoluteValue == 1L && (x.y - inner.y).absoluteValue == 1L
        }

    }

enum class Direction {
    HORIZONTAL,
    VERTICAL
}

enum class TileKind {
    RED_CORNER,
    GREEN_EDGE,
    OTHER
}

fun List<Corner>.solve22():Long {
    val lines = outerEdges().groupBy { it.direction }

    val min = Long.MIN_VALUE
    val max = Long.MAX_VALUE

    data class SearchBox(val minx: Long, val maxx: Long, val miny: Long, val maxy: Long) {
        fun isWithin(corner: Corner) = corner.x in minx..maxx && corner.y in miny..maxy
    }

    fun Corner.generateSearchBox(): SearchBox {
        val left = Edge(min, y, x, y)
        val right = Edge(x, y, max, y)
        val up = Edge(x, min, x, y)
        val down = Edge(x, y, x, max)

//        println("Left $left Right $right Up $up Down $down")

        val miny = lines[Direction.HORIZONTAL]!!.mapNotNull { line ->
            up.crossesAt(line)
//            .also { println("$left crosses $line at y $it ") }
        }.maxOf{it.y} + 1
        val maxy = lines[Direction.HORIZONTAL]!!.mapNotNull { down.crossesAt(it) }.minOf{it.y} - 1
        val minx = lines[Direction.VERTICAL]!!.mapNotNull { left.crossesAt(it) }.maxOf{it.x} + 1
        val maxx = lines[Direction.VERTICAL]!!.mapNotNull { right.crossesAt(it) }.minOf{it.x} - 1

        return SearchBox(minx, maxx, miny, maxy)
    }

    val sbs = map {
        it to it.generateSearchBox()
    }

    return sbs.map { (oit, osb) ->
        sbs.filter { (iit, isb) ->
            osb.isWithin(iit) && isb.isWithin(oit)
        }.map { (iit, _) ->
            Triple(iit.asBoxWith(oit), oit, iit)
        }
    }.flatten()
        .maxBy { it.first }
        .also { outerEdges().write("solve22_${Instant.now().epochSecond}.svg", it.second, it.third) }
        .also {
            println("""${it.second.generateSearchBox()} ${it.third.generateSearchBox()}""")
            println(it)
        }

        .first



}

fun List<Corner>.outerEdges(): List<Edge> {

    val cache = mutableMapOf<Pair<Long, Long>, TileKind>()
    forEach {
        cache[it.x to it.y] = TileKind.RED_CORNER
    }
    val lines = toLines()

    lines.forEach { edge ->
        edge.iterator().forEach {
            cache.putIfAbsent(
                it.let { (x, y, _) -> x to y },
                TileKind.GREEN_EDGE
            )
        }
    }

    val sortedCorners = this.sortedWith { c1, c2 ->
        val xc = c1.x.compareTo(c2.x)
        if (xc == 0) {
            c1.y.compareTo(c2.y)
        } else {
            xc
        }
    }

    val outerEdgeStart = sortedCorners.first().let { (x, y) -> x - 1 to y - 1 }
    println("Starting at $outerEdgeStart")

    var direction = WalkDirection.DOWN

    println("Starting by moving $direction")

    fun Pair<Long, Long>.move(walkDirection: WalkDirection): Pair<Long, Long> =
        when (walkDirection) {
            WalkDirection.UP -> first to second - 1
            WalkDirection.DOWN -> first to second + 1
            WalkDirection.LEFT -> first - 1 to second
            WalkDirection.RIGHT -> first + 1 to second
        }

    val outerEdges = mutableListOf<Edge>()
    var startingCorner = outerEdgeStart
    var current = outerEdgeStart.move(direction)

    fun WalkDirection.checkDirection() =
        when (this) {
            WalkDirection.UP -> WalkDirection.LEFT
            WalkDirection.DOWN -> WalkDirection.RIGHT
            WalkDirection.LEFT -> WalkDirection.DOWN
            WalkDirection.RIGHT -> WalkDirection.UP
        }

    fun WalkDirection.openTurn() = checkDirection()
    fun WalkDirection.closedTurn() =
        when (this) {
            WalkDirection.UP -> WalkDirection.RIGHT
            WalkDirection.DOWN -> WalkDirection.LEFT
            WalkDirection.LEFT -> WalkDirection.UP
            WalkDirection.RIGHT -> WalkDirection.DOWN
        }


    while (current != outerEdgeStart) {
        val check = current.move(direction.checkDirection())

        var next: Pair<Long, Long>
        //HANDLE OPEN CORNERS
        when (cache[check]) {
            TileKind.OTHER, null -> {

                direction = direction.openTurn()
//                println("Detected open corner at $current turning $direction")
                next = current.move(direction)
                outerEdges.add(Edge.fromPairs(startingCorner, current))
                startingCorner = current

            }

            else -> next = current.move(direction)
        }
        //HANDLE INSIDE CORNERS
        when (cache[next]) {
            TileKind.RED_CORNER, TileKind.GREEN_EDGE -> {
                direction = direction.closedTurn()
//                println("Detected closed corner at $current turning $direction")
                next = current.move(direction)
                outerEdges.add(Edge.fromPairs(startingCorner, current))
                startingCorner = current
            }

            else -> {}
        }
//        println("moving $direction from $current  to $next")
        current = next

    }
    //last one
    outerEdges.add(Edge.fromPairs(startingCorner, current))

    return outerEdges


}


//fun isInside(startingAtX: Long, startingAtY: Long, xlow: Long, xHigh: Long, yLow: Long, yHigh: Long): Boolean {
//    val unknown = mutableSetOf<Pair<Long, Long>>()
//    val candidates = mutableListOf<Pair<Long, Long>>()
//    candidates.add(Pair(startingAtX, startingAtY))
//    var isInside = true
//    do {
//        val candidate = candidates.removeFirst()
//        val (canx, cany) = candidate
//
//        if (canx <= xlow || canx >= xHigh || cany <= yLow || cany >= yHigh) {
//            candidates.clear()
//            isInside = false
//        }
//
//        val known = cache[candidate]
//        when (known) {
//            TileKind.RED_CORNER -> {}
//            TileKind.GREEN_VERTICAL -> {}
//            TileKind.GREEN_HORIZONTAL -> {}
//            TileKind.GREEN_INFILL -> {
//                //WE'RE ALREADY INSIDE THE HOUSE and we should have filled it.
//                candidates.clear()
//            }
//
//            TileKind.OTHER -> {
//                //WHAT ARE THESE TRACKS
//                candidates.clear()
//                isInside = false
//            }
//
//            null -> {
//                candidates.addFirst(canx to cany + 1)
//                candidates.addFirst(canx + 1 to cany)
//                candidates.addFirst(canx to cany - 1)
//                candidates.addFirst(canx - 1 to cany)
//            }
//
//        }
//
//
//    } while (candidates.isNotEmpty())
//
//    if (isInside) {
//        unknown.map { cache.putIfAbsent(it, TileKind.GREEN_INFILL) }
//    }
//    return isInside
//}


fun List<Corner>.solve1(): Long =
    this.map { other ->
        this.map {
            it.asBoxWith(other)
        }

    }.flatten().max()


fun String.parse(): List<Corner> = split("\n").map { it.split(",").let { Corner(it[0].toLong(), it[1].toLong()) } }

data class Corner(val x: Long, val y: Long) {
    fun asBoxWith(corner: Corner): Long = (((x - corner.x ).absoluteValue + 1) * ((y - corner.y).absoluteValue +1))
}

val test = """7,1
11,1
11,7
9,7
9,5
2,5
2,3
7,3"""

// `puzz` holds the personal puzzle input and lives in the gitignored Input.kt.
// See Input.kt.template to recreate it from your own Advent of Code account.