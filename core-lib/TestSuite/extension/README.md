# SOMns Extension for Testing

This is a SOMns extension module, which is used to test the SOMns functionality.

Run `mx build --dependencies TEST_EXTENSION` from the repository root to build
the two JARs in this directory's `build` folder. The `TEST_EXTENSION`
distribution in `mx.somns/suite.py` includes the `somns.extension` descriptor
and declares the dependency JAR in its manifest's `Class-Path` entry.
