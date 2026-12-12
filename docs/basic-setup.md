# Basic User Setup

SOMns uses Git, Python 3, and `mx`. The launcher can install the pinned
`mx` and LabsJDK. A C toolchain and the build dependencies required by
Graal are needed for libgraal and Native Image.

## Build and run SOMns

```bash
git clone https://github.com/smarr/SOMns.git
cd SOMns
./som --setup mx
./som --setup labsjdk
export PATH="$(realpath ../mx):$PATH"
export JAVA_HOME="$PWD/libs/jvmci"
mx build
./som -G core-lib/Hello.ns
```

`./som --setup truffle-commit-id` prints the Graal revision used by the suite.
SOMns and TruffleSOM can share sibling `mx` and Graal checkouts when they
use the same revision.

## Run with Graal

```bash
mx --env libgraal build
./som core-lib/Hello.ns
```

`mx --env graal build` and `./som -LG` select the Java-based Graal compiler.

## Build a native executable

```bash
mx build-native-image-tool
mx build-native
mx tests-native
```

The executable is `som-native`. Use `mx build-native --no-jit` to build
`som-native-interp` with the interpreter alone.
