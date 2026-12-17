#!/usr/bin/env bash
# The only build path (Architecture AD-22): javac --release 11, jar, and the project's own test runner.
#
#   ./build.sh                  compile, build the three jars, run every test (the tools/ tests need Python 3.8+)
#   ./build.sh test [text]      the same, running only tests whose Class.method name contains the text
#   ./build.sh jars             compile and build the three jars, no tests
#   ./build.sh confirm-infa     extract the Informatica sample estates and write the confirmation report
#   ./build.sh confirm-odi      extract the ODI sample estates and write the confirmation report
#   ./build.sh skills           copy skills/ unchanged to .agents/skills/ (agent workflows are edited only under
#                               skills/; a test compares the copies, AD-18)
#
# Keep build.cmd in step with this file.
set -euo pipefail
cd "$(dirname "$0")"

MAIN_OUT=build/classes/main
TEST_OUT=build/classes/test
VERSION=0.1.0

# Packages of each jar (AD-3). Shared packages are compiled into each jar that uses them.
SHARED_PKGS="inf2py/core inf2py/shared inf2py/out inf2py/in/kb"
INFA_PKGS="$SHARED_PKGS inf2py/in/xml inf2py/slice inf2py/cli/infa inf2py/in/powercenter inf2py/infa"
ODI_PKGS="$SHARED_PKGS inf2py/in/xml inf2py/slice inf2py/cli/odi inf2py/in/odi inf2py/odi"
COMMON_PKGS="$SHARED_PKGS inf2py/cli/common inf2py/gate inf2py/hcm inf2py/ready"

compile() {
    rm -rf build/classes build/*.jar build/jar-*
    mkdir -p "$MAIN_OUT" "$TEST_OUT"
    find src/main/java -name '*.java' | sort > build/main-sources.txt
    find src/test/java -name '*.java' | sort > build/test-sources.txt
    javac --release 11 -encoding UTF-8 -Xlint:all -Werror -d "$MAIN_OUT" @build/main-sources.txt
    javac --release 11 -encoding UTF-8 -Xlint:all -Werror -cp "$MAIN_OUT" -d "$TEST_OUT" @build/test-sources.txt
}

# make_jar <name> <main class> <packages...>: copies only the named packages' classes into the jar.
make_jar() {
    local name="$1" main="$2"; shift 2
    local stage="build/jar-$name"
    rm -rf "$stage"; mkdir -p "$stage"
    for pkg in "$@"; do
        if [ -d "$MAIN_OUT/$pkg" ]; then
            mkdir -p "$stage/$pkg"
            find "$MAIN_OUT/$pkg" -maxdepth 1 -name '*.class' -exec cp {} "$stage/$pkg/" \;
        fi
    done
    printf 'Main-Class: %s\nImplementation-Title: %s\nImplementation-Version: %s\n' "$main" "$name" "$VERSION" > "build/$name.mf"
    jar --create --file "build/$name.jar" --manifest "build/$name.mf" -C "$stage" .
}

jars() {
    make_jar inf2py-infa inf2py.cli.infa.Main $INFA_PKGS
    make_jar inf2py-odi inf2py.cli.odi.Main $ODI_PKGS
    make_jar inf2py-common inf2py.cli.common.Main $COMMON_PKGS
}

case "${1:-build}" in
    build)
        compile; jars
        java -cp "$MAIN_OUT:$TEST_OUT" inf2py.TestRunner
        python3 tools/test_kb.py
        echo "built build/inf2py-infa.jar build/inf2py-odi.jar build/inf2py-common.jar"
        ;;
    test)
        shift
        compile; jars
        java -cp "$MAIN_OUT:$TEST_OUT" inf2py.TestRunner "$@"
        ;;
    jars)
        compile; jars
        echo "built build/inf2py-infa.jar build/inf2py-odi.jar build/inf2py-common.jar"
        ;;
    confirm-infa)
        compile; jars
        java -cp "$MAIN_OUT:$TEST_OUT" inf2py.ConfirmReport infa
        ;;
    confirm-odi)
        compile; jars
        java -cp "$MAIN_OUT:$TEST_OUT" inf2py.ConfirmReport odi
        ;;
    skills)
        mkdir -p .agents/skills
        cp skills/migration-conventions.md .agents/skills/migration-conventions.md
        for folder in skills/*/; do
            name=$(basename "$folder")
            case "$name" in migration-*) ;; *) echo "skills/$name: an agent workflow here must be named migration-*" >&2; exit 2 ;; esac
            rm -rf ".agents/skills/$name"
            cp -R "skills/$name" ".agents/skills/$name"
            echo "copied skills/$name"
        done
        ;;
    *)
        echo "usage: ./build.sh [build | test [text] | jars | confirm-infa | confirm-odi | skills]" >&2
        exit 2
        ;;
esac
