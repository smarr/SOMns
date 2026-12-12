# Infrastructure

This gives a brief overview of some of the infrastructure used in SOMns.

## Build System

SOMns uses mx to build the interpreter, tests, and native executables. The
suite in `mx.somns/suite.py` pins the Graal checkout and resolves Java
dependencies. The [Basic User Setup](basic-setup) explains how to install
mx and LabsJDK with the launcher.

## GitHub

SOMns relies on GitHub, its issue tracking, and pull request system for
development.

**Change Tracking with Pull Requests:**  The general approach is all changes are
tracked with a pull request.

When you are getting started with working on the SOMns interpreter internals,
consider checking out the
[**Good First Issue**](https://github.com/smarr/SOMns/labels/good%20first%20issue)
label. These issues are more or less simple changes that with a bit of guidance
should provide a good introduction to the SOMns code base, an basic
understanding of how Truffle-based interpreters work, and a few SOMns specific
insights.

## Code Style

When working on SOMns code, please look at the code around you and stick to the
style. It might be *particular*, but it is consistent in this code base.

To ensure basic compliance with the style, we **use
[checkstyle](http://checkstyle.sourceforge.net/)**. It is integrated into the
build system and continuous integration system. Please use something like
[Eclipse Checkstyle](http://eclipse-cs.sourceforge.net/) to integrate it in
your editor.

We are also using Codacy to monitor additional style issues or potential bugs.
See the [STM pull request](https://github.com/smarr/SOMns/pull/81#pullrequestreview-17422244) for examples.

## Development Support

**Continuous Integration:** To automatically run unit tests for the interpreter, SOMns, and the debugger,
we use [GitHub Actions](https://github.com/smarr/SOMns/actions) (see `.github/workflows/ci.yml`)
as well as a private GitLab instance to run benchmarks (see `.gitlab-ci.yml`).

The current build status of the release branch is: ![Build Status](https://github.com/smarr/SOMns/actions/workflows/ci.yml/badge.svg?branch=release).

The status of the development branch `dev` is: ![Build Status](https://github.com/smarr/SOMns/actions/workflows/ci.yml/badge.svg?branch=dev).

Active development of SOMns happens on the `dev` branch 

The latest release is reflected by the `release` branch .


**Performance Tracking:**
Since one goal of SOMns is to be a platform for research on concurrency with
performance close to state-of-the-art JVMs, we continuously track benchmark
performance, for startup as well as peak performance with
[ReBenchDB](https://rebench.stefan-marr.de/#SOMns).
It is run on every change to the dev branch, and can be used to track and
compare performance of experimental changes as well.

<figure style="text-align:center">
<img style="width:400px" src="../codespeed.png" alt="SOMns Codespeed: Havlak performance" />
<figcaption>
SOMns Codespeed, tracking benchmark performance. Example shows *Havlak* peak
performance.
</figcaption>
</figure>

The benchmark execution is configured with `codespeed.conf` and are executed
with the [ReBench](https://github.com/smarr/ReBench) tool.

The [development setup](dev-setup#generating-coverage-reports) describes how
to generate guest gcov data and Java JaCoCo reports locally.

## VirtualBox development image

The triggered GitLab job runs `artifact/virtualbox.sh` with Packer and
VirtualBox. Set `ARTIFACT_BASE_OVA` to an Ubuntu 24.04 x86-64 OVA with
SSH and sudo access for the `artifact` user configured in
`artifact/packer.json`. The build uses the same mx and LabsJDK setup as
the developer checkout.
