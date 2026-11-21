import kotlin.collections.indexOfLast

fun main() {
    println(
        puzz
            .parse()
            .let { (p,r) ->
                r.map {heuristics(it, p)}
            }
            .groupBy { it.tag }
            .mapValues { it.value.size }
    )
}

enum class Tag {
    GRID_MUCH_BIGGER,
    GRID_MUCH_TOO_SMALL,
    OH_NO_WERE_GOING_TO_HAVE_TO_THINK
}

data class Heuristics(
    val maxGridSize: Int,
    val numberCells: Int,
    val threeThreesNeeded: Int,
    val threeThreesAvailable: Int,
    val tag: Tag
)

fun heuristics(requirement: Requirements, presents: List<Present>): Heuristics {

    val boxes = requirement.xSize / 3 * requirement.ySize / 3
    val size = requirement.xSize * requirement.ySize

    val totalPresentCells = requirement.presents.mapIndexed { index, present ->
        presents[index].numberCells * present
    }.sum()

    val totalpresents = requirement.presents.sum()

    val tag = when {
        boxes > totalpresents -> Tag.GRID_MUCH_BIGGER
        size < totalPresentCells -> Tag.GRID_MUCH_TOO_SMALL
        else -> Tag.OH_NO_WERE_GOING_TO_HAVE_TO_THINK
    }
    return Heuristics(size, totalPresentCells, totalpresents, size, tag)


}

data class Present(val mask: List<List<Int>>) {
//    val rowSize: Int = mask.maxOf { inner -> inner.indexOfLast { it == 1 } - inner.indexOfFirst { it == 1 } +1 }
//    val colSize: Int = (0..<mask[0].size)
//        .maxBy { x ->  (0..<mask.size)
//            .map { y ->
//                mask[y][x]
//            }.let {colList ->  colList.indexOfLast { it == 1 }  -  colList.indexOfLast { it ==1 } } } +1
//    val boundingBoxSize = rowSize * colSize
//    val

    val numberCells = mask.sumOf { it.sum() }

}

data class Requirements(val xSize: Int, val ySize: Int, val presents: List<Int>)
data class Problem(val presents: List<Present>, val requirements: List<Requirements>)

fun String.parse(): Problem {
    val lines = split("\n")
    val startPacking = lines.indexOfFirst { s -> "\\d+x\\d+".toRegex().containsMatchIn(s) }
    val presentLines = lines.subList(0, startPacking)
    val packingLines = lines.subList(startPacking, lines.size)

    val pit = presentLines.iterator()

    val presents = mutableListOf<Present>()

    while (pit.hasNext()) {
        //drop line
        pit.next()
        val lines = mutableListOf<List<Int>>()
        var curr = pit.next()
        while (curr.isNotEmpty()) {
            lines.add(curr.map { if (it == '#') 1 else 0 })
            curr = pit.next()
        }
        presents.add(Present(lines))
    }

    val requrements = packingLines.map { pline ->
        val colonIndex = pline.indexOfFirst { it == ':' }
        val (x, y) = pline.take(colonIndex).split("x").let { it[0].toInt() to it[1].toInt() }
        val requirements = pline.drop(colonIndex + 1).trim().split(" ").map { it.toInt() }

        Requirements(x, y, requirements)

    }



    return Problem(presents, requrements)


}


// `puzz` holds the personal puzzle input and lives in the gitignored Input.kt.
// See Input.kt.template to recreate it from your own Advent of Code account.