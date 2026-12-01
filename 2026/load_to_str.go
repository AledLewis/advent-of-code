package main 
import (
	"os"
)

func check(e error){
	if e != nil {
		panic(e)
	}
}

func readToStr(path string) string{
	f, err := os.ReadFile(path)

	check(err)

	return string(f)
}
