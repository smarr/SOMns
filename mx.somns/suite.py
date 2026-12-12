suite = {
    "name": "somns",
    "mxversion": "7.88.4",
    "versionConflictResolution": "latest",
    "version": "0.0.1",
    "release": False,
    "groupId": "somns",
    "url": "https://github.com/smarr/SOMns",
    "scm": {
        "url": "https://github.com/smarr/SOMns",
        "read": "https://github.com/smarr/SOMns.git",
        "write": "git@github.com:smarr/SOMns.git",
    },
    "imports": {
        "suites": [
            {
                "name": "truffle",
                "subdir": True,
                "version": "b54fc59e13a72f17280f144c7f306e6430de9b7d",
                "urls": [{"url": "https://github.com/oracle/graal", "kind": "git"}],
            },
            {
                "name": "tools",
                "subdir": True,
                "version": "b54fc59e13a72f17280f144c7f306e6430de9b7d",
                "urls": [{"url": "https://github.com/oracle/graal", "kind": "git"}],
            },
        ]
    },
    "libraries": {
        "ECLIPSE_SDK": {
            "packedResource": True,
            "os_arch": {
                "linux": {
                    "amd64": {
                        "urls": ["https://download.eclipse.org/eclipse/downloads/drops4/R-4.42-202611252300/eclipse-SDK-4.42-linux-gtk-x86_64.tar.gz"],
                        "digest": "sha512:2a0dc998b9c9a01582e1ca7f605d01947594cd8a5d2efa751186a2c6c8a7366b08c200d1d4099c01ed447b95e0b92f1ce35ac58f104592d2d7576944cb495708",
                    },
                    "<others>": {"optional": True},
                },
                "<others>": {"<others>": {"optional": True}},
            },
        },
        "JACOCO_AGENT": {
            "resource": True,
            "urls": ["https://repo.maven.apache.org/maven2/org/jacoco/org.jacoco.agent/0.8.16/org.jacoco.agent-0.8.16-runtime.jar"],
            "digest": "sha512:210a21e9bfc0aa644659237e0f09645c9e81c6d965d009abc76d8da50c4f0d0c06da70c4828ba7139067650f34f2a3df4628c21bc7c27eb8ff3e68ff0c90c677",
        },
        "CHECKSTYLE_13.8.0": {
            "urls": [
                "https://github.com/checkstyle/checkstyle/releases/download/checkstyle-13.8.0/checkstyle-13.8.0-all.jar"
            ],
            "digest": "sha512:a078c1b176f9a8029cb4ff53fcc78c7bb040b765bf5c014f1ca437b68d9e0b82d7caeee97394bdb8c2b61f53c90987af71cb68b3c655b7214d3798d8a6a846a1",
            "licence": "LGPLv21",
            "maven": {
                "groupId": "com.puppycrawl.tools",
                "artifactId": "checkstyle",
                "version": "13.8.0",
            },
        },
        "AFFINITY": {
            "moduleName": "net.openhft.affinity",
            "digest": "sha512:c78544caea84dfbee79716db642e68e69dd073706ffed6278e4ad7089158189312c2e23cf94348e1003aad6e5927760fa907047edbebfa31b6ba26b01b40fb3f",
            "sourceDigest": "sha512:5682d82ad0f944f69ace93981e8f592c372d62f471a2970baeafa3648fd0b921fe79526e79169a8dffd2f07eaa80010987d864e31b1adc6f9943fa372aa14fa1",
            "maven": {
                "groupId": "net.openhft",
                "artifactId": "affinity",
                "version": "2026.2",
            },
            "dependencies": ["JNA_PLATFORM", "SLF4J_API"],
        },
        "SLF4J_API": {
            "moduleName": "org.slf4j.api",
            "digest": "sha512:6abf6218c2558a0059f35cecc24db3ef1552dbccdfb8f32d6c9d1d8b11fd545405e04e79673219d19e17b99ca6a2a3da7d92006bcaedaa15646bf07737115d17",
            "maven": {
                "groupId": "org.slf4j",
                "artifactId": "slf4j-api",
                "version": "2.0.20",
            },
        },
        "SLF4J_SIMPLE": {
            "moduleName": "org.slf4j.simple",
            "digest": "sha512:d00d52802dab65de86ee4e9e8c50496302d15f59ed8df9eeedeb6d323cc654f6b7c5b6119cb5f7069b744be1dc577ce67f85d0a7dac5bb3347e008356d0ec61a",
            "maven": {
                "groupId": "org.slf4j",
                "artifactId": "slf4j-simple",
                "version": "2.0.20",
            },
            "dependencies": ["SLF4J_API"],
        },
        "LABS_JDK": {"id": "labsjdk-ce-latest", "path": "."},
        "ERROR_PRONE_ANNOTATIONS": {
            "digest": "sha512:f867b1a1fbc057fcfc37c2fa86082f5965ad6a1c45373eac6cfa6ec058cedbf7b348ab4f3d4fea2d4d105ecc401c14f24d9b16f344507e126a221d50532cb8b2",
            "maven": {
                "groupId": "com.google.errorprone",
                "artifactId": "error_prone_annotations",
                "version": "2.50.0",
            },
        },
        "GSON": {
            "digest": "sha512:63132e39102cd80877a6b61f84d74a39f480ba12db1f1ace86ab8a8b0f98ce26dd43b0830f40496f32700df0156ba3dfe4af4df1565726350107140305287c07",
            "maven": {
                "groupId": "com.google.code.gson",
                "artifactId": "gson",
                "version": "2.15.0",
            },
            "dependencies": ["ERROR_PRONE_ANNOTATIONS"],
        },
        "JAVA_WEBSOCKET": {
            "digest": "sha512:03a21b3e1f63e7f4d35db7eb5de6f5f25d03fa82b4d3bf4ddf78ddc4a665b83c772f3f4519c38aa92bb81551feb3fe04287ee0a7590dffec1f125b06520a0fc4",
            "maven": {
                "groupId": "org.java-websocket",
                "artifactId": "Java-WebSocket",
                "version": "1.6.0",
            },
            "dependencies": ["SLF4J_API"],
        },
        "LEGACY_COVERAGE_BUNDLE": {
            "resource": True,
            "ext": ".jar",
            "urls": ["https://stefan-marr.de/dev/somns-deps-0.3.8.jar"],
            "digest": "sha512:4fee76ab8797ca57b35f735489073d51b8f760a0d8f548830c09827898e666fb87f901c37789d32b54db6776784828d1ecfe1093b966f2200ec3f8b66c9dfed5",
        },
        "JNA": {
            "digest": "sha512:0e6a960acfd6fac77486da7b6d18eb9d98e0a205bdf78189548997fb6f6093e713e570e9829ecc6d7dec813276eaf5d3af56d30c627febb3a0b324fa9035e88f",
            "maven": {
                "groupId": "net.java.dev.jna",
                "artifactId": "jna",
                "version": "5.19.1",
            },
        },
        "JNA_PLATFORM": {
            "digest": "sha512:a8cdc1a080f0a11905014c125697d54815d5102f50a42380bc6b1230f229d84e44d1a0a501f12b49da90e191437259b4fa7b7e2a43bfc3b5485e8cb253c0c490",
            "maven": {
                "groupId": "net.java.dev.jna",
                "artifactId": "jna-platform",
                "version": "5.19.1",
            },
            "dependencies": ["JNA"],
        },
    },
    "projects": {
        "somns": {
            "sourceDirs": ["src"],
            "dependencies": [
                "truffle:TRUFFLE_API",
                "truffle:TRUFFLE_JSON",
                "tools:TRUFFLE_PROFILER",
                "sdk:NATIVEIMAGE",
                "SOMNS_COVERAGE",
                "GSON",
                "JAVA_WEBSOCKET",
                "AFFINITY",
                "SLF4J_SIMPLE",
            ],
            "requires": [
                "java.logging",
                "java.management",
                "jdk.management",
                "jdk.unsupported",
                "jdk.httpserver",
            ],
            "checkstyleVersion": "13.8.0",
            "jacoco": "include",
            "javaCompliance": "25+",
            "annotationProcessors": ["truffle:TRUFFLE_DSL_PROCESSOR"],
            "workingSets": "SOMns",
            "dir": ".",
            "checkPackagePrefix": "false",
        },
        "tests": {
            "dir": "tests/java",
            "sourceDirs": ["."],
            "requires": ["java.logging"],
            "dependencies": ["SOMNS", "mx:JUNIT", "sdk:POLYGLOT_TCK"],
            "checkstyle": "somns",
            "jacoco": "include",
            "javaCompliance": "25+",
            "workingSets": "SOMNS",
            "annotationProcessors": ["truffle:TRUFFLE_DSL_PROCESSOR"],
            "testProject": True,
            "checkPackagePrefix": "false",
        },
        "extension-dep": {
            "dir": "core-lib/TestSuite/extension/src-cp-dep",
            "sourceDirs": ["."],
            "javaCompliance": "25+",
            "checkPackagePrefix": "false",
            "testProject": True,
        },
        "test-extension": {
            "dir": "core-lib/TestSuite/extension/src",
            "sourceDirs": ["."],
            "dependencies": ["SOMNS", "EXTENSION_DEP"],
            "annotationProcessors": ["truffle:TRUFFLE_DSL_PROCESSOR"],
            "javaCompliance": "25+",
            "checkPackagePrefix": "false",
            "testProject": True,
        },
    },
    "distributions": {
        "SOMNS_COVERAGE": {
            "description": "SOMns guest coverage instrument and gcov support",
            "type": "dir",
            "layout": {
                "./": [
                    "extracted-dependency:LEGACY_COVERAGE_BUNDLE/coveralls",
                    "extracted-dependency:LEGACY_COVERAGE_BUNDLE/gcov",
                ],
                "META-INF/": "extracted-dependency:LEGACY_COVERAGE_BUNDLE/META-INF/services",
            },
        },
        "SOMNS": {
            "description": "SOMns",
            "dependencies": ["somns"],
            "distDependencies": [
                "truffle:TRUFFLE_API",
                "truffle:TRUFFLE_JSON",
                "tools:TRUFFLE_PROFILER",
                "sdk:NATIVEIMAGE",
            ],
            "mainClass": "som.Launcher",
        },
        "SOMNS_TEST": {
            "description": "SOMns JUnit Tests",
            "javaCompliance": "25+",
            "dependencies": ["tests"],
            "exclude": ["mx:JUNIT", "mx:HAMCREST"],
            "distDependencies": ["SOMNS", "sdk:POLYGLOT_TCK"],
            "testDistribution": True,
        },
        "EXTENSION_DEP": {
            "path": "core-lib/TestSuite/extension/build/extension-dep.jar",
            "dependencies": ["extension-dep"],
            "testDistribution": True,
        },
        "TEST_EXTENSION": {
            "path": "core-lib/TestSuite/extension/build/test-extension.jar",
            "dependencies": ["test-extension"],
            "distDependencies": ["SOMNS", "EXTENSION_DEP"],
            "manifestEntries": {"Class-Path": "extension-dep.jar"},
            "testDistribution": True,
        },
    },
}
