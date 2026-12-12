# A Complete Development Setup

The [Basic User Setup](basic-setup) gives a brief set of instructions to be able
to run SOMns programs. However, it does not include the setup of Node.js,
which is needed for the Kómpos Web Debugger.

With Node.js 24 and npm, build the Kómpos client in `tools/kompos` with `npm ci`.
Run its protocol and stepping tests there with `npm test`.

<figure style="float: right; margin-right: -100px">
<img style="width: 200px;" src="../eclipse-project-outline.png" alt="Eclipse Project outline" />
<figcaption>
Eclipse Project outline.
</figcaption>
</figure>

## Using Eclipse to Develop the Interpreter

SOMns is currently developed with Eclipse. While other Java IDEs can also be
used, for brevity, we'll focus on Eclipse only.

Use Eclipse 4.42 for Java 25 development. [Eclipse 4.42 release notes](https://eclipseide.org/release/noteworthy/2026-12/)

Generate the Eclipse projects with `mx`.

```bash
mx eclipseinit
```

Run the Java style gate with the suite's LabsJDK. Set `ECLIPSE_EXE` to your
local Eclipse 4.42 executable. On Linux x86-64 the CI jobs download it with mx.

```bash
eclipse_sdk="$(mx --quiet paths --download ECLIPSE_SDK)"
export ECLIPSE_EXE="$eclipse_sdk/eclipse/eclipse"
mx gate --strict-task-filter CodeFormatCheck,Checkstyle
```

To apply formatting directly, run `mx eclipseformat --primary`.
Install the [Eclipse Checkstyle Plugin](http://eclipse-cs.sourceforge.net/#!/install)
to see Checkstyle findings in the editor.

In Eclipse, use *File* -> *Import...* -> *Existing Projects into Workspace*.
Select the directory that contains SOMns and Graal and enable nested project search.

I like to import the Truffle projects into a separate Truffle working set. This
makes working in Eclipse with many projects easier.

The result should be looking roughly, but not exactly like in the screenshot on
the right.

For debugging the interpreter with Eclipse, create an Eclipse run configuration
for the `somns` project. The main class is `som.Launcher`. To run for instance  the
Mandelbrot benchmark, add the following as program arguments:

    core-lib/Benchmarks/Harness.ns Mandelbrot 2 0 500

In VM arguments, enable assertions with:

    -ea -esa

I personally start the various SOMns programs from the command line:

```bash
./som -d -G core-lib/Benchmarks/Harness.ns Mandelbrot 2 0 500
```

For this approach, we need a *Remote Java Application* debug configuration
in Eclipse. After starting SOMns, it should tell you that it is waiting on port
`8000`, which is used as the port in the Eclipse debug configuration.

### Summary

A brief list of steps:

1. Follow [Basic User Setup](basic-setup) to install mx and LabsJDK. For IDE and
   debugger development, install Eclipse 4.42 and Node.js 24.

2. Create Truffle Eclipse projects: `mx eclipseinit`

3. Import Eclipse projects

4. Build SOMns with `mx build`

## Setting up and using the Kómpos Debugger

Kómpos is a web-based debugger to work with SOMns' advanced concurrency
features.

### Build SOMns and Kómpos Debugger

Run the debugger with the Kómpos client built and an existing SOM program.

`./som  -G  -wd pathToFile`. The `-wd` indicates that we want to use the
"web debugger", i.e., Kómpos.
For example, we can run a simple ping/pong actor program from the SOMns folder:

```bash
cd SOMns
./som  -G  -wd tools/kompos/tests/pingpong.ns
```

The terminal indicates that the debugger has started with the following log:

```
[DEBUGGER] Initialize HTTP and WebSocket Server for Debugger
[DEBUGGER] Started WebSocket Servers
[DEBUGGER]   Message Handler: 7977
[DEBUGGER]   Trace Handler:   7978
[DEBUGGER] Started HTTP Server
[DEBUGGER]   URL: http://localhost:8880/index.html
[DEBUGGER] Waiting for debugger to connect.
[DEBUGGER] Debugger connected.
```

Open the URL printed at startup in your browser. The default is
[http://localhost:8880/index.html](http://localhost:8880/index.html).


To have the debugger stop automatically, we can add `1 halt.` in the source code
before running Kómpos. We can add it for instance in the `benchmark` method
like this:

```
public benchmark = (
  | ping pong completionPP p |
  1 halt.
  completionPP:: actors createPromisePair.

  (* ... *)
)
```

### Run tests for Kómpos Debugger

To run the existing Typescript tests for Kómpos you need to go to `tools/kompos` folder and execute the following npm command:

```bash
npm test
```

You can enable the additional interpreter output by setting `PRINT_SOM_OUTPUT`
in the file `tools/kompos/tests/test-setup.ts` to `true`.

Kómpos uses upstream Truffle breakpoints and SOMns instrumentation for exact
source sections, concurrency tags, and actor turn boundaries. Stepping over
the end of an atomic block can stop at the enclosing method's source section
before advancing to the next statement.

## Testing dynamic metrics and superinstructions

Run the instrument tests from the SOMns directory after `mx build`.

```bash
./tests/dym/test.sh
./tests/superinstructions/test.sh
```

Both suites compare their output with the checked-in fixtures. Dynamic metrics
(`./som -dm`) uses one actor worker so observations of actor programs are
repeatable without synchronizing every recorded event.

Run `./tests/dym/test.sh update` to regenerate the CSV fixture archive after an
intentional metrics change. The script replaces the archive only after every
workload succeeds.

## Generating coverage reports

After building with `mx build`, collect separate coverage files for the SOMns
program and its Java interpreter.

```bash
./som -G --coverage all.gcov --java-coverage jacoco.exec core-lib/TestSuite/TestRunner.ns
mx --jacoco-whitelist-package somns jacocoreport --omit-excluded --format xml report
```

The Java report is written to `report/jacoco.xml`. The launcher resolves the
JaCoCo agent through mx on the first run.
