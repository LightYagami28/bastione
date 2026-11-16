# Richiama gli script esistenti (bastione: solo JDK 25, nessun altro strumento).
.PHONY: help build test clean version

help:
	@echo "make build    compila e crea out/bastione.jar"
	@echo "make test     compila e lancia i test"
	@echo "make clean    toglie out/"
	@echo "make version  stampa la versione (file VERSION)"

build:
	./build.sh build

test:
	./build.sh test

clean:
	rm -rf out

version:
	@cat VERSION
