package main

import (
	"fmt"
	"sort"
	"strconv"
	s "strings"
)

func main() {
	test := `57
57
55
57
76
78
57
45
43
78
43
76
43
78
57
45
57
76
43
43
76`

	puzzle := readToStr("01_input.txt")

	solve1(test)
	solve1(puzzle)
	solve2(test)
	solve2(puzzle)
}

func solve1(str string) {
	var lines = s.Split(str, "\n")
	var m = make(map[string]int)
	for i := range lines {
		var str = lines[i]
		m[str] = m[str] + 1
	}
	keys := make([]string, 0, len(m))
	for k := range m {
		keys = append(keys, k)
	}

	sort.Slice(keys, func(i, j int) bool { return m[keys[i]] > m[keys[j]] })

	firstThree := keys[:3]

	prod := 1

	for win := range firstThree {
		id := firstThree[win]
		fmt.Printf("%s: %d\n", id, m[id])

		i, err := strconv.Atoi(id)

		if err != nil {
			panic(err)
		}
		prod = prod * i
	}

	fmt.Printf("Final %d\n", prod)

}

func solve2(str string) {
	var lines = s.Split(str, "\n")
	var m = make(map[string]int)
	for i := range lines {
		var str = lines[i]
		m[str] = m[str] + 1
	}
	keys := make([]string, 0, len(m))
	for k := range m {
		keys = append(keys, k)
	}

	sort.Slice(keys, func(i, j int) bool { return m[keys[i]] < m[keys[j]] })

	firstThree := keys[:3]

	prod := 1

	for win := range firstThree {
		id := firstThree[win]
		fmt.Printf("%s: %d\n", id, m[id])

		i, err := strconv.Atoi(id)

		if err != nil {
			panic(err)
		}
		prod = prod * i
	}

	fmt.Printf("Final %d\n", prod)

}
