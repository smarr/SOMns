"""Build and test the SOMns language suite."""

import json
import os
import re

import mx

suite = mx.suite("somns")


class SomnsArchiveParticipant:
    def __process__(self, arcname, _contents, is_source):
        # Dependency module descriptors do not describe the combined SOMns JAR.
        return not is_source and re.fullmatch(
            r"META-INF/versions/[0-9]+/module-info[.]class", arcname
        ) is not None

    def __opened__(self, _archive, _sources, services):
        # mx copies layout-distribution files without merging their service declarations.
        service = "com.oracle.truffle.api.instrumentation.provider.TruffleInstrumentProvider"
        coverage = mx.distribution("SOMNS_COVERAGE").get_output()
        with open(os.path.join(coverage, "META-INF", "services", service), encoding="utf-8") as providers:
            services.setdefault(service, []).extend(providers.read().splitlines())


def mx_post_parse_cmd_line(_opts):
    mx.distribution("SOMNS").set_archiveparticipant(SomnsArchiveParticipant())


@mx.command(suite.name, "launcher-java-args")
def launcher_java_args(args):
    """Print JVM arguments for the Python launcher."""
    dependencies = ["SOMNS"]
    if args == ["--with-runtime"]:
        dependencies.append("truffle:TRUFFLE_RUNTIME")
    elif args:
        mx.abort("Usage: mx launcher-java-args [--with-runtime]")
    print(json.dumps(mx.get_runtime_jvm_args(dependencies)))


@mx.command(suite.name, "tests-junit")
def tests_junit(args):
    """Run the SOMns and BlackDiamonds Java unit tests."""
    mx.run_mx(
        [
            "unittest",
            "--suite",
            suite.name,
            "--disable-truffle-optimized-runtime",
            "--open-packages",
            "org.graalvm.polyglot/org.graalvm.polyglot=ALL-UNNAMED",
            "--blacklist",
            os.path.join(suite.mxDir, "unittest.blacklist"),
            "-Dbd.settings=som.vm.VmSettings",
            "-Dpolyglot.engine.WarnInterpreterOnly=false",
            *args,
        ],
        suite.dir,
    )


@mx.command(suite.name, "tests-som")
def tests_som(args):
    """Run the SOM test suite in interpreter mode."""
    runner = os.path.join(suite.dir, "core-lib", "TestSuite", "TestRunner.ns")
    mx.run([os.path.join(suite.dir, "som"), "-G", *args, runner], cwd=suite.dir)


def run_substratevm_mx(args):
    # Use the SubstrateVM suite's component selection for both commands.
    env = os.environ.copy()
    for setting in (
        "DYNAMIC_IMPORTS",
        "DISABLE_LIBPOLYGLOT",
        "EXCLUDE_COMPONENTS",
        "FORCE_BASH_LAUNCHERS",
        "GRAALVM_SKIP_ARCHIVE",
        "LINKY_LAYOUT",
    ):
        env.pop(setting, None)
    mx.run_mx(args, substratevm_dir(), env=env)


def substratevm_dir():
    return os.path.join(os.path.dirname(mx.suite("truffle").dir), "substratevm")


@mx.command(suite.name, "build-native-image-tool")
def build_native_image_tool(args):
    """Build Native Image from the pinned Graal checkout."""
    run_substratevm_mx(["build", *args])


@mx.command(suite.name, "build-native")
def build_native(args):
    """Build the SOMns native executable."""
    from argparse import ArgumentParser

    parser = ArgumentParser(prog="mx build-native", description=build_native.__doc__)
    parser.add_argument("-bt", "--build-somns", action="store_true")
    parser.add_argument("-bn", "--build-native-image-tool", action="store_true")
    parser.add_argument("-g", "--graalvm", help="path to a compatible GraalVM")
    parser.add_argument(
        "-J", "--no-jit", action="store_true", help="build an interpreter-only image"
    )
    options, image_options = parser.parse_known_args(args)

    if options.build_somns:
        mx.run_mx(["build", "--dependencies", "SOMNS"], suite.dir)
    if options.build_native_image_tool:
        build_native_image_tool([])

    image_name = "som-native-interp" if options.no_jit else "som-native"
    image = [
        "--link-at-build-time",
        "--features=tools.debugger.RuntimeReflectionRegistration",
        "-Dbd.settings=som.vm.VmSettings",
        "--initialize-at-build-time=bd,tools,som,coveralls.truffle",
        "-o",
        os.path.join(suite.dir, image_name),
        *mx.get_runtime_jvm_args(["SOMNS"]),
    ]
    if options.no_jit:
        image.append("-Dtruffle.UseFallbackRuntime=true")
    else:
        image.append("--macro:truffle")
    image += [*image_options, "som.Launcher"]

    if options.graalvm:
        mx.run(
            [os.path.join(options.graalvm, "bin", "native-image"), *image],
            cwd=suite.dir,
        )
    else:
        run_substratevm_mx(["native-image", *image])


@mx.command(suite.name, "tests-native")
def tests_native(args):
    """Run the SOM test suite with the available native executables."""
    runner = os.path.join(suite.dir, "core-lib", "TestSuite", "TestRunner.ns")
    binaries = [
        os.path.join(suite.dir, name) for name in ("som-native", "som-native-interp")
    ]
    binaries = [binary for binary in binaries if os.path.isfile(binary)]
    if not binaries:
        mx.abort("Run mx build-native to build a native executable.")
    for binary in binaries:
        mx.run([binary, *args, runner], cwd=suite.dir)
