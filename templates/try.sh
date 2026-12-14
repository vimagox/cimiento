#!/bin/sh
# Builds the template as an app made from it would be: copied, with its agent files under their own names (AGENTS.md,
# CLAUDE.md), then built. CI runs it on every change; a person runs it to try the template.
#
#   templates/try.sh                            # templates/app, copied to build/try-template/app, built on Java 21
#   templates/try.sh -Pjdk=25                   # what follows goes to the copy's Gradle
#   templates/try.sh :app:package               # ...its installers for this system, in app/build/installer
#   TO=~/my-app templates/try.sh                # a copy of your choosing
#   LOCAL=1 templates/try.sh                    # the libraries' candidates from Maven local (gradle/try-local.init.gradle.kts)
#
# JAVA_HOME: Java 17 or later, which the template's Gradle runs on. The app's own Java is a Gradle toolchain (-Pjdk).
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
from="$root/templates/app"
to=${TO:-$root/build/try-template/app}

echo "The template, as a new app gets it: $to"
rm -rf "$to"
mkdir -p "$to"
cp -R "$from/." "$to/"
rm -rf "$to/.gradle" "$to/build" "$to/buildSrc/build" "$to/buildSrc/.gradle" "$to/app/build"
mv "$to/AGENTS.template.md" "$to/AGENTS.md"
mv "$to/CLAUDE.template.md" "$to/CLAUDE.md"

echo "Its build"
cd "$to"
if [ $# -eq 0 ]; then set -- build; fi
if [ -n "${LOCAL:-}" ]; then set -- --init-script "$root/gradle/try-local.init.gradle.kts" "$@"; fi
./gradlew "$@"
