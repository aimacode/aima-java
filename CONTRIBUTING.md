# How to contribute to aima-java

1. Pick an [open issue](https://github.com/aimacode/aima-java/issues), or a row of the [index of algorithms](README.md#index-of-algorithms) whose Code or Tests cell is missing.
2. The pseudocode of every algorithm of the book is in [aima-pseudocode](https://github.com/aimacode/aima-pseudocode); follow it, and the style of the surrounding code in `aima-core`.
3. Fork the repository, add the code and a JUnit test of it under `aima-core/src/test/java`, run the tests with `mvn -B -f aima-core/pom.xml -Dtarget.jdk.version=17 test` (after `git submodule update --init` for the datasets), and open a pull request (one change per pull request).
