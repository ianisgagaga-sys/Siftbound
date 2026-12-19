#!/usr/bin/env sh
set -eu
gradle :paper:build :fabric:build
printf '\nBuild complete. Check paper/build/libs and fabric/build/libs.\n'
