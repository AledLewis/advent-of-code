package util

import (
	"os"
)

func check(e error) {
	if e != nil {
		panic(e)
	}
}

func ReadToStr(path string) string {
	f, err := os.ReadFile(path)

	check(err)

	return string(f)
}
